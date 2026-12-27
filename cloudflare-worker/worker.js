// Unified Cloudflare Worker for Tablics (https://tablics.shamxalrasul.workers.dev).
// Uses KV Namespace binding variable name: Tablics (env.Tablics)
// Optional Workers AI binding variable name: AI (env.AI)
//
// Supports:
//   - OPTIONS *                                    -> CORS preflight
//   - GET  / (?key=<id>)                           -> Load saved JSON state from KV (Tablics)
//   - POST /                                       -> Save JSON state to KV (Tablics), or run Hex AI
//   - POST /api/ai                                 -> Hex AI proxy (env.AI)
//   - GET  /api/health                             -> Server health, UTC & Asia/Baku clock, binding status
//   - /api/classes*                                -> Classes, rotating invite codes, events & WebRTC signals
//   - /api/bindings/:cardHash                      -> Passport ID -> class binding
//   - /api/accounts/:cardHash                      -> Passport ID account record
//   - GET  /.well-known/oauth-protected-resource   -> RFC 9728 OAuth resource metadata for ChatGPT MCP
//   - GET  /.well-known/oauth-authorization-server -> RFC 8414 OAuth server metadata
//   - POST /oauth/register                         -> RFC 7591 dynamic client registration
//   - GET/POST /oauth/authorize                    -> Tablics OAuth 2.1 login & consent (Card ID+PWD or Link Code)
//   - POST /oauth/token                            -> OAuth 2.1 token exchange (PKCE S256 mandatory)
//   - POST /oauth/revoke                           -> OAuth token revocation
//   - POST /mcp                                    -> MCP Streamable HTTP server (Asia/Baku, per-student Bearer auth)
//   - POST /api/mcp/link-code                      -> App endpoint: create 6-digit link code or personal Bearer token
//   - POST /api/mcp/tokens                         -> App endpoint: list active MCP sessions (metadata only)
//   - POST /api/mcp/tokens/revoke                  -> App endpoint: revoke one or all MCP tokens
// Note: Keep any custom /api/auth/* email routes when merging into an existing dashboard Worker.

const ROTATION_INTERVAL_MS = 6 * 60 * 60 * 1000;
const CLOCK_SKEW_GRACE_MS = 2 * 60 * 1000;
const SAFE_ID_RE = /^[A-Za-z0-9_-]{1,64}$/;
const MAX_BODY_BYTES = 150_000;
const MAX_EVENTS = 400;
const SCHOOL_TIMEZONE = "Asia/Baku";
const MCP_SERVER_NAME = "tablics-mcp";
const MCP_SERVER_VERSION = "1.0.0";
const SUPPORTED_MCP_PROTOCOLS = ["2026-07-28", "2025-11-25", "2025-06-18", "2025-03-26"];
const MCP_SCOPES = ["schedule:read", "homework:read", "events:read", "profile:read"];
const MCP_TOKEN_TTL_SEC = 30 * 24 * 60 * 60; // 30 days
const MCP_AUTH_CODE_TTL_SEC = 300; // 5 minutes
const MCP_LINK_CODE_TTL_SEC = 600; // 10 minutes
const MCP_CLIENT_TTL_SEC = 90 * 24 * 60 * 60; // 90 days
const MCP_MAX_TOKENS_PER_USER = 10;
const MCP_RATE_LIMIT_MAX_FAILS = 10;
const MCP_RATE_LIMIT_WINDOW_SEC = 900; // 15 minutes

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const origin = url.origin;
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const method = request.method.toUpperCase();

    // OAuth discovery & MCP endpoints handle their own headers (no wildcard CORS on authenticated endpoints)
    if (path === "/mcp" || path.startsWith("/oauth/") || path.startsWith("/api/mcp/")) {
      if (method === "OPTIONS") {
        if (path === "/mcp" || path.startsWith("/api/mcp/")) {
          return new Response(null, { status: 204, headers: { "Allow": "POST, OPTIONS", "Cache-Control": "no-store" } });
        }
        return new Response(null, { status: 204, headers: { "Allow": "GET, POST, OPTIONS", "Cache-Control": "no-store" } });
      }
    } else if (method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }

    const kv = env.Tablics;

    // 1. Health & authoritative UTC + Asia/Baku clock
    if (method === "GET" && path === "/api/health") {
      const bakuNow = getBakuNowParts(new Date());
      return json({
        ok: true,
        serverTimeMs: Date.now(),
        timezone: SCHOOL_TIMEZONE,
        localDate: bakuNow.dateStr,
        localTime: bakuNow.timeStr,
        rotationIntervalMs: ROTATION_INTERVAL_MS,
        kvConfigured: Boolean(kv),
        aiConfigured: Boolean(env.AI),
        mcpConfigured: Boolean(kv),
        mcpEndpoint: `${origin}/mcp`,
      }, 200);
    }

    // 1b. OAuth 2.1 Discovery Metadata (RFC 9728 & RFC 8414) — public metadata
    if (method === "GET" && (path === "/.well-known/oauth-protected-resource" || path === "/.well-known/oauth-protected-resource/mcp")) {
      return json({
        resource: `${origin}/mcp`,
        authorization_servers: [origin],
        scopes_supported: MCP_SCOPES,
        bearer_methods_supported: ["header"],
        resource_name: "Tablics School Schedule",
      }, 200);
    }

    if (method === "GET" && path === "/.well-known/oauth-authorization-server") {
      return json({
        issuer: origin,
        authorization_endpoint: `${origin}/oauth/authorize`,
        token_endpoint: `${origin}/oauth/token`,
        registration_endpoint: `${origin}/oauth/register`,
        revocation_endpoint: `${origin}/oauth/revoke`,
        response_types_supported: ["code"],
        grant_types_supported: ["authorization_code"],
        code_challenge_methods_supported: ["S256"],
        token_endpoint_auth_methods_supported: ["none", "client_secret_post"],
        scopes_supported: MCP_SCOPES,
      }, 200);
    }

    // 2. Root GET: load saved JSON state from KV binding Tablics
    if (method === "GET" && path === "/") {
      if (!kv) return kvMissingResponse();
      const rawKey = url.searchParams.get("key") || "default";
      const key = sanitizeKey(rawKey);
      if (!key) return json({ ok: false, error: "Invalid key" }, 400);
      return handleLoadState(key, kv);
    }

    // 3. Root POST: Hex AI proxy when body.messages exists, otherwise save JSON state to KV Tablics
    if (method === "POST" && path === "/") {
      const body = await readJson(request);
      if (!body || typeof body !== "object") {
        return json({ ok: false, error: "Invalid JSON" }, 400);
      }
      if (Array.isArray(body.messages)) {
        return handleAiProxy(body, env);
      }
      if (!kv) return kvMissingResponse();
      const rawKey = body.key || url.searchParams.get("key") || "default";
      const key = sanitizeKey(rawKey);
      if (!key) return json({ ok: false, error: "Invalid key" }, 400);
      return handleSaveState(key, body, kv);
    }

    // 4. Dedicated Hex AI proxy endpoint
    if (method === "POST" && path === "/api/ai") {
      const body = await readJson(request);
      if (!body || typeof body !== "object") {
        return json({ success: false, errors: [{ message: "Invalid JSON" }] }, 400);
      }
      return handleAiProxy(body, env);
    }

    if (!kv) return kvMissingResponse();

    // 4b. OAuth 2.1 Endpoints for ChatGPT MCP
    if (path === "/oauth/register" && method === "POST") {
      return handleOAuthRegister(request, kv);
    }
    if (path === "/oauth/authorize" && method === "GET") {
      return handleOAuthAuthorizeGet(url, kv, origin);
    }
    if (path === "/oauth/authorize" && method === "POST") {
      return handleOAuthAuthorizePost(request, kv, origin);
    }
    if (path === "/oauth/token" && method === "POST") {
      return handleOAuthToken(request, kv);
    }
    if (path === "/oauth/revoke" && method === "POST") {
      return handleOAuthRevoke(request, kv);
    }

    // 4c. MCP Streamable HTTP Endpoint (authenticated via Bearer token)
    if (path === "/mcp") {
      if (method === "POST") return handleMcpPost(request, kv, origin, env.MCP_ALLOWED_ORIGINS || "");
      if (method === "GET") {
        return secureJson({ ok: false, error: "Use HTTP POST for MCP JSON-RPC requests." }, 405, { "Allow": "POST, OPTIONS" });
      }
      return secureJson({ ok: false, error: "Method not allowed" }, 405, { "Allow": "POST, OPTIONS" });
    }

    // 4d. Tablics Android App MCP Management Endpoints (verified by Card ID + Password)
    if (path === "/api/mcp/link-code" && method === "POST") {
      return handleMcpCreateLinkCode(request, kv, origin);
    }
    if (path === "/api/mcp/tokens" && method === "POST") {
      return handleMcpListTokens(request, kv);
    }
    if (path === "/api/mcp/tokens/revoke" && method === "POST") {
      return handleMcpRevokeTokens(request, kv);
    }

    // 5. Create class
    if (method === "POST" && path === "/api/classes") {
      return handleCreateClass(request, kv);
    }

    // 6. Resolve 6-hour rotating invite code
    if (method === "POST" && path === "/api/classes/resolve-code") {
      return handleResolveCode(request, kv);
    }

    // 7. Join class by 6-hour rotating invite code
    if (method === "POST" && path === "/api/classes/join") {
      return handleJoinClass(request, kv);
    }

    // 8. Class snapshot GET / PUT
    const classMatch = path.match(/^\/api\/classes\/([A-Za-z0-9_-]{1,64})$/);
    if (classMatch) {
      const classId = classMatch[1];
      if (method === "GET") return handleGetClass(classId, kv);
      if (method === "PUT") return handlePutClass(classId, request, kv);
    }

    // 8b. Owner-only class invite code change (random rotation or custom 6-digit)
    const codeMatch = path.match(/^\/api\/classes\/([A-Za-z0-9_-]{1,64})\/code$/);
    if (codeMatch && method === "POST") {
      return handleChangeClassCode(codeMatch[1], request, kv);
    }

    // 9. Class events GET / POST
    const evMatch = path.match(/^\/api\/classes\/([A-Za-z0-9_-]{1,64})\/events$/);
    if (evMatch) {
      const classId = evMatch[1];
      if (method === "GET") return handleGetEvents(classId, url, kv);
      if (method === "POST") return handlePostEvent(classId, request, kv);
    }

    // 10. WebRTC signals GET / POST
    const sigMatch = path.match(/^\/api\/classes\/([A-Za-z0-9_-]{1,64})\/signals$/);
    if (sigMatch) {
      const classId = sigMatch[1];
      if (method === "GET") return handleGetSignals(classId, url, kv);
      if (method === "POST") return handlePostSignal(classId, request, kv);
    }

    // 11. Passport -> Class binding GET / PUT
    const bindMatch = path.match(/^\/api\/bindings\/([A-Za-z0-9_-]{1,64})$/);
    if (bindMatch) {
      const cardHash = bindMatch[1];
      if (method === "GET") return handleKvGet(`binding:${cardHash}`, kv);
      if (method === "PUT") return handleKvPut(`binding:${cardHash}`, request, kv);
    }

    // 12. Passport account record GET / PUT
    const acctMatch = path.match(/^\/api\/accounts\/([A-Za-z0-9_-]{1,64})$/);
    if (acctMatch) {
      const cardHash = acctMatch[1];
      if (method === "GET") return handleKvGet(`account:${cardHash}`, kv);
      if (method === "PUT") return handleKvPut(`account:${cardHash}`, request, kv);
    }

    return json({ ok: false, error: "Not found" }, 404);
  },
};

async function handleLoadState(key, kv) {
  try {
    const raw = await kv.get(`state:${key}`, "text");
    if (raw === null) {
      return json({
        ok: true,
        key,
        found: false,
        updatedAtMs: 0,
        data: null,
        serverTimeMs: Date.now(),
      }, 200);
    }
    const parsed = JSON.parse(raw);
    const hasEnvelope = parsed && typeof parsed === "object" && Object.prototype.hasOwnProperty.call(parsed, "data");
    return json({
      ok: true,
      key,
      found: true,
      updatedAtMs: Number(parsed?.updatedAtMs) || 0,
      data: hasEnvelope ? parsed.data : parsed,
      serverTimeMs: Date.now(),
    }, 200);
  } catch {
    return json({ ok: false, error: "Failed to read KV state" }, 500);
  }
}

async function handleSaveState(key, body, kv) {
  try {
    const updatedAtMs = Number(body.updatedAtMs) || Date.now();
    const data = Object.prototype.hasOwnProperty.call(body, "data") ? body.data : body;
    const envelope = { key, updatedAtMs, data };
    const serialized = JSON.stringify(envelope);
    if (serialized.length > MAX_BODY_BYTES) {
      return json({ ok: false, error: "Payload too large" }, 413);
    }
    await kv.put(`state:${key}`, serialized);
    return json({ ok: true, key, updatedAtMs, serverTimeMs: Date.now() }, 200);
  } catch {
    return json({ ok: false, error: "Failed to write KV state" }, 500);
  }
}

