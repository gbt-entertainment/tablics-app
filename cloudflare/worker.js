export { OAuthAtomicState } from "./oauth-atomic-state.js";
import { handleMcpRoute } from "./mcp-module.js";

// Unified Cloudflare Worker for Tablics (https://tablics.shamxalrasul.workers.dev).
// Uses KV Namespace binding variable name: Tablics (env.Tablics)
// Optional Workers AI binding variable name: AI (env.AI)
// Optional Email verification secrets: RESEND_API_KEY, MAIL_FROM

const ROTATION_INTERVAL_MS = 6 * 60 * 60 * 1000;
const CLOCK_SKEW_GRACE_MS = 2 * 60 * 1000;
const SAFE_ID_RE = /^[A-Za-z0-9_-]{1,64}$/;
const MAX_BODY_BYTES = 150_000;
const MAX_EVENTS = 400;

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname.replace(/\/+$/, "") || "/";
    const method = request.method.toUpperCase();

    if (method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }

    // 0. Tablics MCP & OAuth 2.1 routes (/mcp, /.well-known/oauth-*, /oauth/*, /privacy, /terms)
    const mcpResponse = await handleMcpRoute(request, env, path, method);
    if (mcpResponse) return mcpResponse;

    const kv = env.Tablics;
    const resendApiKey = env.RESEND_API_KEY;

    // 1. Health & authoritative UTC clock
    if (method === "GET" && path === "/api/health") {
      return json({
        ok: true,
        serverTimeMs: Date.now(),
        rotationIntervalMs: ROTATION_INTERVAL_MS,
        kvConfigured: Boolean(kv),
        aiConfigured: Boolean(env.AI),
        emailConfigured: Boolean(resendApiKey),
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

    // 5. Email verification endpoints
    if (method === "POST" && path === "/api/auth/send-code") {
      return handleSendEmailCode(request, env, kv, resendApiKey);
    }
    if (method === "POST" && path === "/api/auth/verify-code") {
      return handleVerifyEmailCode(request, kv);
    }

    // 6. Create class
    if (method === "POST" && path === "/api/classes") {
      return handleCreateClass(request, kv);
    }

    // 7. Resolve 6-hour rotating invite code
    if (method === "POST" && path === "/api/classes/resolve-code") {
      return handleResolveCode(request, kv);
    }

    // 8. Join class by 6-hour rotating invite code
    if (method === "POST" && path === "/api/classes/join") {
      return handleJoinClass(request, kv);
    }

    // 9. Class snapshot GET / PUT
    const classMatch = path.match(/^\/api\/classes\/([A-Za-z0-9_-]{1,64})$/);
    if (classMatch) {
      const classId = classMatch[1];
      if (method === "GET") return handleGetClass(classId, kv);
      if (method === "PUT") return handlePutClass(classId, request, kv);
    }

    // 10. Class events GET / POST
    const evMatch = path.match(/^\/api\/classes\/([A-Za-z0-9_-]{1,64})\/events$/);
    if (evMatch) {
      const classId = evMatch[1];
      if (method === "GET") return handleGetEvents(classId, url, kv);
      if (method === "POST") return handlePostEvent(classId, request, kv);
    }

    // 11. WebRTC signals GET / POST
    const sigMatch = path.match(/^\/api\/classes\/([A-Za-z0-9_-]{1,64})\/signals$/);
    if (sigMatch) {
      const classId = sigMatch[1];
      if (method === "GET") return handleGetSignals(classId, url, kv);
      if (method === "POST") return handlePostSignal(classId, request, kv);
    }

    // 12. Passport -> Class binding GET / PUT
    const bindMatch = path.match(/^\/api\/bindings\/([A-Za-z0-9_-]{1,64})$/);
    if (bindMatch) {
      const cardHash = bindMatch[1];
      if (method === "GET") return handleKvGet(`binding:${cardHash}`, kv);
      if (method === "PUT") return handleKvPut(`binding:${cardHash}`, request, kv);
    }

    // 13. Passport account record GET / PUT
    const acctMatch = path.match(/^\/api\/accounts\/([A-Za-z0-9_-]{1,64})$/);
    if (acctMatch) {
      const cardHash = acctMatch[1];
      if (method === "GET") return handleKvGet(`account:${cardHash}`, kv);
      if (method === "PUT") return handleKvPut(`account:${cardHash}`, request, kv);
    }

    return json({ ok: false, error: "Not found" }, 404);
  },
};

async function handleSendEmailCode(request, env, kv, resendApiKey) {
  const body = await readJson(request);
  const email = String(body?.email || "").trim().toLowerCase();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    return json({ ok: false, error: "Invalid email" }, 400);
  }
  if (!resendApiKey) {
    return json({ ok: false, error: "RESEND_API_KEY is not configured" }, 503);
  }

  const code = String(randomInt(100_000, 999_999));
  const codeHash = await sha256Hex(`${email}:${code}`);
  await kv.put(`email_otp:${email}`, JSON.stringify({ codeHash, attempts: 0 }), {
    expirationTtl: 600,
  });

  const from = env.MAIL_FROM || "Tablics <onboarding@resend.dev>";
  const res = await fetch("https://api.resend.com/emails", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${resendApiKey}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      from,
      to: [email],
      subject: "Код подтверждения для Tablics",
      text: `Ваш код подтверждения: ${code}. Он действует 10 минут.`,
    }),
  });

  if (!res.ok) {
    return json({ ok: false, error: "Failed to send email" }, 502);
  }
  return json({ ok: true, expiresInSec: 600 }, 200);
}