async function handleAiProxy(body, env) {
  if (!env.AI) {
    return json({ success: false, errors: [{ message: "Workers AI binding AI is not configured" }] }, 503);
  }
  const allowedRoles = new Set(["system", "user", "assistant"]);
  const messages = Array.isArray(body?.messages)
    ? body.messages
        .filter((m) => m && allowedRoles.has(m.role) && typeof m.content === "string")
        .slice(-14)
        .map((m) => ({ role: m.role, content: m.content.slice(0, 8000) }))
    : [];

  if (messages.length === 0) {
    return json({ success: false, errors: [{ message: "Missing messages" }] }, 400);
  }

  const maxTokens = Math.min(Math.max(Number(body?.max_tokens) || 1024, 64), 1024);
  const temperature = Math.min(Math.max(Number(body?.temperature) || 0.4, 0), 1);

  const models = [
    "@cf/meta/llama-3.3-70b-instruct-fp8-fast",
    "@cf/meta/llama-3.1-8b-instruct-fast",
  ];

  for (const model of models) {
    try {
      const result = await env.AI.run(model, { messages, max_tokens: maxTokens, temperature });
      const responseText = typeof result?.response === "string" ? result.response.trim() : "";
      if (responseText) {
        return json({ success: true, result: { response: responseText }, errors: [] }, 200);
      }
    } catch {
      // Try fallback model
    }
  }
  return json({ success: false, errors: [{ message: "AI request failed" }] }, 502);
}

async function handleCreateClass(request, kv) {
  const body = await readJson(request);
  if (!body) return json({ error: "Invalid JSON" }, 400);

  const ownerId = normalizeCardId(body.ownerId || "");
  const name = String(body.name || "").trim().slice(0, 80);
  const description = String(body.description || "").trim().slice(0, 300);
  const ownerName = String(body.ownerName || "Student").trim().slice(0, 100);
  const roleLabel = String(body.roleLabel || "STUDENT").trim().slice(0, 40);
  const generalRoomTitle = String(body.generalRoomTitle || "general-call").trim().slice(0, 60);

  if (ownerId.length < 4 || !name) {
    return json({ error: "ownerId and name required" }, 400);
  }

  const now = Date.now();
  const slot = Math.floor(now / ROTATION_INTERVAL_MS);
  const expiresAtMs = (slot + 1) * ROTATION_INTERVAL_MS;
  const classId = randomHex(10);
  const inviteSecret = randomHex(16);
  const inviteCode = await codeForSlot(inviteSecret, slot);

  const bundle = {
    classroom: {
      id: classId,
      name,
      description,
      inviteCode,
      inviteSecret,
      codeExpiresAtMs: expiresAtMs,
      ownerId,
      ownerName,
      memberCount: 1,
      restObjectId: "",
      createdAtMs: now,
      updatedAtMs: now,
    },
    members: [
      { userId: ownerId, displayName: ownerName, roleLabel, isOwner: true, joinedAtMs: now, updatedAtMs: now },
    ],
    messages: [],
    ideas: [],
    memes: [],
    callRooms: [
      { id: "general", title: generalRoomTitle, createdBy: ownerId, isVideoEnabled: true, createdAtMs: now, updatedAtMs: now },
    ],
    memberTombstones: {},
  };

  await kv.put(`class:${classId}`, JSON.stringify(bundle));
  const idx = (await kv.get("classes:index", "json")) || {};
  idx[classId] = { classId, className: name, ownerId, ownerName, inviteSecret, updatedAtMs: now };
  await kv.put("classes:index", JSON.stringify(idx));

  return json({ classId, inviteCode, codeExpiresAtMs: expiresAtMs, inviteSecret, bundle }, 201);
}

async function resolveCodeFromIndex(code, kv) {
  const cleanCode = String(code || "").replace(/\D/g, "");
  if (cleanCode.length !== 6) return { status: 400, error: "Invalid 6-digit code" };
  const now = Date.now();
  const slot = Math.floor(now / ROTATION_INTERVAL_MS);
  const expiresAtMs = (slot + 1) * ROTATION_INTERVAL_MS;
  const idx = (await kv.get("classes:index", "json")) || {};
  let sawExpired = false;

  for (const meta of Object.values(idx)) {
    if (!meta || !meta.classId || !meta.inviteSecret) continue;
    const customCode = String(meta.customInviteCode || "").trim();
    const customExp = Number(meta.customCodeExpiresAtMs) || 0;
    const hasCustom = /^\d{6}$/.test(customCode);
    if (hasCustom && customCode === cleanCode) {
      if (customExp > now) {
        return {
          status: 200,
          data: {
            code: cleanCode,
            classId: meta.classId,
            className: meta.className || "",
            ownerId: meta.ownerId || "",
            ownerName: meta.ownerName || "",
            inviteSecret: meta.inviteSecret,
            customInviteCode: customCode,
            customCodeExpiresAtMs: customExp,
            slot,
            expiresAtMs: customExp,
            restObjectId: "",
          },
        };
      }
      sawExpired = true;
      continue;
    }
    if (await isCodeValid(meta.inviteSecret, cleanCode, now)) {
      return {
        status: 200,
        data: {
          code: cleanCode,
          classId: meta.classId,
          className: meta.className || "",
          ownerId: meta.ownerId || "",
          ownerName: meta.ownerName || "",
          inviteSecret: meta.inviteSecret,
          customInviteCode: hasCustom && customExp > now ? customCode : "",
          customCodeExpiresAtMs: hasCustom && customExp > now ? customExp : 0,
          slot,
          expiresAtMs: hasCustom && customExp > now ? customExp : expiresAtMs,
          restObjectId: "",
        },
      };
    }
    if (await isCodeExpired(meta.inviteSecret, cleanCode, now)) {
      sawExpired = true;
    }
  }
  return sawExpired ? { status: 410, error: "Code expired" } : { status: 404, error: "Class not found" };
}

async function handleResolveCode(request, kv) {
  const body = await readJson(request);
  if (!body) return json({ error: "Invalid JSON" }, 400);
  const res = await resolveCodeFromIndex(body.code, kv);
  return res.status === 200 ? json(res.data, 200) : json({ error: res.error }, res.status);
}

async function handleJoinClass(request, kv) {
  const body = await readJson(request);
  if (!body) return json({ error: "Invalid JSON" }, 400);
  const resolved = await resolveCodeFromIndex(body.code, kv);
  if (resolved.status !== 200) return json({ error: resolved.error }, resolved.status);

  const cardId = normalizeCardId(body.cardId || "");
  const displayName = String(body.displayName || "Student").trim().slice(0, 100);
  const roleLabel = String(body.roleLabel || "STUDENT").trim().slice(0, 40);
  if (cardId.length < 4) return json({ error: "cardId required" }, 400);

  const { classId, inviteSecret, expiresAtMs } = resolved.data;
  const now = Date.now();
  const bundle = await kv.get(`class:${classId}`, "json");
  if (!bundle || !bundle.classroom) return json({ error: "Class snapshot missing" }, 404);
  const resolvedCode = await resolveActiveClassCode(bundle.classroom, inviteSecret, now);

  const members = Array.isArray(bundle.members) ? bundle.members : [];
  const existing = members.find((m) => normalizeCardId(m.userId) === cardId);
  const nextMembers = members.filter((m) => normalizeCardId(m.userId) !== cardId);
  nextMembers.push({
    userId: cardId,
    displayName,
    roleLabel,
    isOwner: bundle.classroom.ownerId === cardId,
    joinedAtMs: existing?.joinedAtMs || now,
    updatedAtMs: now,
  });
  bundle.members = nextMembers.sort((a, b) => (a.joinedAtMs || 0) - (b.joinedAtMs || 0));
  if (bundle.memberTombstones) delete bundle.memberTombstones[cardId];
  bundle.classroom.memberCount = bundle.members.length;
  bundle.classroom.inviteCode = resolvedCode.code;
  bundle.classroom.inviteSecret = inviteSecret;
  bundle.classroom.codeExpiresAtMs = resolvedCode.expiresAtMs || expiresAtMs;
  bundle.classroom.updatedAtMs = now;

  await kv.put(`class:${classId}`, JSON.stringify(bundle));
  await appendEvent(classId, {
    evType: "MEMBER_JOIN",
    evId: randomHex(8),
    classId,
    actorId: cardId,
    displayName,
    roleLabel,
    ts: now,
  }, kv);

  return json({ className: bundle.classroom.name, bundle }, 200);
}

async function handleGetClass(classId, kv) {
  if (!SAFE_ID_RE.test(classId)) return json({ error: "Invalid classId" }, 400);
  const bundle = await kv.get(`class:${classId}`, "json");
  if (!bundle) return json({ error: "Not found" }, 404);
  if (bundle.classroom && bundle.classroom.inviteSecret) {
    const resolved = await resolveActiveClassCode(bundle.classroom, bundle.classroom.inviteSecret, Date.now());
    bundle.classroom.inviteCode = resolved.code;
    bundle.classroom.codeExpiresAtMs = resolved.expiresAtMs;
  }
  return json({ bundle }, 200);
}

async function handlePutClass(classId, request, kv) {
  if (!SAFE_ID_RE.test(classId)) return json({ error: "Invalid classId" }, 400);
  const body = await readJson(request);
  if (!body) return json({ error: "Invalid JSON" }, 400);
  const nextBundle = body.bundle || body;
  if (!nextBundle.classroom) return json({ error: "classroom required" }, 400);
  nextBundle.classroom.id = classId;
  await kv.put(`class:${classId}`, JSON.stringify(nextBundle));
  const idx = (await kv.get("classes:index", "json")) || {};
  const cls = nextBundle.classroom;
  const prevMeta = idx[classId] || {};
  const existingOwner = normalizeCardId(prevMeta.ownerId || cls.ownerId || "");
  if (existingOwner && cls.inviteSecret) {
    idx[classId] = {
      ...prevMeta,
      classId,
      className: String(cls.name || prevMeta.className || "").slice(0, 80),
      ownerId: existingOwner,
      ownerName: String(cls.ownerName || prevMeta.ownerName || "").slice(0, 100),
      inviteSecret: String(cls.inviteSecret || prevMeta.inviteSecret || ""),
      customInviteCode: String(cls.customInviteCode || ""),
      customCodeExpiresAtMs: Number(cls.customCodeExpiresAtMs) || 0,
      updatedAtMs: Date.now(),
    };
    await kv.put("classes:index", JSON.stringify(idx));
  }
  return json({ ok: true }, 200);
}

async function handleChangeClassCode(classId, request, kv) {
  if (!SAFE_ID_RE.test(classId)) return json({ error: "Invalid classId" }, 400);
  const body = await readJson(request);
  if (!body) return json({ error: "Invalid JSON" }, 400);
  const actorId = normalizeCardId(body.ownerId || "");
  const bundle = await kv.get(`class:${classId}`, "json");
  if (!bundle || !bundle.classroom) return json({ error: "Class not found" }, 404);
  if (!actorId || normalizeCardId(bundle.classroom.ownerId || "") !== actorId) {
    return json({ error: "Only owner can change class code" }, 403);
  }
  const now = Date.now();
  const slot = Math.floor(now / ROTATION_INTERVAL_MS);
  const idx = (await kv.get("classes:index", "json")) || {};
  const mode = body.mode === "custom" ? "custom" : "random";

  let nextSecret = String(bundle.classroom.inviteSecret || "").trim() || randomHex(16);
  let nextCustomCode = "";
  let nextCustomExp = 0;
  let nextCode = "";
  let nextExp = (slot + 1) * ROTATION_INTERVAL_MS;

  if (mode === "custom") {
    const requested = String(body.code || "").replace(/\D/g, "");
    if (!/^\d{6}$/.test(requested)) {
      return json({ error: "Invalid 6-digit code" }, 400);
    }
    for (const [otherId, meta] of Object.entries(idx)) {
      if (otherId === classId || !meta) continue;
      const otherCustom = String(meta.customInviteCode || "").trim();
      const otherCustomExp = Number(meta.customCodeExpiresAtMs) || 0;
      const customMatch = otherCustom === requested && otherCustomExp > now;
      const rotMatch = meta.inviteSecret ? await isCodeValid(meta.inviteSecret, requested, now) : false;
      if (customMatch || rotMatch) {
        return json({ error: "Code already in use" }, 409);
      }
    }
    nextCustomCode = requested;
    nextCustomExp = now + ROTATION_INTERVAL_MS;
    nextCode = requested;
    nextExp = nextCustomExp;
  } else {
    for (let i = 0; i < 10; i++) {
      const candidateSecret = randomHex(16);
      const candidateCode = await codeForSlot(candidateSecret, slot);
      let taken = false;
      for (const [otherId, meta] of Object.entries(idx)) {
        if (otherId === classId || !meta) continue;
        const otherCustom = String(meta.customInviteCode || "").trim();
        const otherCustomExp = Number(meta.customCodeExpiresAtMs) || 0;
        if (otherCustom === candidateCode && otherCustomExp > now) { taken = true; break; }
        if (meta.inviteSecret && await isCodeValid(meta.inviteSecret, candidateCode, now)) { taken = true; break; }
      }
      if (!taken) {
        nextSecret = candidateSecret;
        nextCode = candidateCode;
        break;
      }
    }
    if (!nextCode) return json({ error: "Could not allocate code" }, 500);
  }

  bundle.classroom.inviteSecret = nextSecret;
  bundle.classroom.inviteCode = nextCode;
  bundle.classroom.codeExpiresAtMs = nextExp;
  bundle.classroom.customInviteCode = nextCustomCode;
  bundle.classroom.customCodeExpiresAtMs = nextCustomExp;
  bundle.classroom.updatedAtMs = now;
  await kv.put(`class:${classId}`, JSON.stringify(bundle));

  idx[classId] = {
    ...(idx[classId] || {}),
    classId,
    className: bundle.classroom.name || "",
    ownerId: bundle.classroom.ownerId || "",
    ownerName: bundle.classroom.ownerName || "",
    inviteSecret: nextSecret,
    customInviteCode: nextCustomCode,
    customCodeExpiresAtMs: nextCustomExp,
    updatedAtMs: now,
  };
  await kv.put("classes:index", JSON.stringify(idx));

  await appendEvent(classId, {
    evType: "CLASS_META",
    evId: randomHex(8),
    classId,
    actorId,
    restObjectId: bundle.classroom.restObjectId || "",
    inviteSecret: nextSecret,
    inviteCode: nextCode,
    codeExpiresAtMs: nextExp,
    customInviteCode: nextCustomCode,
    customCodeExpiresAtMs: nextCustomExp,
    ts: now,
  }, kv);

  return json({
    inviteCode: nextCode,
    inviteSecret: nextSecret,
    codeExpiresAtMs: nextExp,
    customInviteCode: nextCustomCode,
    customCodeExpiresAtMs: nextCustomExp,
    bundle,
  }, 200);
}

async function resolveActiveClassCode(classroom, secret, nowMs) {
  const custom = String(classroom?.customInviteCode || "").trim();
  const customExp = Number(classroom?.customCodeExpiresAtMs) || 0;
  if (/^\d{6}$/.test(custom) && customExp > nowMs) {
    return { code: custom, expiresAtMs: customExp };
  }
  const slot = Math.floor(nowMs / ROTATION_INTERVAL_MS);
  return { code: await codeForSlot(secret, slot), expiresAtMs: (slot + 1) * ROTATION_INTERVAL_MS };
}

async function handleGetEvents(classId, url, kv) {
  if (!SAFE_ID_RE.test(classId)) return json({ error: "Invalid classId" }, 400);
  const since = Number(url.searchParams.get("since") || "0");
  const list = (await kv.get(`events:${classId}`, "json")) || [];
  const filtered = since > 0 ? list.filter((e) => (e.ts || 0) > since) : list;
  return json({ events: filtered, serverTimeMs: Date.now() }, 200);
}

async function handlePostEvent(classId, request, kv) {
  if (!SAFE_ID_RE.test(classId)) return json({ error: "Invalid classId" }, 400);
  const ev = await readJson(request);
  if (!ev || !ev.evType) return json({ error: "Invalid event" }, 400);
  ev.classId = classId;
  ev.ts = Number(ev.ts) || Date.now();
  await appendEvent(classId, ev, kv);
  return json({ ok: true }, 200);
}

async function handleGetSignals(classId, url, kv) {
  if (!SAFE_ID_RE.test(classId)) return json({ error: "Invalid classId" }, 400);
  const roomId = url.searchParams.get("roomId") || "general";
  if (!SAFE_ID_RE.test(roomId)) return json({ error: "Invalid roomId" }, 400);
  const since = Number(url.searchParams.get("since") || "0");
  const toUid = normalizeCardId(url.searchParams.get("toUid") || "");
  const list = (await kv.get(`signals:${classId}:${roomId}`, "json")) || [];
  const signals = list.filter((s) => {
    const fresh = (s.createdAtMs || 0) >= since;
    const match = !toUid || normalizeCardId(s.toUid || "") === toUid;
    return fresh && match;
  });
  return json({ signals }, 200);
}

async function handlePostSignal(classId, request, kv) {
  if (!SAFE_ID_RE.test(classId)) return json({ error: "Invalid classId" }, 400);
  const sig = await readJson(request);
  if (!sig) return json({ error: "Invalid JSON" }, 400);
  const roomId = String(sig.roomId || "general");
  if (!SAFE_ID_RE.test(roomId)) return json({ error: "Invalid roomId" }, 400);
  const key = `signals:${classId}:${roomId}`;
  const list = (await kv.get(key, "json")) || [];
  const cutoff = Date.now() - 120_000;
  const trimmed = list.filter((s) => (s.createdAtMs || 0) >= cutoff).slice(-60);
  trimmed.push({ ...sig, createdAtMs: Number(sig.createdAtMs) || Date.now() });
  await kv.put(key, JSON.stringify(trimmed), { expirationTtl: 300 });
  return json({ ok: true }, 200);
}

async function handleKvGet(key, kv) {
  const val = await kv.get(key, "text");
  if (val === null) return json({ error: "Not found" }, 404);
  return new Response(val, { status: 200, headers: { "Content-Type": "application/json", ...corsHeaders() } });
}

async function handleKvPut(key, request, kv) {
  const text = await request.text();
  if (text.length > MAX_BODY_BYTES) return json({ error: "Payload too large" }, 413);
  try {
    JSON.parse(text);
  } catch {
    return json({ error: "Invalid JSON" }, 400);
  }
  await kv.put(key, text);
  return json({ ok: true }, 200);
}

async function appendEvent(classId, ev, kv) {
  const key = `events:${classId}`;
  const list = (await kv.get(key, "json")) || [];
  list.push(ev);
  await kv.put(key, JSON.stringify(list.slice(-MAX_EVENTS)));
}

async function codeForSlot(secret, slot) {
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    enc.encode(secret.trim()),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, enc.encode(`tablics:cls:slot:${slot}`)));
  const num = (((sig[0] << 24) | (sig[1] << 16) | (sig[2] << 8) | sig[3]) & 0x7fffffff) >>> 0;
  return String(100_000 + (num % 900_000));
}

async function isCodeValid(secret, code, nowMs) {
  const slot = Math.floor(nowMs / ROTATION_INTERVAL_MS);
  if ((await codeForSlot(secret, slot)) === code) return true;
  const elapsed = nowMs - slot * ROTATION_INTERVAL_MS;
  if (slot > 0 && elapsed >= 0 && elapsed <= CLOCK_SKEW_GRACE_MS) {
    return (await codeForSlot(secret, slot - 1)) === code;
  }
  return false;
}

async function isCodeExpired(secret, code, nowMs, lookbackSlots = 16) {
  if (await isCodeValid(secret, code, nowMs)) return false;
  const slot = Math.floor(nowMs / ROTATION_INTERVAL_MS);
  for (let i = 1; i <= lookbackSlots; i++) {
    if (slot - i < 0) break;
    if ((await codeForSlot(secret, slot - i)) === code) return true;
  }
  return false;
}

function sanitizeKey(raw) {
  const cleaned = String(raw || "").trim();
  return SAFE_ID_RE.test(cleaned) ? cleaned : "";
}

async function readJson(request) {
  try {
    const text = await request.text();
    if (!text || text.length > MAX_BODY_BYTES) return null;
    return JSON.parse(text);
  } catch {
    return null;
  }
}

function normalizeCardId(raw) {
  return String(raw || "").trim().toUpperCase().replace(/[^A-Z0-9]/g, "");
}

function randomHex(bytesLen) {
  const arr = new Uint8Array(bytesLen);
  crypto.getRandomValues(arr);
  return Array.from(arr, (b) => b.toString(16).padStart(2, "0")).join("");
}

function kvMissingResponse() {
  return json({ ok: false, error: "KV binding Tablics is not configured" }, 503);
}

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET,POST,PUT,OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type,User-Agent",
  };
}

function json(data, status) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json", ...corsHeaders() },
  });
}

// ============================================================================
// MCP (Model Context Protocol) + OAuth 2.1 + Asia/Baku Schedule Engine
// ============================================================================

const WEEKDAY_NAMES = {
  ru: ["", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"],
  en: ["", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"],
  az: ["", "Bazar ertəsi", "Çərşənbə axşamı", "Çərşənbə", "Cümə axşamı", "Cümə", "Şənbə", "Bazar"],
};

const SUBJECT_SYNONYMS = [
  ["math", "матем", "алгебр", "геометр", "матеш", "riyaziyyat", "cəbr", "həndəsə"],
  ["physics", "физик", "fizik"],
  ["chemistry", "хими", "kimya"],
  ["biology", "биолог", "biolog"],
  ["history", "истор", "tarix"],
  ["geography", "географ", "coğraf", "cograf"],
  ["literature", "литерат", "ədəbiyyat", "edebiyyat"],
  ["russian", "русск", "rus dili"],
  ["english", "англ", "ingilis"],
  ["azerbaijani", "азербайдж", "azərbaycan", "azerbaycan"],
  ["informatics", "информат", "программ", "компьютер", "informatik", "computer", "coding"],
  ["pe", "физкульт", "спорт", "physical", "idman"],
  ["music", "музык", "musiqi"],
  ["art", "изо", "рисов", "təsviri", "tesviri"],
  ["technology", "труд", "технолог", "texnolog"],
  ["turkish", "турецк", "türk"],
  ["french", "франц", "fransız"],
  ["german", "немец", "alman"],
];

// --- Secure HTTP / Crypto / Escaping Helpers ---

function secureJson(data, status, extraHeaders = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "no-referrer",
      ...extraHeaders,
    },
  });
}

function secureHtml(html, status = 200) {
  return new Response(html, {
    status,
    headers: {
      "Content-Type": "text/html; charset=utf-8",
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
      "X-Frame-Options": "DENY",
      "Referrer-Policy": "no-referrer",
      "Content-Security-Policy": "default-src 'none'; style-src 'unsafe-inline'; form-action 'self' https: http://localhost:* http://127.0.0.1:*; base-uri 'none'; frame-ancestors 'none'",
    },
  });
}