async function handleVerifyEmailCode(request, kv) {
  const body = await readJson(request);
  const email = String(body?.email || "").trim().toLowerCase();
  const code = String(body?.code || "").replace(/\D/g, "");
  const cardHash = sanitizeKey(body?.cardHash || "");

  if (!email || code.length !== 6) {
    return json({ ok: false, error: "Email and 6-digit code required" }, 400);
  }

  const raw = await kv.get(`email_otp:${email}`, "json");
  if (!raw) {
    return json({ ok: false, error: "Code expired or not found" }, 400);
  }
  if ((raw.attempts || 0) >= 5) {
    await kv.delete(`email_otp:${email}`);
    return json({ ok: false, error: "Too many attempts" }, 429);
  }

  const expectedHash = await sha256Hex(`${email}:${code}`);
  if (expectedHash !== raw.codeHash) {
    await kv.put(
      `email_otp:${email}`,
      JSON.stringify({ ...raw, attempts: (raw.attempts || 0) + 1 }),
      { expirationTtl: 600 }
    );
    return json({ ok: false, error: "Invalid code" }, 400);
  }

  await kv.delete(`email_otp:${email}`);
  const verifiedAtMs = Date.now();

  if (cardHash) {
    const existing = (await kv.get(`account:${cardHash}`, "json")) || {};
    await kv.put(
      `account:${cardHash}`,
      JSON.stringify({
        ...existing,
        email,
        emailVerified: true,
        emailVerifiedAtMs: verifiedAtMs,
      })
    );
  }

  return json({ ok: true, verified: true, email, emailVerifiedAtMs: verifiedAtMs }, 200);
}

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
          slot,
          expiresAtMs,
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
  const activeCode = await codeForSlot(inviteSecret, Math.floor(now / ROTATION_INTERVAL_MS));
  const bundle = await kv.get(`class:${classId}`, "json");
  if (!bundle || !bundle.classroom) return json({ error: "Class snapshot missing" }, 404);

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
  bundle.classroom.inviteCode = activeCode;
  bundle.classroom.inviteSecret = inviteSecret;
  bundle.classroom.codeExpiresAtMs = expiresAtMs;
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
    const now = Date.now();
    const slot = Math.floor(now / ROTATION_INTERVAL_MS);
    bundle.classroom.inviteCode = await codeForSlot(bundle.classroom.inviteSecret, slot);
    bundle.classroom.codeExpiresAtMs = (slot + 1) * ROTATION_INTERVAL_MS;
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
  return json({ ok: true }, 200);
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
    "Access-Control-Allow-Methods": "GET,POST,PUT,DELETE,OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type,User-Agent,Authorization,Accept,MCP-Protocol-Version,Mcp-Session-Id",
  };
}

function json(data, status) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json", ...corsHeaders() },
  });
}

function randomInt(min, max) {
  const range = max - min + 1;
  const maxValid = Math.floor(0x100000000 / range) * range;
  const buf = new Uint32Array(1);
  let val;
  do {
    crypto.getRandomValues(buf);
    val = buf[0];
  } while (val >= maxValid);
  return min + (val % range);
}

async function sha256Hex(input) {
  const enc = new TextEncoder();
  const digest = await crypto.subtle.digest("SHA-256", enc.encode(input));
  return Array.from(new Uint8Array(digest), (b) => b.toString(16).padStart(2, "0")).join("");
}