function escapeHtml(raw) {
  return String(raw || "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function timingSafeEqual(a, b) {
  const sa = String(a || "");
  const sb = String(b || "");
  if (sa.length !== sb.length || sa.length === 0) return false;
  let diff = 0;
  for (let i = 0; i < sa.length; i++) {
    diff |= sa.charCodeAt(i) ^ sb.charCodeAt(i);
  }
  return diff === 0;
}

async function sha256Bytes(input) {
  const data = typeof input === "string" ? new TextEncoder().encode(input) : input;
  return new Uint8Array(await crypto.subtle.digest("SHA-256", data));
}

async function sha256Hex(input) {
  const bytes = await sha256Bytes(input);
  return Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
}

function bytesToBase64Url(bytes) {
  let bin = "";
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function hexToBytes(hex) {
  if (!hex || hex.length % 2 !== 0 || !/^[0-9a-fA-F]+$/.test(hex)) return null;
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) {
    out[i] = parseInt(hex.slice(i * 2, i * 2 + 2), 16);
  }
  return out;
}

async function computeCardHash(rawCardId) {
  const clean = normalizeCardId(rawCardId);
  if (clean.length < 4) return "";
  return (await sha256Hex(`tablics:${clean}`)).slice(0, 32);
}

async function verifyAndroidPassword(password, storedHash) {
  if (!password || !storedHash || typeof storedHash !== "string") return false;
  const parts = storedHash.split(":");
  if (parts.length !== 3) return false;
  const hashAlgo = parts[0] === "PBKDF2_SHA256" ? "SHA-256" : parts[0] === "PBKDF2_SHA1" ? "SHA-1" : "";
  if (!hashAlgo) return false;
  const salt = hexToBytes(parts[1]);
  const expected = hexToBytes(parts[2]);
  if (!salt || !expected || salt.length === 0 || expected.length === 0) return false;
  try {
    const baseKey = await crypto.subtle.importKey(
      "raw",
      new TextEncoder().encode(password),
      { name: "PBKDF2" },
      false,
      ["deriveBits"]
    );
    const bits = await crypto.subtle.deriveBits(
      { name: "PBKDF2", salt, iterations: 65_536, hash: hashAlgo },
      baseKey,
      expected.length * 8
    );
    const actual = new Uint8Array(bits);
    if (actual.length !== expected.length) return false;
    let diff = 0;
    for (let i = 0; i < actual.length; i++) diff |= actual[i] ^ expected[i];
    return diff === 0;
  } catch {
    return false;
  }
}

async function isRateLimited(scopeKey, kv) {
  const data = await kv.get(`mcp_rl:${scopeKey}`, "json");
  return Number(data?.count || 0) >= MCP_RATE_LIMIT_MAX_FAILS;
}

async function recordAuthFailure(scopeKey, kv) {
  const key = `mcp_rl:${scopeKey}`;
  const data = (await kv.get(key, "json")) || { count: 0 };
  const nextCount = Number(data.count || 0) + 1;
  await kv.put(key, JSON.stringify({ count: nextCount, updatedAtMs: Date.now() }), {
    expirationTtl: MCP_RATE_LIMIT_WINDOW_SEC,
  });
}

async function clearAuthFailures(scopeKey, kv) {
  try {
    await kv.delete(`mcp_rl:${scopeKey}`);
  } catch {
    // Ignore cleanup errors
  }
}

function getClientIpKey(request) {
  return (request.headers.get("CF-Connecting-IP") || request.headers.get("X-Real-IP") || "unknown")
    .replace(/[^A-Za-z0-9_.:-]/g, "")
    .slice(0, 64);
}

function isAllowedRedirectUri(raw) {
  try {
    const u = new URL(String(raw || "").trim());
    if (u.protocol === "https:") return Boolean(u.hostname);
    if (u.protocol === "http:" && (u.hostname === "localhost" || u.hostname === "127.0.0.1")) return true;
    return false;
  } catch {
    return false;
  }
}

function normalizeScope(raw, fallback = MCP_SCOPES) {
  const requested = String(raw || "").split(/\s+/).map((s) => s.trim()).filter(Boolean);
  if (requested.length === 0) return [...new Set(fallback)].join(" ");
  const uniqueRequested = [...new Set(requested)];
  const valid = uniqueRequested.filter((s) => MCP_SCOPES.includes(s));
  if (valid.length !== uniqueRequested.length) return "";
  return valid.join(" ");
}

async function parseBodyParams(request) {
  const ct = (request.headers.get("Content-Type") || "").toLowerCase();
  if (ct.includes("application/json")) {
    return (await readJson(request)) || {};
  }
  const text = await request.text();
  if (!text || text.length > 64_000) return {};
  const params = new URLSearchParams(text);
  const out = {};
  for (const [k, v] of params.entries()) out[k] = v;
  return out;
}

// --- Token Issuance & Management ---

async function issueMcpToken(cardHash, clientId, scope, label, kv) {
  const token = `tab_mcp_${randomHex(32)}`;
  const tokenHash = await sha256Hex(token);
  const tokenId = randomHex(8);
  const now = Date.now();
  const expiresAtMs = now + MCP_TOKEN_TTL_SEC * 1000;
  const cleanLabel = String(label || "ChatGPT").trim().slice(0, 60) || "ChatGPT";
  const prefix = `${token.slice(0, 12)}…${token.slice(-4)}`;

  await kv.put(
    `mcp_token:${tokenHash}`,
    JSON.stringify({ tokenId, cardHash, clientId: String(clientId || "chatgpt").slice(0, 80), scope, label: cleanLabel, prefix, createdAtMs: now, expiresAtMs }),
    { expirationTtl: MCP_TOKEN_TTL_SEC }
  );

  const indexKey = `mcp_user_tokens:${cardHash}`;
  const existing = (await kv.get(indexKey, "json")) || [];
  const active = existing.filter((t) => t && t.expiresAtMs > now);
  active.push({ tokenId, tokenHash, clientId: String(clientId || "chatgpt").slice(0, 80), scope, label: cleanLabel, prefix, createdAtMs: now, expiresAtMs });
  // Keep only the newest MCP_MAX_TOKENS_PER_USER tokens, revoking oldest overflow
  while (active.length > MCP_MAX_TOKENS_PER_USER) {
    const oldest = active.shift();
    if (oldest?.tokenHash) await kv.delete(`mcp_token:${oldest.tokenHash}`);
  }
  await kv.put(indexKey, JSON.stringify(active), { expirationTtl: MCP_TOKEN_TTL_SEC });

  return { token, tokenId, prefix, label: cleanLabel, scope, createdAtMs: now, expiresAtMs, expiresInSec: MCP_TOKEN_TTL_SEC };
}

async function authenticateBearerRequest(request, kv) {
  const auth = request.headers.get("Authorization") || "";
  const match = auth.match(/^Bearer\s+([A-Za-z0-9._~+/=-]{20,256})$/i);
  if (!match) return null;
  const rawToken = match[1].trim();
  const tokenHash = await sha256Hex(rawToken);
  const record = await kv.get(`mcp_token:${tokenHash}`, "json");
  if (!record || !record.cardHash || Number(record.expiresAtMs || 0) <= Date.now()) {
    return null;
  }
  return { ...record, tokenHash };
}

async function verifyCardCredentials(rawCardId, rawPassword, kv) {
  const cleanId = normalizeCardId(rawCardId);
  if (cleanId.length !== 8 || !rawPassword) {
    return { ok: false, status: 400, error: "Card ID (8 chars) and password are required" };
  }
  const cardHash = await computeCardHash(cleanId);
  const account = await kv.get(`account:${cardHash}`, "json");
  if (!account || !account.passwordHash) {
    return { ok: false, status: 401, error: "Account not found" };
  }
  const valid = await verifyAndroidPassword(String(rawPassword), account.passwordHash);
  if (!valid) {
    return { ok: false, status: 401, error: "Invalid Card ID or password" };
  }
  return { ok: true, cardHash, cardId: cleanId, account };
}

// --- OAuth 2.1 Handlers ---

async function handleOAuthRegister(request, kv) {
  const body = await readJson(request);
  if (!body || typeof body !== "object") {
    return secureJson({ error: "invalid_client_metadata", error_description: "Invalid JSON" }, 400);
  }
  const redirectUris = Array.isArray(body.redirect_uris)
    ? body.redirect_uris.filter((u) => isAllowedRedirectUri(u)).slice(0, 8)
    : [];
  if (redirectUris.length === 0) {
    return secureJson({ error: "invalid_redirect_uri", error_description: "At least one valid HTTPS or localhost redirect_uri is required" }, 400);
  }
  const clientId = `tab_cli_${randomHex(12)}`;
  const clientName = String(body.client_name || "ChatGPT").trim().slice(0, 80) || "ChatGPT";
  const clientScope = normalizeScope(body.scope);
  if (!clientScope) return secureJson({ error: "invalid_scope", error_description: "Unsupported OAuth scope" }, 400);
  const record = {
    client_id: clientId,
    client_name: clientName,
    redirect_uris: redirectUris,
    grant_types: ["authorization_code"],
    response_types: ["code"],
    token_endpoint_auth_method: "none",
    scope: clientScope,
    createdAtMs: Date.now(),
  };
  await kv.put(`oauth_client:${clientId}`, JSON.stringify(record), { expirationTtl: MCP_CLIENT_TTL_SEC });
  return secureJson(record, 201);
}

async function resolveOAuthClient(clientId, redirectUri, kv) {
  const cleanClientId = String(clientId || "").trim();
  if (!SAFE_ID_RE.test(cleanClientId) && !cleanClientId.startsWith("tab_cli_")) {
    return { ok: false, error: "Invalid client_id" };
  }
  if (!isAllowedRedirectUri(redirectUri)) {
    return { ok: false, error: "Invalid redirect_uri" };
  }
  const stored = await kv.get(`oauth_client:${cleanClientId}`, "json");
  if (!stored) {
    return { ok: false, error: "Unknown OAuth client. Register via /oauth/register first." };
  }
  if (!Array.isArray(stored.redirect_uris) || !stored.redirect_uris.includes(redirectUri)) {
    return { ok: false, error: "redirect_uri does not match registered client" };
  }
  return { ok: true, client: stored };
}

async function handleOAuthAuthorizeGet(url, kv, origin) {
  const clientId = url.searchParams.get("client_id") || "";
  const redirectUri = url.searchParams.get("redirect_uri") || "";
  const responseType = url.searchParams.get("response_type") || "";
  const state = url.searchParams.get("state") || "";
  const requestedScope = url.searchParams.get("scope");
  const codeChallenge = url.searchParams.get("code_challenge") || "";
  const codeChallengeMethod = url.searchParams.get("code_challenge_method") || "";

  if (responseType !== "code") {
    return secureHtml(renderOAuthErrorPage("Unsupported response_type. Expected 'code'."), 400);
  }
  if (!codeChallenge || codeChallengeMethod !== "S256") {
    return secureHtml(renderOAuthErrorPage("PKCE code_challenge with method S256 is required."), 400);
  }
  const resolved = await resolveOAuthClient(clientId, redirectUri, kv);
  if (!resolved.ok) {
    return secureHtml(renderOAuthErrorPage(resolved.error), 400);
  }
  const clientScopes = String(resolved.client.scope || MCP_SCOPES.join(" ")).split(/\s+/).filter(Boolean);
  const scope = normalizeScope(requestedScope, clientScopes);
  if (!scope || scope.split(" ").some((item) => !clientScopes.includes(item))) {
    return secureHtml(renderOAuthErrorPage("Requested scope is not allowed for this OAuth client."), 400);
  }

  const csrfToken = randomHex(16);
  await kv.put(`oauth_csrf:${csrfToken}`, JSON.stringify({ clientId, redirectUri, state, scope, codeChallenge, codeChallengeMethod }), {
    expirationTtl: 600,
  });

  return secureHtml(
    renderOAuthConsentPage({
      origin,
      clientName: resolved.client.client_name || "ChatGPT",
      scope,
      csrfToken,
      error: "",
      cardId: "",
    }),
    200
  );
}

async function handleOAuthAuthorizePost(request, kv, origin) {
  const params = await parseBodyParams(request);
  const csrfToken = String(params.csrf || "").trim();
  const action = String(params.action || "approve").trim();
  if (!/^[0-9a-f]{32}$/.test(csrfToken)) {
    return secureHtml(renderOAuthErrorPage("Authorization session expired. Please restart connection from ChatGPT."), 400);
  }
  const session = await kv.get(`oauth_csrf:${csrfToken}`, "json");
  if (!session) {
    return secureHtml(renderOAuthErrorPage("Authorization session expired. Please restart connection from ChatGPT."), 400);
  }

  if (action === "deny") {
    await kv.delete(`oauth_csrf:${csrfToken}`);
    const denyUrl = new URL(session.redirectUri);
    denyUrl.searchParams.set("error", "access_denied");
    if (session.state) denyUrl.searchParams.set("state", session.state);
    return Response.redirect(denyUrl.toString(), 302);
  }

  const clientIp = getClientIpKey(request);
  const rlKey = `oauth:${clientIp}`;
  if (await isRateLimited(rlKey, kv)) {
    return secureHtml(
      renderOAuthConsentPage({
        origin,
        clientName: "ChatGPT",
        scope: session.scope,
        csrfToken,
        error: "Слишком много попыток. Подождите 15 минут.",
        cardId: normalizeCardId(params.card_id || ""),
      }),
      429
    );
  }

  const linkCode = String(params.link_code || "").replace(/\D/g, "");
  const cardIdInput = normalizeCardId(params.card_id || "");
  const passwordInput = String(params.password || "");
  let cardHash = "";
  let label = "ChatGPT";

  if (linkCode.length === 6) {
    const codeKey = `mcp_link:${linkCode}`;
    const saved = await kv.get(codeKey, "json");
    if (!saved || !saved.cardHash || Number(saved.expiresAtMs || 0) <= Date.now()) {
      await recordAuthFailure(rlKey, kv);
      return secureHtml(
        renderOAuthConsentPage({
          origin,
          clientName: "ChatGPT",
          scope: session.scope,
          csrfToken,
          error: "Неверный или истёкший 6-значный код подключения.",
          cardId: cardIdInput,
        }),
        401
      );
    }
    await kv.delete(codeKey);
    cardHash = saved.cardHash;
    label = saved.label || "ChatGPT";
  } else {
    const check = await verifyCardCredentials(cardIdInput, passwordInput, kv);
    if (!check.ok) {
      await recordAuthFailure(rlKey, kv);
      return secureHtml(
        renderOAuthConsentPage({
          origin,
          clientName: "ChatGPT",
          scope: session.scope,
          csrfToken,
          error: "Неверный Card ID или пароль.",
          cardId: cardIdInput,
        }),
        401
      );
    }
    cardHash = check.cardHash;
  }

  await clearAuthFailures(rlKey, kv);
  await kv.delete(`oauth_csrf:${csrfToken}`);

  const authCode = randomHex(24);
  await kv.put(
    `oauth_code:${authCode}`,
    JSON.stringify({
      cardHash,
      clientId: session.clientId,
      redirectUri: session.redirectUri,
      scope: session.scope,
      codeChallenge: session.codeChallenge,
      codeChallengeMethod: session.codeChallengeMethod,
      label,
      createdAtMs: Date.now(),
      expiresAtMs: Date.now() + MCP_AUTH_CODE_TTL_SEC * 1000,
    }),
    { expirationTtl: MCP_AUTH_CODE_TTL_SEC }
  );

  const redir = new URL(session.redirectUri);
  redir.searchParams.set("code", authCode);
  if (session.state) redir.searchParams.set("state", session.state);
  return Response.redirect(redir.toString(), 302);
}

async function handleOAuthToken(request, kv) {
  const params = await parseBodyParams(request);
  const grantType = String(params.grant_type || "");
  if (grantType !== "authorization_code") {
    return secureJson({ error: "unsupported_grant_type" }, 400);
  }
  const code = String(params.code || "").trim();
  const redirectUri = String(params.redirect_uri || "").trim();
  const clientId = String(params.client_id || "").trim();
  const codeVerifier = String(params.code_verifier || "").trim();

  if (!/^[0-9a-f]{48}$/.test(code) || !codeVerifier) {
    return secureJson({ error: "invalid_grant", error_description: "Missing or invalid code/code_verifier" }, 400);
  }

  const codeKey = `oauth_code:${code}`;
  const saved = await kv.get(codeKey, "json");
  if (!saved || Number(saved.expiresAtMs || 0) <= Date.now()) {
    return secureJson({ error: "invalid_grant", error_description: "Authorization code expired or invalid" }, 400);
  }
  // Consume authorization code immediately (one-time use)
  await kv.delete(codeKey);

  if (clientId && saved.clientId !== clientId) {
    return secureJson({ error: "invalid_grant", error_description: "client_id mismatch" }, 400);
  }
  if (redirectUri && saved.redirectUri !== redirectUri) {
    return secureJson({ error: "invalid_grant", error_description: "redirect_uri mismatch" }, 400);
  }

  const derivedChallenge = bytesToBase64Url(await sha256Bytes(codeVerifier));
  if (!timingSafeEqual(derivedChallenge, saved.codeChallenge)) {
    return secureJson({ error: "invalid_grant", error_description: "PKCE verification failed" }, 400);
  }

  const issued = await issueMcpToken(saved.cardHash, saved.clientId, saved.scope, saved.label || "ChatGPT", kv);
  return secureJson({
    access_token: issued.token,
    token_type: "Bearer",
    expires_in: issued.expiresInSec,
    scope: issued.scope,
  }, 200);
}

async function handleOAuthRevoke(request, kv) {
  const params = await parseBodyParams(request);
  const rawToken = String(params.token || "").trim();
  if (rawToken.length >= 20) {
    const tokenHash = await sha256Hex(rawToken);
    const record = await kv.get(`mcp_token:${tokenHash}`, "json");
    if (record?.cardHash) {
      await kv.delete(`mcp_token:${tokenHash}`);
      const indexKey = `mcp_user_tokens:${record.cardHash}`;
      const list = (await kv.get(indexKey, "json")) || [];
      await kv.put(indexKey, JSON.stringify(list.filter((t) => t?.tokenHash !== tokenHash)), {
        expirationTtl: MCP_TOKEN_TTL_SEC,
      });
    }
  }
  return secureJson({ ok: true }, 200);
}

// --- Android App MCP Management Endpoints ---

async function handleMcpCreateLinkCode(request, kv, origin) {
  const body = await readJson(request);
  if (!body) return secureJson({ ok: false, error: "Invalid JSON" }, 400);
  const rlKey = `app:${getClientIpKey(request)}`;
  if (await isRateLimited(rlKey, kv)) {
    return secureJson({ ok: false, error: "Too many attempts. Please wait 15 minutes." }, 429);
  }
  const check = await verifyCardCredentials(body.cardId, body.password, kv);
  if (!check.ok) {
    await recordAuthFailure(rlKey, kv);
    return secureJson({ ok: false, error: check.error }, check.status);
  }
  await clearAuthFailures(rlKey, kv);
  const label = String(body.label || "ChatGPT").trim().slice(0, 60) || "ChatGPT";

  if (body.mode === "token") {
    const issued = await issueMcpToken(check.cardHash, "personal_token", MCP_SCOPES.join(" "), label, kv);
    return secureJson({
      ok: true,
      mode: "token",
      mcpUrl: `${origin}/mcp`,
      token: issued.token,
      tokenId: issued.tokenId,
      prefix: issued.prefix,
      expiresAtMs: issued.expiresAtMs,
      timezone: SCHOOL_TIMEZONE,
    }, 200);
  }

  let code = "";
  for (let i = 0; i < 8; i++) {
    const arr = new Uint32Array(1);
    crypto.getRandomValues(arr);
    const candidate = String(100_000 + (arr[0] % 900_000));
    const exists = await kv.get(`mcp_link:${candidate}`, "text");
    if (exists === null) {
      code = candidate;
      break;
    }
  }
  if (!code) return secureJson({ ok: false, error: "Failed to allocate code" }, 500);
  const expiresAtMs = Date.now() + MCP_LINK_CODE_TTL_SEC * 1000;
  await kv.put(
    `mcp_link:${code}`,
    JSON.stringify({ cardHash: check.cardHash, label, createdAtMs: Date.now(), expiresAtMs }),
    { expirationTtl: MCP_LINK_CODE_TTL_SEC }
  );

  return secureJson({
    ok: true,
    mode: "link_code",
    mcpUrl: `${origin}/mcp`,
    code,
    expiresInSec: MCP_LINK_CODE_TTL_SEC,
    expiresAtMs,
    timezone: SCHOOL_TIMEZONE,
  }, 200);
}

async function handleMcpListTokens(request, kv) {
  const body = await readJson(request);
  if (!body) return secureJson({ ok: false, error: "Invalid JSON" }, 400);
  const rlKey = `app:${getClientIpKey(request)}`;
  if (await isRateLimited(rlKey, kv)) {
    return secureJson({ ok: false, error: "Too many attempts. Please wait 15 minutes." }, 429);
  }
  const check = await verifyCardCredentials(body.cardId, body.password, kv);
  if (!check.ok) {
    await recordAuthFailure(rlKey, kv);
    return secureJson({ ok: false, error: check.error }, check.status);
  }
  await clearAuthFailures(rlKey, kv);
  const now = Date.now();
  const list = (await kv.get(`mcp_user_tokens:${check.cardHash}`, "json")) || [];
  const active = list
    .filter((t) => t && Number(t.expiresAtMs || 0) > now)
    .map((t) => ({
      tokenId: t.tokenId,
      label: t.label || "ChatGPT",
      prefix: t.prefix || "tab_mcp_…",
      scope: t.scope || MCP_SCOPES.join(" "),
      createdAtMs: Number(t.createdAtMs) || 0,
      expiresAtMs: Number(t.expiresAtMs) || 0,
    }));
  return secureJson({ ok: true, tokens: active }, 200);
}

async function handleMcpRevokeTokens(request, kv) {
  const body = await readJson(request);
  if (!body) return secureJson({ ok: false, error: "Invalid JSON" }, 400);
  const rlKey = `app:${getClientIpKey(request)}`;
  if (await isRateLimited(rlKey, kv)) {
    return secureJson({ ok: false, error: "Too many attempts. Please wait 15 minutes." }, 429);
  }
  const check = await verifyCardCredentials(body.cardId, body.password, kv);
  if (!check.ok) {
    await recordAuthFailure(rlKey, kv);
    return secureJson({ ok: false, error: check.error }, check.status);
  }
  await clearAuthFailures(rlKey, kv);
  const indexKey = `mcp_user_tokens:${check.cardHash}`;
  const list = (await kv.get(indexKey, "json")) || [];
  const revokeAll = Boolean(body.revokeAll);
  const targetId = String(body.tokenId || "").trim();
  const kept = [];
  let revokedCount = 0;

  for (const t of list) {
    if (!t) continue;
    const shouldRevoke = revokeAll || (targetId && t.tokenId === targetId);
    if (shouldRevoke) {
      if (t.tokenHash) await kv.delete(`mcp_token:${t.tokenHash}`);
      revokedCount++;
    } else if (Number(t.expiresAtMs || 0) > Date.now()) {
      kept.push(t);
    }
  }
  await kv.put(indexKey, JSON.stringify(kept), { expirationTtl: MCP_TOKEN_TTL_SEC });
  return secureJson({ ok: true, revokedCount, remainingCount: kept.length }, 200);
}

// --- MCP Streamable HTTP JSON-RPC Server ---

async function handleMcpPost(request, kv, origin, configuredOrigins = "") {
  const requestOrigin = request.headers.get("Origin");
  if (requestOrigin) {
    const allowedOrigins = new Set([origin, ...String(configuredOrigins).split(",").map((v) => v.trim()).filter(Boolean)]);
    if (!allowedOrigins.has(requestOrigin)) {
      return secureJson({ jsonrpc: "2.0", id: null, error: { code: -32000, message: "Forbidden Origin" } }, 403);
    }
  }
  const session = await authenticateBearerRequest(request, kv);
  if (!session) {
    return secureJson(
      {
        jsonrpc: "2.0",
        id: null,
        error: { code: -32001, message: "Unauthorized: valid Tablics Bearer token required." },
      },
      401,
      {
        "WWW-Authenticate": `Bearer resource_metadata="${origin}/.well-known/oauth-protected-resource", scope="${MCP_SCOPES.join(" ")}"`,
      }
    );
  }

  let payload;
  try {
    payload = await readJson(request);
  } catch {
    payload = null;
  }
  if (!payload || (typeof payload !== "object" && !Array.isArray(payload))) {
    return secureJson({ jsonrpc: "2.0", id: null, error: { code: -32700, message: "Parse error" } }, 400);
  }

  const protocolHeader = request.headers.get("MCP-Protocol-Version") || "";
  const messageMeta = !Array.isArray(payload) && payload?.params && typeof payload.params === "object" ? payload.params._meta : null;
  const metaVersion = String(messageMeta?.["io.modelcontextprotocol/protocolVersion"] || "");
  const protocolVersion = protocolHeader || "2025-03-26";
  const protocolError = validateMcpHttpRequest(request, payload, protocolVersion, metaVersion);
  if (protocolError) return secureJson(protocolError.body, protocolError.status);

  if (Array.isArray(payload)) {
    const responses = [];
    for (const msg of payload) {
      const r = await processMcpMessage(msg, session, kv, protocolVersion);
      if (r !== null) responses.push(r);
    }
    if (responses.length === 0) return new Response(null, { status: 202, headers: { "Cache-Control": "no-store" } });
    return secureJson(responses, 200);
  }

  const single = await processMcpMessage(payload, session, kv, protocolVersion);
  if (single === null) {
    return new Response(null, { status: 202, headers: { "Cache-Control": "no-store" } });
  }
  return secureJson(single, 200);
}

async function processMcpMessage(msg, session, kv, protocolVersion = "2025-03-26") {
  if (!msg || msg.jsonrpc !== "2.0" || typeof msg.method !== "string") {
    return { jsonrpc: "2.0", id: msg?.id ?? null, error: { code: -32600, message: "Invalid Request" } };
  }
  const hasId = Object.prototype.hasOwnProperty.call(msg, "id") && msg.id !== null;
  const id = hasId ? msg.id : null;
  const params = msg.params && typeof msg.params === "object" ? msg.params : {};

  if (msg.method === "notifications/initialized" || msg.method === "notifications/cancelled") {
    if (protocolVersion === "2026-07-28") {
      return { jsonrpc: "2.0", id, error: { code: -32601, message: "Method not found: " + msg.method } };
    }
    return null;
  }
  if (msg.method === "server/discover") {
    return {
      jsonrpc: "2.0", id,
      result: {
        resultType: "complete",
        supportedVersions: SUPPORTED_MCP_PROTOCOLS,
        capabilities: { tools: { listChanged: false }, resources: { listChanged: false } },
        instructions: "Tablics provides the authenticated student schedule, homework, school events and profile. All data is private to the connected student account.",
        _meta: { "io.modelcontextprotocol/serverInfo": { name: MCP_SERVER_NAME, version: MCP_SERVER_VERSION } },
        ttlMs: 0,
        cacheScope: "private",
      },
    };
  }
  if (msg.method === "ping" && protocolVersion !== "2026-07-28") {
    return { jsonrpc: "2.0", id, result: {} };
  }
  if (msg.method === "initialize" && protocolVersion !== "2026-07-28") {
    const requested = String(params.protocolVersion || "");
    const protocolVersion = SUPPORTED_MCP_PROTOCOLS.includes(requested) ? requested : "2025-03-26";
    return {
      jsonrpc: "2.0",
      id,
      result: {
        protocolVersion,
        capabilities: {
          tools: { listChanged: false },
          resources: { listChanged: false },
        },
        serverInfo: {
          name: MCP_SERVER_NAME,
          version: MCP_SERVER_VERSION,
        },
        instructions: [
          "Ты подключён к школьному расписанию ученика в приложении Tablics (часовой пояс: Asia/Baku, UTC+4).",
          "Всегда вызывай инструменты для актуальных данных и отвечай на языке пользователя (русский, азербайджанский или английский).",
          "Примеры запросов: «Какое у меня завтра расписание?» -> get_schedule_today_tomorrow(which='tomorrow'), «Какой следующий урок?» -> get_next_lesson(), «Что задали по математике?» -> get_homework(subject='математика'), «Покажи моё расписание на неделю» -> get_week_schedule(), «Какие мероприятия и контрольные?» -> get_school_events().",
        ].join(" "),
      },
    };
  }
  if (msg.method === "tools/list") {
    return { jsonrpc: "2.0", id, result: { resultType: "complete", tools: getMcpToolsDefinition(), ttlMs: 0, cacheScope: "private" } };
  }
  if (msg.method === "tools/call") {
    const toolName = String(params.name || "");
    const args = params.arguments && typeof params.arguments === "object" ? params.arguments : {};
    const requiredScope = getMcpToolScope(toolName);
    if (!requiredScope) return { jsonrpc: "2.0", id, error: { code: -32601, message: "Tool not found: " + toolName } };
    if (!hasMcpScope(session, requiredScope)) return { jsonrpc: "2.0", id, error: { code: -32003, message: "Insufficient scope: " + requiredScope } };
    try {
      const studentData = await loadStudentContext(session.cardHash, kv);
      const result = executeMcpTool(toolName, args, studentData, new Date());
      return { jsonrpc: "2.0", id, result: { resultType: "complete", ...result } };
    } catch (err) {
      return {
        jsonrpc: "2.0",
        id,
        result: {
          isError: true,
          content: [{ type: "text", text: `Ошибка выполнения ${toolName}: ${err?.message || "неизвестная ошибка"}` }],
        },
      };
    }
  }
  if (msg.method === "resources/list") {
    return {
      jsonrpc: "2.0",
      id,
      result: {
        resultType: "complete",
        ttlMs: 0,
        cacheScope: "private",
        resources: [
          { uri: "tablics://schedule/week", name: "Weekly Schedule (Asia/Baku)", mimeType: "application/json" },
          { uri: "tablics://homework/active", name: "Active Homework", mimeType: "application/json" },
          { uri: "tablics://events/upcoming", name: "Upcoming School Events & Control Works", mimeType: "application/json" },
        ],
      },
    };
  }
  if (msg.method === "resources/read") {
    const uri = String(params.uri || "");
    const requiredScope = uri === "tablics://schedule/week" ? "schedule:read"
      : uri === "tablics://homework/active" ? "homework:read"
      : uri === "tablics://events/upcoming" ? "events:read" : "";
    if (!requiredScope) return { jsonrpc: "2.0", id, error: { code: protocolVersion === "2026-07-28" ? -32602 : -32002, message: "Resource not found" } };
    if (!hasMcpScope(session, requiredScope)) return { jsonrpc: "2.0", id, error: { code: -32003, message: "Insufficient scope: " + requiredScope } };
    const studentData = await loadStudentContext(session.cardHash, kv);
    let data = null;
    if (uri === "tablics://schedule/week") {
      data = buildWeekSchedulePayload(studentData, 0, true, new Date());
    } else if (uri === "tablics://homework/active") {
      data = buildHomeworkPayload(studentData, { onlyPending: true }, new Date());
    } else if (uri === "tablics://events/upcoming") {
      data = buildSchoolEventsPayload(studentData, { daysAhead: 30, includeControlWorks: true }, new Date());
    } else {
      return { jsonrpc: "2.0", id, error: { code: protocolVersion === "2026-07-28" ? -32602 : -32002, message: "Resource not found" } };
    }
    return {
      jsonrpc: "2.0",
      id,
      result: { resultType: "complete", ttlMs: 0, cacheScope: "private", contents: [{ uri, mimeType: "application/json", text: JSON.stringify(data, null, 2) }] },
    };
  }

  return hasId
    ? { jsonrpc: "2.0", id, error: { code: -32601, message: `Method not found: ${msg.method}` } }
    : null;
}

function decodeMcpHeaderValue(raw) {
  const value = String(raw || "");
  if (!value.startsWith("=?base64?") || !value.endsWith("?=")) return value;
  try {
    const binary = atob(value.slice(9, -2));
    const bytes = Uint8Array.from(binary, (ch) => ch.charCodeAt(0));
    return new TextDecoder().decode(bytes);
  } catch {
    return null;
  }
}

function validateMcpHttpRequest(request, payload, protocolVersion, metaVersion) {
  const supported = SUPPORTED_MCP_PROTOCOLS.includes(protocolVersion);
  if (!supported) {
    return { status: 400, body: { jsonrpc: "2.0", id: payload?.id ?? null, error: { code: -32022, message: "Unsupported protocol version", data: { supported: SUPPORTED_MCP_PROTOCOLS } } } };
  }
  if (protocolVersion !== "2026-07-28") return null;
  if (Array.isArray(payload)) {
    return { status: 400, body: { jsonrpc: "2.0", id: null, error: { code: -32020, message: "Batch requests are not supported by protocol 2026-07-28" } } };
  }
  const methodHeader = request.headers.get("Mcp-Method");
  const nameHeader = request.headers.get("Mcp-Name");
  const expectedName = payload?.method === "tools/call" ? payload?.params?.name
    : payload?.method === "resources/read" ? payload?.params?.uri : null;
  const decodedName = nameHeader === null ? null : decodeMcpHeaderValue(nameHeader);
  const mismatch = !metaVersion || metaVersion !== protocolVersion || methodHeader !== payload?.method ||
    (expectedName !== null && (decodedName === null || decodedName !== String(expectedName))) ||
    (expectedName === null && nameHeader !== null);
  if (mismatch) {
    return { status: 400, body: { jsonrpc: "2.0", id: payload?.id ?? null, error: { code: -32020, message: "MCP HTTP headers do not match request metadata" } } };
  }
  return null;
}

function getMcpToolScope(name) {
  if (["get_schedule_today_tomorrow", "get_schedule_for_date", "get_week_schedule", "get_next_lesson"].includes(name)) return "schedule:read";
  if (name === "get_homework") return "homework:read";
  if (name === "get_school_events") return "events:read";
  if (name === "get_student_profile") return "profile:read";
  return "";
}

function hasMcpScope(session, requiredScope) {
  return String(session?.scope || "").split(/\s+/).filter(Boolean).includes(requiredScope);
}

function getMcpToolsDefinition() {
  return [
    {
      name: "get_schedule_today_tomorrow",
      description: "Получить школьное расписание ученика на сегодня, завтра или оба дня сразу (часовой пояс Asia/Baku). Используй для запросов «Какое сегодня расписание?», «Какое у меня завтра расписание?», «Какие уроки завтра?».",
      inputSchema: {
        type: "object",
        properties: {
          which: { type: "string", enum: ["both", "today", "tomorrow"], default: "both", description: "Какой день показать: today, tomorrow или both." },
        },
        additionalProperties: false,
      },
    },
    {
      name: "get_schedule_for_date",
      description: "Получить расписание уроков на конкретную календарную дату YYYY-MM-DD с учётом дня недели, чётности недели и часового пояса Asia/Baku.",
      inputSchema: {
        type: "object",
        required: ["date"],
        properties: {
          date: { type: "string", pattern: "^\\d{4}-\\d{2}-\\d{2}$", description: "Дата в формате YYYY-MM-DD (например, 2026-12-28)." },
        },
        additionalProperties: false,
      },
    },
    {
      name: "get_week_schedule",
      description: "Получить полное расписание ученика на всю неделю (Пн–Вс, Asia/Baku). Используй для запросов «Покажи моё расписание на неделю», «Какие уроки на следующей неделе?».",
      inputSchema: {
        type: "object",
        properties: {
          weekOffset: { type: "integer", minimum: -4, maximum: 8, default: 0, description: "0 = текущая неделя, 1 = следующая неделя." },
          includeHomework: { type: "boolean", default: true, description: "Включать ли домашние задания в ответ." },
        },
        additionalProperties: false,
      },
    },
    {
      name: "get_homework",
      description: "Посмотреть домашние задания ученика с фильтром по предмету (понимает склонения на русском, азербайджанском и английском), статусу и дню. Используй для запросов «Что задали по математике?», «Какие у меня невыполненные ДЗ?».",
      inputSchema: {
        type: "object",
        properties: {
          subject: { type: "string", description: "Название предмета (например: математика, алгебра, fizika, math)." },
          onlyPending: { type: "boolean", default: false, description: "true — только невыполненные задания." },
          day: { type: "string", description: "Необязательный фильтр: today, tomorrow, week или дата YYYY-MM-DD." },
        },
        additionalProperties: false,
      },
    },
    {
      name: "get_next_lesson",
      description: "Определить текущий и ближайший следующий урок по реальному времени в Asia/Baku (включая переход на следующий день или после выходных). Используй для запросов «Какой следующий урок?», «Когда начинается следующий урок?».",
      inputSchema: {
        type: "object",
        properties: {},
        additionalProperties: false,
      },
    },
    {
      name: "get_school_events",
      description: "Посмотреть предстоящие школьные мероприятия, добавленные в Tablics, а также ближайшие контрольные работы/экзамены и встречи подключённого класса (Asia/Baku).",
      inputSchema: {
        type: "object",
        properties: {
          daysAhead: { type: "integer", minimum: 1, maximum: 90, default: 14, description: "На сколько дней вперёд искать события (по умолчанию 14)." },
          includeControlWorks: { type: "boolean", default: true, description: "Включать ли контрольные работы из расписания." },
          includeClassInfo: { type: "boolean", default: true, description: "Включать ли мероприятия/звонки подключённого класса." },
        },
        additionalProperties: false,
      },
    },
    {
      name: "get_student_profile",
      description: "Показать краткую информацию о подключённом аккаунте ученика (имя, класс, смена, страна, часовой пояс Asia/Baku, сводка по урокам и ДЗ).",
      inputSchema: {
        type: "object",
        properties: {},
        additionalProperties: false,
      },
    },
  ];
}

// --- Load Real Student Data from Cloudflare KV ---

async function loadStudentContext(cardHash, kv) {
  // Android WorkerKvSyncClient uses the first 16 hex characters of this digest.
  // OAuth cardHash is 32 characters, so support both persisted key formats.
  const shortCardHash = String(cardHash || "").slice(0, 16);
  const [accountRaw, fullStateRaw, shortStateRaw, bindingRaw] = await Promise.all([
    kv.get(`account:${cardHash}`, "json"),
    kv.get(`state:card_${cardHash}`, "json"),
    shortCardHash && shortCardHash !== cardHash ? kv.get(`state:card_${shortCardHash}`, "json") : Promise.resolve(null),
    kv.get(`binding:${cardHash}`, "json"),
  ]);
  const stateRaw = fullStateRaw || shortStateRaw;

  const state = stateRaw && typeof stateRaw === "object"
    ? (Object.prototype.hasOwnProperty.call(stateRaw, "data") && stateRaw.data && typeof stateRaw.data === "object" ? stateRaw.data : stateRaw)
    : {};

  let lessons = [];
  if (Array.isArray(state.lessons)) {
    lessons = state.lessons;
  } else if (typeof accountRaw?.scheduleJson === "string" && accountRaw.scheduleJson.trim()) {
    try {
      const parsed = JSON.parse(accountRaw.scheduleJson);
      if (Array.isArray(parsed?.lessons)) lessons = parsed.lessons;
    } catch {
      // Ignore malformed scheduleJson
    }
  }

  let schoolEvents = [];
  if (Array.isArray(state.schoolEvents)) {
    schoolEvents = state.schoolEvents;
  } else if (typeof accountRaw?.schoolEventsJson === "string" && accountRaw.schoolEventsJson.trim()) {
    try {
      const parsed = JSON.parse(accountRaw.schoolEventsJson);
      if (Array.isArray(parsed)) schoolEvents = parsed;
    } catch {
      // Ignore malformed schoolEventsJson
    }
  }

  let classBundle = null;
  const classId = String(bindingRaw?.classId || "").trim();
  if (classId && SAFE_ID_RE.test(classId)) {
    classBundle = await kv.get(`class:${classId}`, "json");
  }

  const languageCode = normalizeLang(state.languageCode || accountRaw?.languageCode || "ru");
  const normalizedLessons = lessons
    .filter((l) => l && typeof l === "object" && String(l.subject || "").trim())
    .map((l) => ({
      subject: String(l.subject || "").trim(),
      teacher: String(l.teacher || "").trim(),
      classroom: String(l.classroom || "").trim(),
      dayOfWeek: Number(l.dayOfWeek) || 1,
      startTime: String(l.startTime || "00:00").trim(),
      endTime: String(l.endTime || "00:00").trim(),
      type: String(l.type || "Урок").trim(),
      homework: String(l.homework || "").trim(),
      isHomeworkDone: Boolean(l.isHomeworkDone),
      homeworkUpdatedAt: Number(l.homeworkUpdatedAt) || 0,
      isControlWork: Boolean(l.isControlWork),
      controlWorkTopic: String(l.controlWorkTopic || "").trim(),
      note: String(l.note || "").trim(),
      weekType: Number(l.weekType) || 0,
      isCompleted: Boolean(l.isCompleted),
    }));

  const normalizedEvents = schoolEvents
    .filter((e) => e && typeof e === "object" && String(e.title || "").trim() && /^\d{4}-\d{2}-\d{2}$/.test(String(e.date || "").trim()))
    .map((e) => ({
      id: String(e.id || "").trim(),
      title: String(e.title || "").trim(),
      date: String(e.date || "").trim(),
      startTime: String(e.startTime || "").trim(),
      location: String(e.location || "").trim(),
      description: String(e.description || "").trim(),
      category: String(e.category || "event").trim(),
    }));

  return {
    cardHash,
    hasData: Boolean(accountRaw || stateRaw),
    firstName: String(accountRaw?.firstName || "").trim(),
    surname: String(accountRaw?.surname || "").trim(),
    role: String(accountRaw?.roleName || "STUDENT"),
    grade: Number(accountRaw?.grade) || 0,
    countryCode: String(state.countryCode || accountRaw?.countryCode || "AZ"),
    schoolShift: String(state.schoolShift || accountRaw?.schoolShiftName || "FIRST"),
    languageCode,
    lessons: normalizedLessons,
    schoolEvents: normalizedEvents,
    classBundle,
  };
}

// --- Asia/Baku Date & Time Engine ---

function getBakuNowParts(nowDate) {
  const fmt = new Intl.DateTimeFormat("en-CA", {
    timeZone: SCHOOL_TIMEZONE,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  });
  const parts = Object.fromEntries(fmt.formatToParts(nowDate).map((p) => [p.type, p.value]));
  const hour = parts.hour === "24" ? 0 : Number(parts.hour);
  const minute = Number(parts.minute);
  const dateStr = `${parts.year}-${parts.month}-${parts.day}`;
  const timeStr = `${String(hour).padStart(2, "0")}:${String(minute).padStart(2, "0")}`;
  return {
    dateStr,
    timeStr,
    hour,
    minute,
    minutesOfDay: hour * 60 + minute,
    isoDay: getIsoDayOfDate(dateStr),
    weekParity: getWeekParity(dateStr),
  };
}

function addDays(dateStr, deltaDays) {
  const [y, m, d] = dateStr.split("-").map(Number);
  const dt = new Date(Date.UTC(y, m - 1, d + deltaDays));
  return `${dt.getUTCFullYear()}-${String(dt.getUTCMonth() + 1).padStart(2, "0")}-${String(dt.getUTCDate()).padStart(2, "0")}`;
}

function isValidDateStr(dateStr) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(dateStr)) return false;
  const [y, m, d] = dateStr.split("-").map(Number);
  const dt = new Date(Date.UTC(y, m - 1, d));
  return dt.getUTCFullYear() === y && dt.getUTCMonth() === m - 1 && dt.getUTCDate() === d;
}

function getIsoDayOfDate(dateStr) {
  const [y, m, d] = dateStr.split("-").map(Number);
  const dow = new Date(Date.UTC(y, m - 1, d)).getUTCDay();
  return dow === 0 ? 7 : dow; // 1 = Mon .. 7 = Sun
}

function getIsoWeekNumber(dateStr) {
  const [y, m, d] = dateStr.split("-").map(Number);
  const dt = new Date(Date.UTC(y, m - 1, d));
  const dayNum = dt.getUTCDay() || 7;
  dt.setUTCDate(dt.getUTCDate() + 4 - dayNum);
  const yearStart = new Date(Date.UTC(dt.getUTCFullYear(), 0, 1));
  return Math.ceil((((dt - yearStart) / 86_400_000) + 1) / 7);
}

function getWeekParity(dateStr) {
  // 1 = odd ISO week, 2 = even ISO week
  return getIsoWeekNumber(dateStr) % 2 === 1 ? 1 : 2;
}

function parseTimeToMinutes(hhmm) {
  const m = String(hhmm || "").match(/^(\d{1,2}):(\d{2})$/);
  if (!m) return -1;
  const h = Number(m[1]);
  const min = Number(m[2]);
  if (h < 0 || h > 23 || min < 0 || min > 59) return -1;
  return h * 60 + min;
}

function normalizeLang(code) {
  const c = String(code || "").toLowerCase();
  if (c.startsWith("az")) return "az";
  if (c.startsWith("en")) return "en";
  return "ru";
}

function weekdayLabel(isoDay, lang) {
  return (WEEKDAY_NAMES[lang] || WEEKDAY_NAMES.ru)[isoDay] || "";
}

function lessonsForDate(allLessons, dateStr, bakuNow = null) {
  const isoDay = getIsoDayOfDate(dateStr);
  const parity = getWeekParity(dateStr);
  const isToday = bakuNow && bakuNow.dateStr === dateStr;
  return allLessons
    .filter((l) => l.dayOfWeek === isoDay && (l.weekType === 0 || l.weekType === parity))
    .sort((a, b) => parseTimeToMinutes(a.startTime) - parseTimeToMinutes(b.startTime))
    .map((l, idx) => {
      const startMin = parseTimeToMinutes(l.startTime);
      const endMin = parseTimeToMinutes(l.endTime);
      let status = "scheduled";
      if (isToday && startMin >= 0 && endMin > startMin) {
        if (bakuNow.minutesOfDay >= endMin) status = "finished";
        else if (bakuNow.minutesOfDay >= startMin) status = "ongoing";
        else status = "upcoming";
      }
      return {
        index: idx + 1,
        ...l,
        status,
      };
    });
}

function matchesSubject(subjectName, query) {
  const subj = String(subjectName || "").toLowerCase().trim();
  const q = String(query || "").toLowerCase().trim().replace(/[^\p{L}\p{N}\s]/gu, "");
  if (!q) return true;
  if (subj.includes(q) || q.includes(subj)) return true;

  // Stem prefix check (handles Russian/Azerbaijani inflections like "математике" -> "математика", "fizikadan" -> "fizika")
  const stemLen = Math.min(4, q.length);
  if (stemLen >= 4) {
    const qStem = q.slice(0, Math.min(5, q.length));
    const words = subj.split(/\s+/).filter(Boolean);
    if (words.some((w) => w.startsWith(qStem) || q.startsWith(w.slice(0, Math.min(5, w.length))))) {
      return true;
    }
  }

  for (const group of SUBJECT_SYNONYMS) {
    const qInGroup = group.some((tok) => q.includes(tok) || (tok.length >= 4 && q.startsWith(tok.slice(0, 4))));
    const sInGroup = group.some((tok) => subj.includes(tok) || (tok.length >= 4 && subj.startsWith(tok.slice(0, 4))));
    if (qInGroup && sInGroup) return true;
  }
  return false;
}

// --- MCP Tool Execution & Structured Payloads ---

function executeMcpTool(name, args, student, nowDate) {
  if (name === "get_schedule_today_tomorrow") {
    const which = ["today", "tomorrow", "both"].includes(args.which) ? args.which : "both";
    const bakuNow = getBakuNowParts(nowDate);
    const todayDate = bakuNow.dateStr;
    const tomorrowDate = addDays(todayDate, 1);
    const days = [];
    if (which === "today" || which === "both") {
      days.push(buildDayObject(student, todayDate, bakuNow, "today"));
    }
    if (which === "tomorrow" || which === "both") {
      days.push(buildDayObject(student, tomorrowDate, bakuNow, "tomorrow"));
    }
    const structured = { timezone: SCHOOL_TIMEZONE, currentTime: bakuNow.timeStr, days };
    return {
      content: [{ type: "text", text: formatDaysText(days, student.languageCode, bakuNow) }],
      structuredContent: structured,
    };
  }

  if (name === "get_schedule_for_date") {
    const dateStr = String(args.date || "").trim();
    if (!isValidDateStr(dateStr)) {
      return {
        isError: true,
        content: [{ type: "text", text: "Некорректная дата. Используйте формат YYYY-MM-DD (например, 2026-12-28)." }],
      };
    }
    const bakuNow = getBakuNowParts(nowDate);
    const dayObj = buildDayObject(student, dateStr, bakuNow, dateStr === bakuNow.dateStr ? "today" : "date");
    return {
      content: [{ type: "text", text: formatDaysText([dayObj], student.languageCode, bakuNow) }],
      structuredContent: { timezone: SCHOOL_TIMEZONE, ...dayObj },
    };
  }

  if (name === "get_week_schedule") {
    const weekOffset = Math.max(-4, Math.min(8, Number(args.weekOffset) || 0));
    const includeHomework = args.includeHomework !== false;
    const payload = buildWeekSchedulePayload(student, weekOffset, includeHomework, nowDate);
    return {
      content: [{ type: "text", text: formatDaysText(payload.days, student.languageCode, payload.now, includeHomework) }],
      structuredContent: payload,
    };
  }

  if (name === "get_homework") {
    const payload = buildHomeworkPayload(student, args, nowDate);
    return {
      content: [{ type: "text", text: formatHomeworkText(payload, student.languageCode) }],
      structuredContent: payload,
    };
  }

  if (name === "get_next_lesson") {
    const payload = buildNextLessonPayload(student, nowDate);
    return {
      content: [{ type: "text", text: formatNextLessonText(payload, student.languageCode) }],
      structuredContent: payload,
    };
  }

  if (name === "get_school_events") {
    const payload = buildSchoolEventsPayload(student, args, nowDate);
    return {
      content: [{ type: "text", text: formatSchoolEventsText(payload, student.languageCode) }],
      structuredContent: payload,
    };
  }

  if (name === "get_student_profile") {
    const bakuNow = getBakuNowParts(nowDate);
    const pendingHw = student.lessons.filter((l) => l.homework && !l.isHomeworkDone).length;
    const payload = {
      timezone: SCHOOL_TIMEZONE,
      currentDate: bakuNow.dateStr,
      currentTime: bakuNow.timeStr,
      name: [student.firstName, student.surname].filter(Boolean).join(" ").trim() || "Student",
      role: student.role,
      grade: student.grade,
      schoolShift: student.schoolShift,
      countryCode: student.countryCode,
      languageCode: student.languageCode,
      totalLessons: student.lessons.length,
      pendingHomeworkCount: pendingHw,
      schoolEventsCount: student.schoolEvents.length,
      hasClassBinding: Boolean(student.classBundle?.classroom?.name),
      className: student.classBundle?.classroom?.name || "",
    };
    const text = [
      `Профиль Tablics (${SCHOOL_TIMEZONE}, ${bakuNow.dateStr} ${bakuNow.timeStr}):`,
      `Имя: ${payload.name}${payload.grade > 0 ? `, класс ${payload.grade}` : ""}`,
      `Смена: ${payload.schoolShift === "SECOND" ? "2-я" : "1-я"} | Уроков в расписании: ${payload.totalLessons}`,
      `Невыполненных ДЗ: ${pendingHw} | Школьных мероприятий: ${payload.schoolEventsCount}`,
      payload.className ? `Подключённый класс: ${payload.className}` : "",
    ].filter(Boolean).join("\n");
    return { content: [{ type: "text", text }], structuredContent: payload };
  }

  return {
    isError: true,
    content: [{ type: "text", text: `Unknown tool: ${name}` }],
  };
}

function buildDayObject(student, dateStr, bakuNow, label) {
  const isoDay = getIsoDayOfDate(dateStr);
  const lessons = lessonsForDate(student.lessons, dateStr, bakuNow);
  return {
    label,
    date: dateStr,
    isoDay,
    weekday: weekdayLabel(isoDay, student.languageCode),
    weekParity: getWeekParity(dateStr),
    lessonsCount: lessons.length,
    lessons,
  };
}

function buildWeekSchedulePayload(student, weekOffset, includeHomework, nowDate) {
  const bakuNow = getBakuNowParts(nowDate);
  const mondayStr = addDays(bakuNow.dateStr, -(bakuNow.isoDay - 1) + weekOffset * 7);
  const days = [];
  for (let i = 0; i < 7; i++) {
    const dateStr = addDays(mondayStr, i);
    const dayObj = buildDayObject(student, dateStr, bakuNow, dateStr === bakuNow.dateStr ? "today" : "week");
    if (!includeHomework) {
      dayObj.lessons = dayObj.lessons.map((l) => ({ ...l, homework: "", isHomeworkDone: false }));
    }
    days.push(dayObj);
  }
  return {
    timezone: SCHOOL_TIMEZONE,
    weekOffset,
    startDate: mondayStr,
    endDate: addDays(mondayStr, 6),
    now: bakuNow,
    days,
  };
}

function buildHomeworkPayload(student, args, nowDate) {
  const bakuNow = getBakuNowParts(nowDate);
  const subjectFilter = String(args?.subject || "").trim();
  const onlyPending = Boolean(args?.onlyPending);
  const dayFilter = String(args?.day || "").trim().toLowerCase();

  let allowedIsoDays = null;
  if (dayFilter === "today") allowedIsoDays = new Set([bakuNow.isoDay]);
  else if (dayFilter === "tomorrow") allowedIsoDays = new Set([getIsoDayOfDate(addDays(bakuNow.dateStr, 1))]);
  else if (isValidDateStr(dayFilter)) allowedIsoDays = new Set([getIsoDayOfDate(dayFilter)]);

  const items = student.lessons
    .filter((l) => l.homework.length > 0)
    .filter((l) => !onlyPending || !l.isHomeworkDone)
    .filter((l) => !allowedIsoDays || allowedIsoDays.has(l.dayOfWeek))
    .filter((l) => matchesSubject(l.subject, subjectFilter))
    .sort((a, b) => a.dayOfWeek - b.dayOfWeek || parseTimeToMinutes(a.startTime) - parseTimeToMinutes(b.startTime))
    .map((l) => ({
      subject: l.subject,
      homework: l.homework,
      isDone: l.isHomeworkDone,
      dayOfWeek: l.dayOfWeek,
      weekday: weekdayLabel(l.dayOfWeek, student.languageCode),
      startTime: l.startTime,
      teacher: l.teacher,
      classroom: l.classroom,
      isControlWork: l.isControlWork,
      controlWorkTopic: l.controlWorkTopic,
    }));

  return {
    timezone: SCHOOL_TIMEZONE,
    currentDate: bakuNow.dateStr,
    subjectFilter: subjectFilter || null,
    onlyPending,
    totalCount: items.length,
    pendingCount: items.filter((i) => !i.isDone).length,
    items,
  };
}

function buildNextLessonPayload(student, nowDate) {
  const bakuNow = getBakuNowParts(nowDate);
  const todayLessons = lessonsForDate(student.lessons, bakuNow.dateStr, bakuNow);
  const currentLesson = todayLessons.find((l) => l.status === "ongoing") || null;
  let minutesUntilCurrentEnds = null;
  if (currentLesson) {
    minutesUntilCurrentEnds = Math.max(0, parseTimeToMinutes(currentLesson.endTime) - bakuNow.minutesOfDay);
  }

  for (let offset = 0; offset < 7; offset++) {
    const dateStr = addDays(bakuNow.dateStr, offset);
    const dayLessons = lessonsForDate(student.lessons, dateStr, bakuNow);
    const candidate = dayLessons.find((l) => {
      if (offset === 0) return parseTimeToMinutes(l.startTime) > bakuNow.minutesOfDay;
      return true;
    });
    if (candidate) {
      const minutesUntilStart = offset * 1440 + parseTimeToMinutes(candidate.startTime) - bakuNow.minutesOfDay;
      return {
        timezone: SCHOOL_TIMEZONE,
        currentDate: bakuNow.dateStr,
        currentTime: bakuNow.timeStr,
        currentLesson,
        minutesUntilCurrentEnds,
        nextLesson: {
          ...candidate,
          date: dateStr,
          weekday: weekdayLabel(getIsoDayOfDate(dateStr), student.languageCode),
          daysAway: offset,
          minutesUntilStart: Math.max(0, minutesUntilStart),
        },
      };
    }
  }

  return {
    timezone: SCHOOL_TIMEZONE,
    currentDate: bakuNow.dateStr,
    currentTime: bakuNow.timeStr,
    currentLesson,
    minutesUntilCurrentEnds,
    nextLesson: null,
  };
}

function buildSchoolEventsPayload(student, args, nowDate) {
  const bakuNow = getBakuNowParts(nowDate);
  const daysAhead = Math.max(1, Math.min(90, Number(args?.daysAhead) || 14));
  const includeControlWorks = args?.includeControlWorks !== false;
  const includeClassInfo = args?.includeClassInfo !== false;
  const endDate = addDays(bakuNow.dateStr, daysAhead);

  const events = [];

  for (const ev of student.schoolEvents) {
    if (ev.date >= bakuNow.dateStr && ev.date <= endDate) {
      events.push({
        source: "tablics_event",
        id: ev.id,
        title: ev.title,
        date: ev.date,
        weekday: weekdayLabel(getIsoDayOfDate(ev.date), student.languageCode),
        startTime: ev.startTime,
        location: ev.location,
        description: ev.description,
        category: ev.category || "event",
      });
    }
  }

  if (includeControlWorks) {
    for (let offset = 0; offset <= Math.min(daysAhead, 14); offset++) {
      const dateStr = addDays(bakuNow.dateStr, offset);
      const dayLessons = lessonsForDate(student.lessons, dateStr, bakuNow);
      for (const l of dayLessons) {
        if (!l.isControlWork) continue;
        if (offset === 0 && l.status === "finished") continue;
        events.push({
          source: "control_work",
          title: `Контрольная: ${l.subject}${l.controlWorkTopic ? ` — ${l.controlWorkTopic}` : ""}`,
          date: dateStr,
          weekday: weekdayLabel(getIsoDayOfDate(dateStr), student.languageCode),
          startTime: l.startTime,
          location: l.classroom,
          description: l.note || l.controlWorkTopic || "",
          category: "exam",
        });
      }
    }
  }

  if (includeClassInfo && student.classBundle?.classroom) {
    const cls = student.classBundle.classroom;
    const ideas = Array.isArray(student.classBundle.ideas) ? student.classBundle.ideas.slice(-5) : [];
    for (const idea of ideas) {
      if (idea?.title) {
        events.push({
          source: "class_idea",
          title: `Класс (${cls.name || ""}): ${idea.title}`,
          date: bakuNow.dateStr,
          weekday: weekdayLabel(bakuNow.isoDay, student.languageCode),
          startTime: "",
          location: cls.name || "",
          description: String(idea.description || "").slice(0, 160),
          category: "class",
        });
      }
    }
  }

  events.sort((a, b) => a.date.localeCompare(b.date) || (a.startTime || "99:99").localeCompare(b.startTime || "99:99"));
  return {
    timezone: SCHOOL_TIMEZONE,
    fromDate: bakuNow.dateStr,
    toDate: endDate,
    totalCount: events.length,
    events,
  };
}

// --- Human-Readable Formatting ---

function formatDaysText(days, lang, bakuNow, includeHomework = true) {
  const lines = [`Часовой пояс: ${SCHOOL_TIMEZONE} (сейчас ${bakuNow.dateStr} ${bakuNow.timeStr})`];
  for (const d of days) {
    lines.push("");
    lines.push(`📅 ${d.weekday}, ${d.date} (${d.lessonsCount} ур.)`);
    if (d.lessons.length === 0) {
      lines.push("  Уроков нет.");
      continue;
    }
    for (const l of d.lessons) {
      const room = l.classroom ? ` | каб. ${l.classroom}` : "";
      const teacher = l.teacher ? ` | ${l.teacher}` : "";
      const cw = l.isControlWork ? ` | ⚠ Контрольная${l.controlWorkTopic ? `: ${l.controlWorkTopic}` : ""}` : "";
      const hw = includeHomework && l.homework ? ` | ДЗ (${l.isHomeworkDone ? "выполнено" : "нужно сделать"}): ${l.homework}` : "";
      const st = l.status === "ongoing" ? " [ИДЁТ СЕЙЧАС]" : l.status === "finished" ? " [прошёл]" : "";
      lines.push(`  ${l.index}. ${l.startTime}–${l.endTime} ${l.subject}${room}${teacher}${cw}${hw}${st}`);
    }
  }
  return lines.join("\n");
}

function formatHomeworkText(payload) {
  if (payload.items.length === 0) {
    return payload.subjectFilter
      ? `По предмету «${payload.subjectFilter}» домашних заданий не найдено.`
      : "Активных домашних заданий в Tablics не найдено.";
  }
  const lines = [`Домашние задания (всего: ${payload.totalCount}, не выполнено: ${payload.pendingCount}):`];
  for (const i of payload.items) {
    const status = i.isDone ? "✅ Выполнено" : "⏳ Нужно сделать";
    lines.push(`• ${i.subject} (${i.weekday}, ${i.startTime}) — ${i.homework} [${status}]`);
  }
  return lines.join("\n");
}

function formatNextLessonText(payload) {
  const lines = [`Текущее время (${SCHOOL_TIMEZONE}): ${payload.currentDate} ${payload.currentTime}`];
  if (payload.currentLesson) {
    lines.push(`Сейчас идёт: ${payload.currentLesson.subject} (${payload.currentLesson.startTime}–${payload.currentLesson.endTime}), осталось ~${payload.minutesUntilCurrentEnds} мин.`);
  }
  if (!payload.nextLesson) {
    lines.push("Ближайших уроков в ближайшие 7 дней не найдено.");
    return lines.join("\n");
  }
  const n = payload.nextLesson;
  const when = n.daysAway === 0 ? `через ${n.minutesUntilStart} мин` : `${n.weekday}, ${n.date}`;
  const room = n.classroom ? `, каб. ${n.classroom}` : "";
  const hw = n.homework ? ` | ДЗ: ${n.homework}${n.isHomeworkDone ? " (выполнено)" : ""}` : "";
  lines.push(`Следующий урок (${when}): ${n.startTime}–${n.endTime} ${n.subject}${room}${hw}`);
  return lines.join("\n");
}

function formatSchoolEventsText(payload) {
  if (payload.events.length === 0) {
    return `С ${payload.fromDate} по ${payload.toDate} (${SCHOOL_TIMEZONE}) школьных мероприятий и контрольных не запланировано.`;
  }
  const lines = [`Школьные мероприятия и контрольные (${payload.fromDate} — ${payload.toDate}, ${SCHOOL_TIMEZONE}):`];
  for (const ev of payload.events) {
    const time = ev.startTime ? ` ${ev.startTime}` : "";
    const loc = ev.location ? ` | ${ev.location}` : "";
    const desc = ev.description ? ` — ${ev.description}` : "";
    lines.push(`• ${ev.date} (${ev.weekday})${time}: ${ev.title}${loc}${desc}`);
  }
  return lines.join("\n");
}

// --- OAuth HTML Templates (strictly escaped, zero JS required) ---

function renderOAuthErrorPage(message) {
  return `<!DOCTYPE html><html lang="ru"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Tablics — Ошибка входа</title>
<style>body{font-family:system-ui,-apple-system,sans-serif;background:#0f172a;color:#e2e8f0;margin:0;padding:24px;display:flex;align-items:center;justify-content:center;min-height:100vh}.card{background:#1e293b;border:1px solid #334155;border-radius:24px;padding:28px;max-width:420px;width:100%;box-shadow:0 20px 50px rgba(0,0,0,.35)}h1{font-size:20px;margin:0 0 10px;color:#f87171}p{font-size:14px;line-height:1.5;color:#cbd5e1;margin:0}</style>
</head><body><div class="card"><h1>Ошибка авторизации</h1><p>${escapeHtml(message)}</p></div></body></html>`;
}

function renderOAuthConsentPage({ clientName, scope, csrfToken, error, cardId }) {
  const scopeList = String(scope || "").split(/\s+/).filter(Boolean).map((s) => {
    if (s === "schedule:read") return "Просмотр расписания (сегодня, завтра, дата, неделя)";
    if (s === "homework:read") return "Просмотр домашних заданий";
    if (s === "events:read") return "Просмотр школьных мероприятий и контрольных";
    return s;
  });
  const scopesHtml = scopeList.map((t) => `<li>${escapeHtml(t)}</li>`).join("");
  const errHtml = error ? `<div class="err">${escapeHtml(error)}</div>` : "";
  return `<!DOCTYPE html><html lang="ru"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Подключение Tablics к ${escapeHtml(clientName)}</title>
<style>
*{box-sizing:border-box}body{font-family:system-ui,-apple-system,sans-serif;background:linear-gradient(160deg,#0f172a,#1e1b4b);color:#f8fafc;margin:0;padding:20px;display:flex;align-items:center;justify-content:center;min-height:100vh}
.card{background:rgba(30,41,59,.96);border:1px solid rgba(148,163,184,.25);border-radius:26px;padding:26px;max-width:440px;width:100%;box-shadow:0 24px 60px rgba(0,0,0,.4)}
.badge{display:inline-block;background:rgba(99,102,241,.22);color:#c7d2fe;border:1px solid rgba(129,140,248,.4);border-radius:999px;padding:5px 12px;font-size:12px;font-weight:700;margin-bottom:12px}
h1{font-size:21px;margin:0 0 8px}p{font-size:13px;color:#cbd5e1;line-height:1.45;margin:0 0 14px}
ul{margin:0 0 16px;padding-left:18px;font-size:13px;color:#e2e8f0}li{margin:4px 0}
.err{background:rgba(239,68,68,.18);border:1px solid rgba(248,113,113,.5);color:#fecaca;border-radius:14px;padding:10px 12px;font-size:13px;margin-bottom:14px}
label{display:block;font-size:12px;font-weight:600;color:#cbd5e1;margin:10px 0 5px}
input{width:100%;padding:12px 14px;border-radius:14px;border:1px solid #475569;background:#0f172a;color:#f8fafc;font-size:15px}
.sep{text-align:center;font-size:12px;color:#94a3b8;margin:14px 0 6px}
.btns{display:flex;gap:10px;margin-top:18px}
button{flex:1;padding:13px;border-radius:999px;border:0;font-weight:700;font-size:14px;cursor:pointer}
.ok{background:#6366f1;color:#fff}.cancel{background:#334155;color:#e2e8f0}
</style></head><body><div class="card">
<span class="badge">Tablics • MCP (Asia/Baku)</span>
<h1>Подключить ${escapeHtml(clientName)}?</h1>
<p>Приложение получит доступ <strong>только к вашим</strong> данным в режиме чтения:</p>
<ul>${scopesHtml}</ul>
${errHtml}
<form method="POST" action="/oauth/authorize">
<input type="hidden" name="csrf" value="${escapeHtml(csrfToken)}">
<label for="link_code">Вариант 1: 6-значный код из Tablics (Настройки → ChatGPT и MCP)</label>
<input id="link_code" name="link_code" inputmode="numeric" maxlength="6" placeholder="123456" autocomplete="one-time-code">
<div class="sep">— или вход по ID карты —</div>
<label for="card_id">Card ID (8 символов)</label>
<input id="card_id" name="card_id" maxlength="8" placeholder="A7K2M9P4" value="${escapeHtml(cardId)}" autocomplete="username">
<label for="password">Пароль аккаунта</label>
<input id="password" name="password" type="password" placeholder="••••••" autocomplete="current-password">
<div class="btns">
<button type="submit" name="action" value="deny" class="cancel">Отмена</button>
<button type="submit" name="action" value="approve" class="ok">Разрешить</button>
</div>
</form></div></body></html>`;
}
