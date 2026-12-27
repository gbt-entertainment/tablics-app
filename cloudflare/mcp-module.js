// Tablics MCP (Streamable HTTP) & OAuth 2.1 module v1.2.0
// Adds: one-time CSRF protection, debug+release assetlinks.json support,
// and /api/mcp/link-code, /api/mcp/tokens, /api/mcp/tokens/revoke.
// OAuth sessions and authorization codes use SQLite DO; clients and tokens remain in env.Tablics KV.

const APP_NAME = "Tablics";
const APP_VERSION = "1.2.0";
const APP_DESC = "Tablics is a school schedule assistant. Connect your Tablics account and ask ChatGPT about daily lessons, homework, upcoming classes and school events.";
const TIMEZONE = "Asia/Baku";
const ALL_SCOPES = ["schedule:read", "homework:read", "events:read", "profile:read"];
const SCOPE_DESC = {
  "schedule:read": "Просмотр расписания на сегодня, завтра, неделю и следующего урока",
  "homework:read": "Просмотр домашних заданий и статуса выполнения",
  "events:read": "Просмотр школьных мероприятий и контрольных работ",
  "profile:read": "Базовый профиль (имя, класс, смена)",
};
const ACCESS_TTL = 3600;
const REFRESH_TTL = 30 * 24 * 3600;
const CODE_TTL = 300;
const LINK_CODE_TTL = 300;
const SESSION_TTL = 600;
const CLIENT_TTL = 180 * 24 * 3600;
const DAY_NAMES = ["", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"];
const CANCEL_RE = /отмен|cancel|ləğv|legv/i;
const DATE_RE = /^(\d{4})-(\d{2})-(\d{2})$/;
const TIME_RE = /^(\d{1,2}):(\d{2})$/;
const TECH_EVENTS = new Set(["CODE_ROTATED", "CODE_ROTATE", "INVITE_ROTATED", "MEMBER_JOIN", "MEMBER_LEAVE"]);
const SESS_RE = /^tbs_[A-Za-z0-9_-]{16,80}$/;
const enc = new TextEncoder();

export async function handleMcpRoute(request, env, path, method) {
  const isMcp = path === "/mcp";
  const isPrm = path === "/.well-known/oauth-protected-resource" || path === "/.well-known/oauth-protected-resource/mcp";
  const isAsm = path === "/.well-known/oauth-authorization-server";
  const isAssetLinks = path === "/.well-known/assetlinks.json";
  const isOAuth = path.startsWith("/oauth/");
  const isMcpApi = path === "/api/mcp/link-code" || path === "/api/mcp/tokens" || path === "/api/mcp/tokens/revoke";
  const isPolicy = path === "/privacy" || path === "/terms";
  if (!isMcp && !isPrm && !isAsm && !isAssetLinks && !isOAuth && !isMcpApi && !isPolicy) return null;

  const url = new URL(request.url);
  const baseUrl = url.protocol + "//" + url.host;
  const prmUrl = baseUrl + "/.well-known/oauth-protected-resource";

  if (isAssetLinks && method === "GET") {
    return jsonRes(buildAssetLinks(env), 200, { "Cache-Control": "public, max-age=300" });
  }

  if (isPrm && method === "GET") {
    return jsonRes({
      resource: baseUrl + "/mcp",
      authorization_servers: [baseUrl],
      scopes_supported: ALL_SCOPES,
      bearer_methods_supported: ["header"],
      resource_name: APP_NAME,
      resource_documentation: baseUrl + "/privacy",
    });
  }

  if (isAsm && method === "GET") {
    return jsonRes({
      issuer: baseUrl,
      authorization_endpoint: baseUrl + "/oauth/authorize",
      token_endpoint: baseUrl + "/oauth/token",
      registration_endpoint: baseUrl + "/oauth/register",
      revocation_endpoint: baseUrl + "/oauth/revoke",
      response_types_supported: ["code"],
      response_modes_supported: ["query"],
      grant_types_supported: ["authorization_code", "refresh_token"],
      token_endpoint_auth_methods_supported: ["none", "client_secret_post", "client_secret_basic"],
      code_challenge_methods_supported: ["S256"],
      scopes_supported: ALL_SCOPES,
      android_app_consent_endpoint: baseUrl + "/oauth/app-consent",
      android_session_endpoint: baseUrl + "/oauth/session",
      android_approve_endpoint: baseUrl + "/oauth/app-approve",
      mcp_link_code_endpoint: baseUrl + "/api/mcp/link-code",
      mcp_tokens_endpoint: baseUrl + "/api/mcp/tokens",
      mcp_tokens_revoke_endpoint: baseUrl + "/api/mcp/tokens/revoke",
    });
  }

  if (path === "/privacy" && method === "GET") {
    return htmlRes(policyHtml("Privacy Policy", "<h1>Privacy Policy — Tablics</h1><p>" + APP_DESC + "</p><h2>Data Access</h2><p>Read-only access to the authenticated student's own schedule, homework, and school events.</p><h2>Security & Minors</h2><p>Access tokens are never passed via deep links. Authorization codes are single-use and bound to PKCE S256. Tokens are hashed with SHA-256 at rest and can be revoked anytime via ChatGPT or /api/mcp/tokens/revoke.</p>"));
  }
  if (path === "/terms" && method === "GET") {
    return htmlRes(policyHtml("Terms of Service", "<h1>Terms of Service — Tablics</h1><p>Tablics provides read-only schedule access via ChatGPT for your own school account only.</p>"));
  }

  if (!env.Tablics) return jsonRes({ error: "server_error", error_description: "KV binding Tablics not configured" }, 503);

  // Android / Account MCP management routes
  if ((path === "/api/mcp/link-code" || path.startsWith("/oauth/")) && !env.OAUTH_ATOMIC_STATE) {
    return jsonRes({ error: "server_error", error_description: "OAuth Durable Object binding is not configured" }, 503);
  }
  if (path === "/api/mcp/link-code" && method === "POST") return handleMcpLinkCode(request, env);
  if (path === "/api/mcp/tokens" && method === "POST") return handleMcpListTokens(request, env.Tablics);
  if (path === "/api/mcp/tokens/revoke" && method === "POST") return handleMcpRevokeTokens(request, env.Tablics);

  // OAuth 2.1 routes
  if (path === "/oauth/register" && method === "POST") return handleRegister(request, env.Tablics);
  if (path === "/oauth/authorize" && method === "GET") return handleAuthorizeGet(request, env, baseUrl);
  if (path === "/oauth/authorize" && method === "POST") return handleAuthorizePost(request, env, baseUrl);
  if (path === "/oauth/app-consent" && method === "GET") return handleAppConsentGet(request, env, baseUrl);
  if (path === "/oauth/session" && method === "GET") return handleGetSession(request, env);
  if (path === "/oauth/session-status" && method === "GET") return handleSessionStatus(request, env);
  if (path === "/oauth/session-complete" && method === "GET") return handleSessionComplete(request, env);
  if (path === "/oauth/app-approve" && method === "POST") return handleAppApprove(request, env);
  if (path === "/oauth/token" && method === "POST") return handleToken(request, env);
  if (path === "/oauth/revoke" && method === "POST") return handleRevoke(request, env.Tablics);

  if (isMcp) {
    const auth = await authenticateBearer(request, env.Tablics);
    if (!auth) {
      return jsonRes(
        { error: "unauthorized", error_description: "Valid OAuth 2.1 Bearer token required." },
        401,
        { "WWW-Authenticate": 'Bearer resource_metadata="' + prmUrl + '", scope="' + ALL_SCOPES.join(" ") + '"' }
      );
    }
    const ok = await rateLimit(env.Tablics, "mcp", auth.cardHash.slice(0, 12) + ":" + clientIp(request), 120, 60);
    if (!ok) return jsonRes({ error: "too_many_requests" }, 429);
    return handleMcpHttp(request, env.Tablics, auth, prmUrl);
  }

  return jsonRes({ error: "method_not_allowed" }, 405);
}

// Supports separate debug & release SHA-256 certificate fingerprints without inventing fake values.
function buildAssetLinks(env) {
  if (env.ANDROID_ASSETLINKS_JSON) {
    try {
      const parsed = JSON.parse(env.ANDROID_ASSETLINKS_JSON);
      if (Array.isArray(parsed)) return parsed;
    } catch {}
  }
  const entries = [];
  const pkg = String(env.ANDROID_PACKAGE_NAME || "").trim();
  const debugPkg = String(env.ANDROID_DEBUG_PACKAGE_NAME || pkg).trim();
  const splitFps = (raw) => String(raw || "").split(",").map((s) => s.trim()).filter(Boolean);

  const combinedFps = splitFps(env.ANDROID_SHA256_FINGERPRINTS);
  const releaseFps = splitFps(env.ANDROID_SHA256_RELEASE);
  const debugFps = splitFps(env.ANDROID_SHA256_DEBUG);

  if (pkg && (releaseFps.length || combinedFps.length)) {
    entries.push({
      relation: ["delegate_permission/common.handle_all_urls"],
      target: {
        namespace: "android_app",
        package_name: pkg,
        sha256_cert_fingerprints: [...new Set([...releaseFps, ...combinedFps])],
      },
    });
  }
  if (debugPkg && debugFps.length) {
    if (debugPkg === pkg && entries.length > 0) {
      entries[0].target.sha256_cert_fingerprints = [
        ...new Set([...entries[0].target.sha256_cert_fingerprints, ...debugFps]),
      ];
    } else {
      entries.push({
        relation: ["delegate_permission/common.handle_all_urls"],
        target: {
          namespace: "android_app",
          package_name: debugPkg,
          sha256_cert_fingerprints: [...new Set(debugFps)],
        },
      });
    }
  }
  return entries;
}

// ---------- Account MCP Management APIs ----------
async function authenticateBodyAccount(kv, body) {
  const password = String(body?.password || "");
  const cardHashArg = String(body?.cardHash || "").trim();
  const identifier = String(body?.identifier || "").trim();
  if (!password) return null;
  return cardHashArg
    ? verifyTablicsByCardHash(kv, cardHashArg, password)
    : verifyTablicsLogin(kv, identifier, password);
}

// POST /api/mcp/link-code — issues a short-lived one-time link code for connecting an account
async function handleMcpLinkCode(request, env) {
  const kv = env.Tablics, state = await oauthState(env);
  if (!(await rateLimit(kv, "link_code", clientIp(request), 20, 60))) return jsonRes({ ok: false, error: "too_many_requests" }, 429);
  let body;
  try { body = await request.json(); } catch { return jsonRes({ ok: false, error: "invalid_json" }, 400); }
  const student = await authenticateBodyAccount(kv, body);
  if (!student) return jsonRes({ ok: false, error: "invalid_credentials" }, 401);

  const sessionId = String(body?.sessionId || "").trim() || null;
  if (sessionId && !SESS_RE.test(sessionId)) return jsonRes({ ok: false, error: "invalid_session" }, 400);
  const code = String(randomInt(100000, 999999));
  const codeHash = await sha256Hex("link:" + code);
  const now = Math.floor(Date.now() / 1000);
  const stored = await state.createAndroidLinkCode(codeHash, student.cardHash, student.cardId, now + LINK_CODE_TTL, now, sessionId);
  if (!stored) return jsonRes({ ok: false, error: "invalid_session_or_owner" }, 400);
  return jsonRes({ ok: true, linkCode: code, expiresInSec: LINK_CODE_TTL, expiresAt: now + LINK_CODE_TTL });
}

// POST /api/mcp/tokens — lists active MCP tokens/connections for the authenticated student (NO raw tokens!)
async function handleMcpListTokens(request, kv) {
  if (!(await rateLimit(kv, "tok_list", clientIp(request), 30, 60))) return jsonRes({ ok: false, error: "too_many_requests" }, 429);
  let body;
  try { body = await request.json(); } catch { return jsonRes({ ok: false, error: "invalid_json" }, 400); }
  const student = await authenticateBodyAccount(kv, body);
  if (!student) return jsonRes({ ok: false, error: "invalid_credentials" }, 401);

  const now = Math.floor(Date.now() / 1000);
  const idxKey = "mcp:user_tokens:" + student.cardHash;
  const idx = (await kv.get(idxKey, "json")) || [];
  const active = [];
  const keep = [];

  for (const item of idx) {
    if (!item?.tokenId || item.expiresAt < now) continue;
    const rec = await kv.get("mcp:at:" + item.tokenId, "json");
    if (!rec || rec.exp < now) continue;
    keep.push(item);
    active.push({
      tokenId: item.tokenId.slice(0, 16),
      clientId: item.clientId,
      clientName: item.clientName || "ChatGPT",
      scopes: item.scopes || [],
      issuedAt: item.issuedAt,
      expiresAt: rec.exp,
    });
  }

  if (keep.length !== idx.length) {
    await kv.put(idxKey, JSON.stringify(keep), { expirationTtl: REFRESH_TTL });
  }
  return jsonRes({ ok: true, tokens: active, count: active.length });
}

// POST /api/mcp/tokens/revoke — revokes one token (by tokenId prefix) or all tokens for the authenticated student
async function handleMcpRevokeTokens(request, kv) {
  if (!(await rateLimit(kv, "tok_rev", clientIp(request), 30, 60))) return jsonRes({ ok: false, error: "too_many_requests" }, 429);
  let body;
  try { body = await request.json(); } catch { return jsonRes({ ok: false, error: "invalid_json" }, 400); }
  const student = await authenticateBodyAccount(kv, body);
  if (!student) return jsonRes({ ok: false, error: "invalid_credentials" }, 401);

  const revokeAll = Boolean(body?.revokeAll);
  const targetPrefix = String(body?.tokenId || "").trim();
  const idxKey = "mcp:user_tokens:" + student.cardHash;
  const idx = (await kv.get(idxKey, "json")) || [];
  const keep = [];
  let revokedCount = 0;

  for (const item of idx) {
    if (!item?.tokenId) continue;
    const shouldRevoke = revokeAll || (targetPrefix && item.tokenId.startsWith(targetPrefix));
    if (shouldRevoke) {
      const at = await kv.get("mcp:at:" + item.tokenId, "json");
      if (at && at.card_hash === student.cardHash) {
        await kv.delete("mcp:at:" + item.tokenId);
        if (at.rth) await kv.delete("mcp:rt:" + at.rth);
        revokedCount++;
      }
      if (item.refreshHash) {
        const rt = await kv.get("mcp:rt:" + item.refreshHash, "json");
        if (rt && rt.card_hash === student.cardHash) {
          await kv.delete("mcp:rt:" + item.refreshHash);
        }
      }
    } else {
      keep.push(item);
    }
  }

  await kv.put(idxKey, JSON.stringify(keep), { expirationTtl: REFRESH_TTL });
  return jsonRes({ ok: true, revokedCount, remainingCount: keep.length });
}

// ---------- OAuth 2.1 Dynamic Client Registration ----------
async function handleRegister(request, kv) {
  if (!(await rateLimit(kv, "reg", clientIp(request), 20, 60))) return jsonRes({ error: "too_many_requests" }, 429);
  let body;
  try { body = await request.json(); } catch { return jsonRes({ error: "invalid_client_metadata" }, 400); }
  const uris = Array.isArray(body?.redirect_uris) ? body.redirect_uris : [];
  if (!uris.length || !uris.every(isAllowedRedirectUri)) {
    return jsonRes({ error: "invalid_redirect_uri", error_description: "HTTPS or localhost redirect URIs required" }, 400);
  }
  const clientId = "tb_" + randomToken(18);
  const authMethod = body.token_endpoint_auth_method === "client_secret_post" || body.token_endpoint_auth_method === "client_secret_basic"
    ? body.token_endpoint_auth_method : "none";
  let secret, secretHash;
  if (authMethod !== "none") {
    secret = "tbsec_" + randomToken(24);
    secretHash = await sha256Hex(secret);
  }
  const now = Math.floor(Date.now() / 1000);
  const rec = {
    client_id: clientId,
    client_name: String(body.client_name || "ChatGPT").trim().slice(0, 120),
    redirect_uris: uris,
    grant_types: ["authorization_code", "refresh_token"],
    response_types: ["code"],
    token_endpoint_auth_method: authMethod,
    scope: parseScopes(body.scope).join(" "),
    created_at: now,
    ...(secretHash ? { client_secret_hash: secretHash } : {}),
  };
  await kv.put("mcp:client:" + clientId, JSON.stringify(rec), { expirationTtl: CLIENT_TTL });
  return jsonRes({
    client_id: clientId,
    ...(secret ? { client_secret: secret, client_secret_expires_at: 0 } : {}),
    client_id_issued_at: now,
    client_name: rec.client_name,
    redirect_uris: rec.redirect_uris,
    grant_types: rec.grant_types,
    response_types: rec.response_types,
    token_endpoint_auth_method: rec.token_endpoint_auth_method,
    scope: rec.scope,
  }, 201);
}

// ---------- OAuth Session + One-Time CSRF + Android App Link Flow ----------
async function handleAuthorizeGet(request, env, baseUrl) {
  const kv = env.Tablics, state = await oauthState(env);
  const q = new URL(request.url).searchParams;
  const clientId = q.get("client_id") || "", redirectUri = q.get("redirect_uri") || "";
  const responseType = q.get("response_type") || "", codeChallenge = q.get("code_challenge") || "";
  const method = q.get("code_challenge_method") || "", oauthStateValue = q.get("state") || "";
  const scopes = parseScopes(q.get("scope"));
  const client = await getClient(kv, clientId);
  if (!client) return htmlRes(errorHtml("Unknown or expired OAuth client."), 400);
  if (!client.redirect_uris.includes(redirectUri)) return htmlRes(errorHtml("Invalid redirect_uri."), 400);
  if (responseType !== "code") return redirErr(redirectUri, "unsupported_response_type", "Use response_type=code", oauthStateValue);
  if (!codeChallenge || method !== "S256") return redirErr(redirectUri, "invalid_request", "PKCE S256 required", oauthStateValue);
  const sessionId = "tbs_" + randomToken(24), csrfToken = "tbcsrf_" + randomToken(24);
  const now = Math.floor(Date.now() / 1000);
  const record = { client_id: clientId, client_name: client.client_name, redirect_uri: redirectUri,
    code_challenge: codeChallenge, code_challenge_method: "S256", state: oauthStateValue,
    scopes, created_at: now };
  if (!(await state.createSession(sessionId, csrfToken, now + SESSION_TTL, record))) {
    return jsonRes({ error: "server_error" }, 500);
  }
  return htmlRes(consentHtml({ clientName: client.client_name, sessionId, csrfToken,
    appLinkUrl: baseUrl + "/oauth/app-consent?session=" + encodeURIComponent(sessionId), scopes }));
}
async function handleAppConsentGet(request, env, baseUrl) {
  const sessionId = new URL(request.url).searchParams.get("session") || "";
  const sess = await readOAuthSession(env, sessionId);
  if (!sess || sess.status !== "pending") return htmlRes(errorHtml("OAuth-сессия истекла или уже использована. Вернитесь в ChatGPT и нажмите Connect заново."), 400);
  return htmlRes(consentHtml({ clientName: sess.client_name, sessionId: sess.session_id, csrfToken: sess.csrf_token,
    appLinkUrl: baseUrl + "/oauth/app-consent?session=" + encodeURIComponent(sess.session_id), scopes: sess.scopes,
    fallbackNote: "Приложение Tablics не открылось автоматически? Вы можете подтвердить вход прямо здесь." }));
}
async function handleGetSession(request, env) {
  const sessionId = new URL(request.url).searchParams.get("session") || "";
  const sess = await readOAuthSession(env, sessionId), now = Math.floor(Date.now() / 1000);
  if (!sess) return jsonRes({ ok: false, error: "session_not_found", status: "expired" }, 404);
  if (sess.expires_at < now) return jsonRes({ ok: false, error: "session_expired", status: "expired" }, 410);
  return jsonRes({ ok: true, sessionId: sess.session_id, clientName: sess.client_name,
    promptTitle: "Разрешить " + sess.client_name + " доступ к расписанию и домашним заданиям?",
    scopes: sess.scopes, scopeDescriptions: sess.scopes.map((x) => ({ scope: x, description: SCOPE_DESC[x] || x })),
    status: sess.status, expiresAt: sess.expires_at });
}
async function handleSessionStatus(request, env) {
  const sessionId = new URL(request.url).searchParams.get("session") || "";
  const sess = await readOAuthSession(env, sessionId);
  if (!sess || sess.expires_at < Math.floor(Date.now() / 1000)) return jsonRes({ status: "expired" }, 200);
  return jsonRes({ status: sess.status }, 200);
}
async function handleSessionComplete(request, env) {
  const sessionId = new URL(request.url).searchParams.get("session") || "";
  const state = await oauthState(env), sess = await readOAuthSession(env, sessionId);
  if (!sess || !sess.completion_url || !["approved", "denied"].includes(sess.status)) {
    return htmlRes(errorHtml("Сессия авторизации уже завершена или истекла."), 400);
  }
  const target = sess.completion_url;
  const removed = await state.deleteCompletedSession(sessionId, sess.status, Math.floor(Date.now() / 1000));
  if (!removed) return htmlRes(errorHtml("Сессия уже завершена."), 400);
  return Response.redirect(target, 302);
}
async function handleAppApprove(request, env) {
  const kv = env.Tablics, state = await oauthState(env);
  if (!(await rateLimit(kv, "app_approve", clientIp(request), 20, 60))) return jsonRes({ ok: false, error: "too_many_requests" }, 429);
  let body; try { body = await request.json(); } catch { return jsonRes({ ok: false, error: "invalid_json" }, 400); }
  const sessionId = String(body?.sessionId || "").trim(), decision = String(body?.decision || "").trim();
  if (!SESS_RE.test(sessionId)) return jsonRes({ ok: false, error: "invalid_session" }, 400);
  const sess = await readOAuthSession(env, sessionId), now = Math.floor(Date.now() / 1000);
  if (!sess || sess.expires_at < now || sess.status !== "pending") return jsonRes({ ok: false, error: "session_expired_or_used" }, 400);
  if (decision === "deny") {
    const redir = new URL(sess.redirect_uri); redir.searchParams.set("error", "access_denied");
    redir.searchParams.set("error_description", "Cancelled in Tablics app");
    if (sess.state) redir.searchParams.set("state", sess.state);
    const claimed = await state.claimSession(sessionId, sess.csrf_token, "denied", now, redir.toString());
    return claimed ? jsonRes({ ok: true, status: "denied", redirectUrl: redir.toString() }) : jsonRes({ ok: false, error: "session_expired_or_used" }, 400);
  }
  if (decision !== "approve") return jsonRes({ ok: false, error: "invalid_decision" }, 400);
  let student = null, androidLinkCodeHash = null;
  if (body?.linkCode) {
    const lc = String(body.linkCode).replace(/\D/g, "");
    if (lc.length === 6) {
      const lcHash = await sha256Hex("link:" + lc), link = await state.getAndroidLinkCode(lcHash);
      if (link && link.expires_at >= now && link.consumed_at === null && link.card_hash && link.card_id) {
        const owner = await kv.get("account:" + link.card_hash, "json");
        const ownerCardId = owner?.cardId || link.card_hash.slice(0, 8).toUpperCase();
        if (owner && String(ownerCardId) === String(link.card_id)) {
          student = { cardHash: link.card_hash, cardId: link.card_id };
          androidLinkCodeHash = lcHash;
        }
      }
    }
  } else student = await authenticateBodyAccount(kv, body);
  if (!student) return jsonRes({ ok: false, error: "invalid_credentials" }, 401);
  const code = "tbac_" + randomToken(32), codeHash = await sha256Hex(code);
  const redir = new URL(sess.redirect_uri); redir.searchParams.set("code", code); if (sess.state) redir.searchParams.set("state", sess.state);
  const codeRecord = { client_id: sess.client_id, redirect_uri: sess.redirect_uri, code_challenge: sess.code_challenge,
    code_challenge_method: "S256", scopes: sess.scopes, card_hash: student.cardHash, card_id: student.cardId,
    created_at: now, expires_at: now + CODE_TTL };
  const approved = await state.approveSessionAndCreateCode(sessionId, sess.csrf_token, now, codeHash, codeRecord, redir.toString(), androidLinkCodeHash);
  if (!approved) return jsonRes({ ok: false, error: "session_expired_or_used" }, 400);
  return jsonRes({ ok: true, status: "approved", redirectUrl: redir.toString() });
}
async function handleAuthorizePost(request, env, baseUrl) {
  const kv = env.Tablics, state = await oauthState(env);
  if (!(await rateLimit(kv, "auth", clientIp(request), 20, 60))) return htmlRes(errorHtml("Too many attempts. Wait 1 minute."), 429);
  const f = await request.formData(), action = String(f.get("action") || "approve");
  const sessionId = String(f.get("session") || "").trim(), csrfToken = String(f.get("csrf_token") || "").trim();
  const identifier = String(f.get("identifier") || "").trim(), password = String(f.get("password") || "");
  const sess = await readOAuthSession(env, sessionId), now = Math.floor(Date.now() / 1000);
  if (!sess || sess.expires_at < now || sess.status !== "pending") return htmlRes(errorHtml("OAuth-сессия истекла или уже использована."), 400);
  if (!csrfToken || !sess.csrf_token || !timingSafeEq(csrfToken, sess.csrf_token)) {
    return htmlRes(errorHtml("Недействительный или повторно использованный CSRF-токен. Начните подключение заново."), 403);
  }
  if (action === "deny") {
    const ok = await state.claimSession(sessionId, csrfToken, "denied", now, null);
    if (!ok) return htmlRes(errorHtml("OAuth-сессия уже использована."), 400);
    await state.deleteCompletedSession(sessionId, "denied", now);
    return redirErr(sess.redirect_uri, "access_denied", "Cancelled by user", sess.state);
  }
  const student = await verifyTablicsLogin(kv, identifier, password);
  if (!student) {
    const nextCsrf = "tbcsrf_" + randomToken(24);
    const rotated = await state.rotateSessionCsrf(sessionId, csrfToken, nextCsrf, now);
    if (!rotated) return htmlRes(errorHtml("OAuth-сессия уже использована."), 400);
    return htmlRes(consentHtml({ clientName: sess.client_name, sessionId, csrfToken: nextCsrf,
      appLinkUrl: baseUrl + "/oauth/app-consent?session=" + encodeURIComponent(sessionId), scopes: sess.scopes,
      identifier, error: "Неверный Card ID / Email или пароль Tablics." }), 401);
  }
  const code = "tbac_" + randomToken(32), codeHash = await sha256Hex(code);
  const redir = new URL(sess.redirect_uri); redir.searchParams.set("code", code); if (sess.state) redir.searchParams.set("state", sess.state);
  const record = { client_id: sess.client_id, redirect_uri: sess.redirect_uri, code_challenge: sess.code_challenge,
    code_challenge_method: "S256", scopes: sess.scopes, card_hash: student.cardHash, card_id: student.cardId,
    created_at: now, expires_at: now + CODE_TTL };
  const approved = await state.approveSessionAndCreateCode(sessionId, csrfToken, now, codeHash, record, redir.toString());
  if (!approved) return htmlRes(errorHtml("OAuth-сессия уже использована."), 400);
  return Response.redirect(redir.toString(), 302);
}
function isTrustedGeminiPersistentClient(env, clientId) {
  const configured = String(env?.GEMINI_PERSISTENT_CLIENT_IDS || "");
  return configured.split(",").map((id) => id.trim()).filter(Boolean).includes(String(clientId || ""));
}
async function handleToken(request, env) {
  const kv = env.Tablics, state = await oauthState(env);
  if (!(await rateLimit(kv, "tok", clientIp(request), 40, 60))) return jsonRes({ error: "too_many_requests" }, 429);
  const form = new URLSearchParams(await request.text());
  let clientId = form.get("client_id") || "", clientSecret = form.get("client_secret") || "";
  const authH = request.headers.get("Authorization") || "";
  if (authH.startsWith("Basic ")) {
    try { const dec = atob(authH.slice(6).trim()), i = dec.indexOf(":"); if (i !== -1) { clientId = decodeURIComponent(dec.slice(0, i)); clientSecret = decodeURIComponent(dec.slice(i + 1)); } }
    catch { return jsonRes({ error: "invalid_client" }, 401); }
  }
  const client = await getClient(kv, clientId);
  if (!client) return jsonRes({ error: "invalid_client" }, 401);
  if (client.token_endpoint_auth_method !== "none" && (!clientSecret || !client.client_secret_hash ||
      !timingSafeEq(await sha256Hex(clientSecret), client.client_secret_hash))) return jsonRes({ error: "invalid_client" }, 401);
  const grant = form.get("grant_type") || "", now = Math.floor(Date.now() / 1000);
  if (grant === "authorization_code") {
    const code = form.get("code") || "", redirectUri = form.get("redirect_uri") || "", verifier = form.get("code_verifier") || "";
    if (!code || !redirectUri || !verifier) return jsonRes({ error: "invalid_request" }, 400);
    if (!client.redirect_uris.includes(redirectUri)) return jsonRes({ error: "invalid_grant" }, 400);
    if (verifier.length < 43 || verifier.length > 128) return jsonRes({ error: "invalid_grant", error_description: "PKCE failed" }, 400);
    const codeHash = await sha256Hex(code), challenge = await sha256B64Url(verifier);
    const rec = await state.consumeAuthorizationCode(codeHash, clientId, redirectUri, challenge, now);
    if (!rec) return jsonRes({ error: "invalid_grant" }, 400);
    return issueTokens(kv, clientId, client.client_name, rec.card_hash, rec.card_id, rec.scopes);
  }
  if (grant === "refresh_token") {
    const rt = form.get("refresh_token") || ""; if (!rt) return jsonRes({ error: "invalid_request" }, 400);
    const rtHash = await sha256Hex(rt), rec = await kv.get("mcp:rt:" + rtHash, "json");
    if (!rec || rec.exp < now || rec.client_id !== clientId) return jsonRes({ error: "invalid_grant" }, 400);
    const isGeminiPersistent = isTrustedGeminiPersistentClient(env, clientId);
    if (isGeminiPersistent) {
      const owner = rec.card_hash ? await kv.get("account:" + rec.card_hash, "json") : null;
      const ownerCardId = owner?.cardId || (rec.card_hash ? rec.card_hash.slice(0, 8).toUpperCase() : "");
      if (!rec.card_hash || !rec.card_id || !owner || String(ownerCardId) !== String(rec.card_id)) {
        return jsonRes({ error: "invalid_grant" }, 400);
      }
      const at = "tbat_" + randomToken(32), atH = await sha256Hex(at), nextExp = Math.max(now + REFRESH_TTL, rec.exp + 1);
      if (rec.ath) await kv.delete("mcp:at:" + rec.ath);
      await kv.put("mcp:at:" + atH, JSON.stringify({ t: "a", client_id: clientId, card_hash: rec.card_hash, card_id: rec.card_id,
        scopes: rec.scopes, exp: now + ACCESS_TTL, rth: rtHash }), { expirationTtl: ACCESS_TTL });
      await kv.put("mcp:rt:" + rtHash, JSON.stringify({ ...rec, exp: nextExp, ath: atH }), { expirationTtl: Math.max(1, nextExp - now) });
      await updateUserTokenIndex(kv, rec.card_hash, atH, rtHash, clientId, client.client_name, rec.scopes, now, nextExp);
      return jsonRes({ access_token: at, token_type: "Bearer", expires_in: ACCESS_TTL, refresh_token: rt, scope: rec.scopes.join(" ") });
    }
    await kv.delete("mcp:rt:" + rtHash); if (rec.ath) await kv.delete("mcp:at:" + rec.ath);
    return issueTokens(kv, clientId, client.client_name, rec.card_hash, rec.card_id, rec.scopes);
  }
  return jsonRes({ error: "unsupported_grant_type" }, 400);
}
async function issueTokens(kv, clientId, clientName, cardHash, cardId, scopes) {
  const now = Math.floor(Date.now() / 1000), at = "tbat_" + randomToken(32), rt = "tbrt_" + randomToken(32);
  const atH = await sha256Hex(at), rtH = await sha256Hex(rt);
  await Promise.all([
    kv.put("mcp:at:" + atH, JSON.stringify({ t: "a", client_id: clientId, card_hash: cardHash, card_id: cardId, scopes, exp: now + ACCESS_TTL, rth: rtH }), { expirationTtl: ACCESS_TTL }),
    kv.put("mcp:rt:" + rtH, JSON.stringify({ t: "r", client_id: clientId, card_hash: cardHash, card_id: cardId, scopes, exp: now + REFRESH_TTL, ath: atH }), { expirationTtl: REFRESH_TTL }),
  ]);
  await updateUserTokenIndex(kv, cardHash, atH, rtH, clientId, clientName, scopes, now, now + REFRESH_TTL);
  return jsonRes({ access_token: at, token_type: "Bearer", expires_in: ACCESS_TTL, refresh_token: rt, scope: scopes.join(" ") });
}
async function handleRevoke(request, kv) {
  const f = new URLSearchParams(await request.text());
  const tok = f.get("token") || "";
  if (tok) {
    const h = await sha256Hex(tok);
    const a = await kv.get("mcp:at:" + h, "json");
    if (a) { await kv.delete("mcp:at:" + h); if (a.rth) await kv.delete("mcp:rt:" + a.rth); }
    const r = await kv.get("mcp:rt:" + h, "json");
    if (r) { await kv.delete("mcp:rt:" + h); if (r.ath) await kv.delete("mcp:at:" + r.ath); }
  }
  return jsonRes({ revoked: true }, 200);
}

async function authenticateBearer(request, kv) {
  const m = /^Bearer\s+(.+)$/i.exec((request.headers.get("Authorization") || "").trim());
  if (!m) return null;
  const h = await sha256Hex(m[1].trim());
  const rec = await kv.get("mcp:at:" + h, "json");
  if (!rec || rec.t !== "a") return null;
  if (rec.exp < Math.floor(Date.now() / 1000)) { await kv.delete("mcp:at:" + h); return null; }
  return { cardHash: rec.card_hash, cardId: rec.card_id, clientId: rec.client_id, scopes: rec.scopes || [] };
}

// ---------- MCP Streamable HTTP ----------
function withSec(scope) {
  const scheme = [{ type: "oauth2", scopes: [scope] }];
  return { securitySchemes: scheme, _meta: { securitySchemes: scheme } };
}

const TOOLS = [
  { name: "get_today_schedule", description: "Get the authenticated student's Tablics school schedule for today (Asia/Baku timezone). Read-only.", inputSchema: { type: "object", properties: {}, additionalProperties: false }, ...withSec("schedule:read") },
  { name: "get_tomorrow_schedule", description: "Get the authenticated student's Tablics school schedule for tomorrow (Asia/Baku timezone). Read-only.", inputSchema: { type: "object", properties: {}, additionalProperties: false }, ...withSec("schedule:read") },
  { name: "get_schedule", description: "Get the authenticated student's Tablics school schedule for a specific date (YYYY-MM-DD, Asia/Baku timezone). Read-only.", inputSchema: { type: "object", properties: { date: { type: "string", pattern: "^\\d{4}-\\d{2}-\\d{2}$", description: "Target date (YYYY-MM-DD, Asia/Baku)." } }, required: ["date"], additionalProperties: false }, ...withSec("schedule:read") },
  { name: "get_next_lesson", description: "Get the student's current and next upcoming lesson using real-time Asia/Baku clock (handles weekends, end of school day, cancelled lessons). Read-only.", inputSchema: { type: "object", properties: {}, additionalProperties: false }, ...withSec("schedule:read") },
  { name: "get_week_schedule", description: "Get the student's full 7-day weekly school schedule (Monday-Sunday, Asia/Baku timezone). Read-only.", inputSchema: { type: "object", properties: { week_start: { type: "string", pattern: "^\\d{4}-\\d{2}-\\d{2}$", description: "Optional date in target week (YYYY-MM-DD)." } }, additionalProperties: false }, ...withSec("schedule:read") },
  { name: "get_homework", description: "Get the student's homework assignments from Tablics, optionally filtered by date (YYYY-MM-DD). Read-only.", inputSchema: { type: "object", properties: { date: { type: "string", pattern: "^\\d{4}-\\d{2}-\\d{2}$", description: "Optional date (YYYY-MM-DD)." } }, additionalProperties: false }, ...withSec("homework:read") },
  { name: "get_school_events", description: "Get upcoming school events and control works for the authenticated student from Tablics. Read-only.", inputSchema: { type: "object", properties: { date: { type: "string", pattern: "^\\d{4}-\\d{2}-\\d{2}$", description: "Optional date (YYYY-MM-DD)." } }, additionalProperties: false }, ...withSec("events:read") },
];

async function handleMcpHttp(request, kv, auth, prmUrl) {
  if (request.method === "GET" || request.method === "DELETE") return new Response(null, { status: 204 });
  if (request.method !== "POST") return jsonRes({ error: "method_not_allowed" }, 405);
  let msg;
  try { msg = await request.json(); } catch { return jsonRes({ jsonrpc: "2.0", id: null, error: { code: -32700, message: "Parse error" } }, 400); }
  const { id = null, method, params = {} } = msg || {};
  if (method === "notifications/initialized" || method === "notifications/cancelled") return new Response(null, { status: 202 });
  if (method === "ping") return jsonRes({ jsonrpc: "2.0", id, result: {} });
  if (method === "initialize") return jsonRes({ jsonrpc: "2.0", id, result: { protocolVersion: typeof params.protocolVersion === "string" ? params.protocolVersion : "2025-03-26", capabilities: { tools: { listChanged: false } }, serverInfo: { name: APP_NAME, version: APP_VERSION } } });
  if (method === "tools/list") return jsonRes({ jsonrpc: "2.0", id, result: { tools: TOOLS } });
  if (method === "tools/call") return jsonRes({ jsonrpc: "2.0", id, result: await runTool(String(params.name || ""), params.arguments && typeof params.arguments === "object" ? params.arguments : {}, kv, auth, prmUrl) });
  return jsonRes({ jsonrpc: "2.0", id, error: { code: -32601, message: "Method not found: " + method } }, 200);
}

function toolOk(payload) { return { content: [{ type: "text", text: JSON.stringify(payload, null, 2) }], structuredContent: payload }; }
function toolErr(error, message, meta) { const p = { ok: false, error, message }; return { content: [{ type: "text", text: JSON.stringify(p, null, 2) }], structuredContent: p, isError: true, ...(meta ? { _meta: meta } : {}) }; }

async function runTool(name, args, kv, auth, prmUrl) {
  const need = name === "get_homework" ? "homework:read" : name === "get_school_events" ? "events:read" : "schedule:read";
  if (!auth.scopes.includes(need)) {
    return toolErr("insufficient_scope", "Missing OAuth scope: " + need, {
      "mcp/www_authenticate": ['Bearer resource_metadata="' + prmUrl + '", error="insufficient_scope", scope="' + need + '"'],
    });
  }
  const data = await loadStudentFromKv(kv, auth.cardHash, name === "get_school_events");
  if (!data) return toolErr("account_not_found", "Tablics account not found.");
  const now = new Date(), z = getZonedNow(now);
  if (name === "get_today_schedule") return toolOk({ ok: true, ...(auth.scopes.includes("profile:read") ? { student: data.displayName } : {}), ...scheduleForDate(data.lessons, z.dateStr, now), source: data.source });
  if (name === "get_tomorrow_schedule") return toolOk({ ok: true, ...(auth.scopes.includes("profile:read") ? { student: data.displayName } : {}), ...scheduleForDate(data.lessons, addDays(z.dateStr, 1), now), source: data.source });
  if (name === "get_schedule") { const d = String(args.date || ""); if (!isValidDate(d)) return toolErr("invalid_date", "Date must be YYYY-MM-DD"); return toolOk({ ok: true, ...scheduleForDate(data.lessons, d, now), source: data.source }); }
  if (name === "get_next_lesson") return toolOk({ ok: true, ...computeNextLesson(data.lessons, now), source: data.source });
  if (name === "get_week_schedule") { const ws = args.week_start ? String(args.week_start) : undefined; if (ws && !isValidDate(ws)) return toolErr("invalid_date", "week_start must be YYYY-MM-DD"); return toolOk({ ok: true, ...computeWeek(data.lessons, ws, now), source: data.source }); }
  if (name === "get_homework") { const d = args.date ? String(args.date) : undefined; if (d && !isValidDate(d)) return toolErr("invalid_date", "date must be YYYY-MM-DD"); return toolOk({ ok: true, ...computeHomework(data.lessons, d, now), source: data.source }); }
  if (name === "get_school_events") { const d = args.date ? String(args.date) : undefined; if (d && !isValidDate(d)) return toolErr("invalid_date", "date must be YYYY-MM-DD"); return toolOk({ ok: true, className: data.className, ...computeEvents(data.lessons, data.events, d, now) }); }
  return toolErr("unknown_tool", "Unknown tool: " + name);
}

// ---------- Tablics KV Auth & Reader ----------
async function verifyTablicsByCardHash(kv, cardHash, password) {
  if (!/^[A-Za-z0-9_-]{16,64}$/.test(cardHash) || !password) return null;
  const acct = await kv.get("account:" + cardHash, "json");
  if (!acct || !(await verifyPbkdf2(password, acct.passwordHash))) return null;
  return { cardHash, cardId: acct.cardId || cardHash.slice(0, 8).toUpperCase() };
}
async function verifyTablicsLogin(kv, identifier, password) {
  const id = String(identifier || "").trim(); if (!id || !password) return null;
  const isEmail = id.includes("@"), norm = isEmail ? id.toLowerCase() : id.toUpperCase().replace(/[^A-Z0-9]/g, "");
  if (!isEmail && norm.length < 4) return null;
  let cursor;
  do {
    const list = await kv.list({ prefix: "account:", limit: 100, cursor });
    for (const k of list.keys) {
      const cardHash = k.name.slice(8), acct = await kv.get(k.name, "json"); if (!acct) continue;
      const match = isEmail ? (acct.email && acct.emailVerified && String(acct.email).trim().toLowerCase() === norm) : ((acct.cardId && String(acct.cardId).toUpperCase().replace(/[^A-Z0-9]/g, "") === norm) || (acct.cardNumber && String(acct.cardNumber).toUpperCase().replace(/[^A-Z0-9]/g, "") === norm));
      if (match && (await verifyPbkdf2(password, acct.passwordHash))) return { cardHash, cardId: acct.cardId || cardHash.slice(0, 8).toUpperCase() };
    }
    cursor = list.list_complete ? undefined : list.cursor;
  } while (cursor);
  return null;
}
async function loadStudentFromKv(kv, cardHash, includeEvents) {
  const [acct, st] = await Promise.all([kv.get("account:" + cardHash, "json"), kv.get("state:card_" + cardHash.slice(0, 16), "json")]);
  if (!acct && !st) return null;
  let acctLessons = [], acctTs = 0;
  try { const p = JSON.parse(acct?.scheduleJson || "{}"); acctLessons = Array.isArray(p) ? p : (Array.isArray(p?.lessons) ? p.lessons : []); acctTs = Number(p?.timestamp || acct?.updatedAt || 0); } catch {}
  const stLessons = Array.isArray(st?.data?.lessons) ? st.data.lessons : [], stTs = Number(st?.updatedAtMs || st?.data?.timestamp || 0);
  let lessons = [], source = "none";
  if (stLessons.length && (stTs >= acctTs || !acctLessons.length)) { lessons = stLessons; source = "state"; } else if (acctLessons.length) { lessons = acctLessons; source = "account"; }
  let className = null, events = [];
  if (includeEvents) {
    const bind = (await kv.get("binding:" + cardHash.slice(0, 24), "json")) || (await kv.get("binding:" + cardHash, "json"));
    if (bind?.classId) { const [cls, ev] = await Promise.all([kv.get("class:" + bind.classId, "json"), kv.get("events:" + bind.classId, "json")]); className = cls?.classroom?.name || null; events = Array.isArray(ev) ? ev : []; }
  }
  return { displayName: [acct?.firstName, acct?.surname].filter(Boolean).join(" ").trim() || acct?.cardId || "Student", lessons, source, className, events };
}

// ---------- Asia/Baku Schedule Helpers ----------
function getZonedNow(d) {
  const fmt = new Intl.DateTimeFormat("en-GB", { timeZone: TIMEZONE, year: "numeric", month: "2-digit", day: "2-digit", hour: "2-digit", minute: "2-digit", weekday: "short", hour12: false });
  const m = {}; for (const p of fmt.formatToParts(d)) m[p.type] = p.value;
  let h = Number(m.hour || 0); if (h === 24) h = 0; const min = Number(m.minute || 0), dateStr = m.year + "-" + m.month + "-" + m.day;
  const dow = { mon: 1, tue: 2, wed: 3, thu: 4, fri: 5, sat: 6, sun: 7 }[(m.weekday || "Mon").slice(0, 3).toLowerCase()] || 1;
  return { dateStr, timeStr: String(h).padStart(2, "0") + ":" + String(min).padStart(2, "0"), minOfDay: h * 60 + min, dow, dayName: DAY_NAMES[dow], weekNo: isoWeek(dateStr) };
}
function isValidDate(s) { const m = DATE_RE.exec(s); if (!m) return false; const dt = new Date(Date.UTC(+m[1], +m[2] - 1, +m[3])); return dt.getUTCFullYear() === +m[1] && dt.getUTCMonth() === +m[2] - 1 && dt.getUTCDate() === +m[3]; }
function addDays(s, n) { const [y, m, d] = s.split("-").map(Number), dt = new Date(Date.UTC(y, m - 1, d)); dt.setUTCDate(dt.getUTCDate() + n); return dt.getUTCFullYear() + "-" + String(dt.getUTCMonth() + 1).padStart(2, "0") + "-" + String(dt.getUTCDate()).padStart(2, "0"); }
function dowFor(s) { const [y, m, d] = s.split("-").map(Number), u = new Date(Date.UTC(y, m - 1, d)).getUTCDay(); return u === 0 ? 7 : u; }
function isoWeek(s) { const [y, m, d] = s.split("-").map(Number), dt = new Date(Date.UTC(y, m - 1, d)); dt.setUTCDate(dt.getUTCDate() + 4 - (dt.getUTCDay() || 7)); const ys = new Date(Date.UTC(dt.getUTCFullYear(), 0, 1)); return Math.ceil(((dt - ys) / 86400000 + 1) / 7); }
function parseMin(t) { const m = TIME_RE.exec(String(t || "").trim()); return m ? (+m[1]) * 60 + (+m[2]) : null; }
function isCancelled(l) { return l.isCancelled === true || l.cancelled === true || CANCEL_RE.test(String(l.status || "")) || CANCEL_RE.test(String(l.type || "")) || CANCEL_RE.test(String(l.note || "")); }
function matchWeek(l, wn) { const wt = Number(l.weekType || 0); return wt === 0 || (wt === 1 && wn % 2 === 1) || (wt === 2 && wn % 2 === 0); }
function scheduleForDate(lessons, dateStr, nowDate) {
  const z = getZonedNow(nowDate), dow = dowFor(dateStr), wn = isoWeek(dateStr), isWknd = dow >= 6;
  const list = lessons.filter((l) => l.dayOfWeek === dow && matchWeek(l, wn)).map((l) => {
    const c = isCancelled(l), sm = parseMin(l.startTime), em = parseMin(l.endTime); let status = "scheduled";
    if (c) status = "cancelled"; else if (dateStr < z.dateStr || l.isCompleted) status = "completed"; else if (dateStr === z.dateStr && sm !== null && em !== null) { if (z.minOfDay >= em) status = "completed"; else if (z.minOfDay >= sm) status = "in_progress"; }
    return { subject: String(l.subject || "").trim(), teacher: l.teacher || null, classroom: l.classroom || null, dayOfWeek: l.dayOfWeek, dayName: DAY_NAMES[l.dayOfWeek] || "Unknown", startTime: l.startTime || "", endTime: l.endTime || "", type: l.type || "Урок", homework: l.homework || null, isHomeworkDone: Boolean(l.isHomeworkDone), isControlWork: Boolean(l.isControlWork), controlWorkTopic: l.controlWorkTopic || null, note: l.note || null, isCancelled: c, status };
  }).sort((a, b) => (parseMin(a.startTime) ?? 9999) - (parseMin(b.startTime) ?? 9999));
  const active = list.filter((x) => !x.isCancelled).length;
  return { date: dateStr, dayOfWeek: dow, dayName: DAY_NAMES[dow], timezone: TIMEZONE, isToday: dateStr === z.dateStr, isWeekend: isWknd, totalLessons: active, cancelledLessons: list.length - active, hasSchedule: list.length > 0, lessons: list };
}
function computeWeek(lessons, start, nowDate) { const base = start && isValidDate(start) ? start : getZonedNow(nowDate).dateStr, monday = addDays(base, -(dowFor(base) - 1)), days = []; let total = 0; for (let i = 0; i < 7; i++) { const d = scheduleForDate(lessons, addDays(monday, i), nowDate); total += d.totalLessons; days.push(d); } return { weekStart: monday, weekEnd: addDays(monday, 6), timezone: TIMEZONE, totalLessons: total, hasSchedule: total > 0, days }; }
function computeNextLesson(lessons, nowDate) {
  const z = getZonedNow(nowDate), today = scheduleForDate(lessons, z.dateStr, nowDate), current = today.lessons.find((l) => l.status === "in_progress" && !l.isCancelled) || null, next = today.lessons.find((l) => !l.isCancelled && (parseMin(l.startTime) ?? -1) > z.minOfDay);
  if (next) return { currentTime: z.timeStr, currentDate: z.dateStr, dayName: z.dayName, timezone: TIMEZONE, schoolDayEnded: false, isWeekend: today.isWeekend, currentLesson: current, nextLesson: next, nextLessonDate: z.dateStr, nextLessonDayName: z.dayName, isToday: true, startsInMinutes: parseMin(next.startTime) - z.minOfDay };
  for (let i = 1; i <= 14; i++) { const nd = addDays(z.dateStr, i), s = scheduleForDate(lessons, nd, nowDate), first = s.lessons.find((l) => !l.isCancelled); if (first) return { currentTime: z.timeStr, currentDate: z.dateStr, dayName: z.dayName, timezone: TIMEZONE, schoolDayEnded: !today.isWeekend && today.totalLessons > 0, isWeekend: today.isWeekend, currentLesson: current, nextLesson: first, nextLessonDate: nd, nextLessonDayName: s.dayName, isToday: false, startsInMinutes: null }; }
  return { currentTime: z.timeStr, currentDate: z.dateStr, dayName: z.dayName, timezone: TIMEZONE, schoolDayEnded: true, isWeekend: today.isWeekend, currentLesson: current, nextLesson: null, nextLessonDate: null, nextLessonDayName: null, isToday: false, startsInMinutes: null, message: "No upcoming lessons found." };
}
function computeHomework(lessons, dateStr, nowDate) {
  const z = getZonedNow(nowDate), dow = dateStr ? dowFor(dateStr) : null, wn = dateStr ? isoWeek(dateStr) : z.weekNo;
  const hw = lessons.filter((l) => l.homework && String(l.homework).trim() && (dow === null || (l.dayOfWeek === dow && matchWeek(l, wn)))).map((l) => ({ subject: l.subject, homework: String(l.homework).trim(), isDone: Boolean(l.isHomeworkDone), dayOfWeek: l.dayOfWeek, dayName: DAY_NAMES[l.dayOfWeek] || "Unknown", startTime: l.startTime, endTime: l.endTime, isControlWork: Boolean(l.isControlWork), controlWorkTopic: l.controlWorkTopic || null }));
  const pending = hw.filter((x) => !x.isDone).length; return { date: dateStr || null, timezone: TIMEZONE, totalItems: hw.length, pendingCount: pending, completedCount: hw.length - pending, hasHomework: hw.length > 0, homework: hw };
}
function computeEvents(lessons, classEvents, dateStr, nowDate) {
  const z = getZonedNow(nowDate), mon = addDays(dateStr || z.dateStr, -(dowFor(dateStr || z.dateStr) - 1)), events = [];
  for (let i = 0; i < 7; i++) { const ds = addDays(mon, i); if (dateStr && ds !== dateStr) continue; const dow = dowFor(ds), wn = isoWeek(ds); for (const l of lessons) if (l.isControlWork && l.dayOfWeek === dow && matchWeek(l, wn)) events.push({ id: "cw_" + ds + "_" + l.subject, title: l.controlWorkTopic ? l.subject + ": " + l.controlWorkTopic : "Control work: " + l.subject, type: "control_work", date: ds, subject: l.subject, description: l.note || (l.startTime + "-" + l.endTime), source: "schedule" }); }
  for (const ev of classEvents) { if (!ev?.evType || TECH_EVENTS.has(String(ev.evType).toUpperCase())) continue; const ds = ev.eventDate || ev.date || (ev.ts ? getZonedNow(new Date(ev.ts)).dateStr : null); if (!ds || (dateStr && ds !== dateStr)) continue; events.push({ id: ev.evId || "ev_" + ds, title: ev.title || ev.name || ev.evType, type: "class_event", date: ds, subject: null, description: ev.description || ev.text || null, source: "class_events" }); }
  events.sort((a, b) => a.date.localeCompare(b.date)); return { date: dateStr || null, timezone: TIMEZONE, totalEvents: events.length, hasEvents: events.length > 0, events };
}

// ---------- Crypto & Utils ----------
function randomToken(len) { const b = new Uint8Array(len); crypto.getRandomValues(b); return toB64Url(b); }
function randomInt(min, max) { const range = max - min + 1, maxValid = Math.floor(0x100000000 / range) * range, buf = new Uint32Array(1); let v; do { crypto.getRandomValues(buf); v = buf[0]; } while (v >= maxValid); return min + (v % range); }
function toB64Url(b) { let s = ""; for (let i = 0; i < b.length; i++) s += String.fromCharCode(b[i]); return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, ""); }
function toHex(b) { return Array.from(b, (x) => x.toString(16).padStart(2, "0")).join(""); }
function fromHex(h) { const c = String(h || "").trim().toLowerCase(); if (!/^[0-9a-f]+$/.test(c) || c.length % 2) return null; const u = new Uint8Array(c.length / 2); for (let i = 0; i < u.length; i++) u[i] = parseInt(c.slice(i * 2, i * 2 + 2), 16); return u; }
async function sha256Hex(s) { return toHex(new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(s)))); }
async function sha256B64Url(s) { return toB64Url(new Uint8Array(await crypto.subtle.digest("SHA-256", enc.encode(s)))); }
function timingSafeEq(a, b) { const x = enc.encode(a), y = enc.encode(b); if (x.length !== y.length) return false; let d = 0; for (let i = 0; i < x.length; i++) d |= x[i] ^ y[i]; return d === 0; }
async function verifyPkce(v, c) { return v && v.length >= 43 && v.length <= 128 && timingSafeEq(await sha256B64Url(v), c); }
async function verifyPbkdf2(pw, stored) {
  if (!pw || !stored) return false; const p = String(stored).split(":"); if (p.length !== 3 || !p[0].startsWith("PBKDF2_SHA256")) return false;
  const salt = fromHex(p[1]), exp = fromHex(p[2]); if (!salt || !exp) return false;
  const km = await crypto.subtle.importKey("raw", enc.encode(pw), "PBKDF2", false, ["deriveBits"]);
  for (const it of [100000, 120000, 65536, 10000, 20000]) { try { const bits = await crypto.subtle.deriveBits({ name: "PBKDF2", hash: "SHA-256", salt, iterations: it }, km, exp.length * 8); if (timingSafeEq(toHex(new Uint8Array(bits)), p[2].toLowerCase())) return true; } catch {} }
  return false;
}
function parseScopes(raw) { const s = String(raw || "").split(/\s+/).filter((x) => ALL_SCOPES.includes(x)); return s.length ? [...new Set(s)] : [...ALL_SCOPES]; }
function isAllowedRedirectUri(u) { try { const p = new URL(u); return !p.hash && (p.protocol === "https:" || (p.protocol === "http:" && (p.hostname === "localhost" || p.hostname === "127.0.0.1"))); } catch { return false; } }
async function getClient(kv, id) { return /^tb_[A-Za-z0-9_-]{8,80}$/.test(id) ? kv.get("mcp:client:" + id, "json") : null; }
async function oauthState(env) {
  if (!env?.OAUTH_ATOMIC_STATE) throw new Error("OAUTH_ATOMIC_STATE binding is required for OAuth session/code state");
  const id = env.OAUTH_ATOMIC_STATE.idFromName("tablics-oauth-global");
  return env.OAUTH_ATOMIC_STATE.get(id);
}
async function readOAuthSession(env, sessionId) {
  if (!SESS_RE.test(sessionId || "")) return null;
  const row = await (await oauthState(env)).getSession(sessionId);
  if (!row) return null;
  return { ...row.payload, session_id: row.sessionId, csrf_token: row.csrfToken,
    expires_at: row.expiresAt, status: row.status, completion_url: row.completionUrl };
}
async function updateUserTokenIndex(kv, cardHash, atH, rtH, clientId, clientName, scopes, now, expiresAt) {
  const idxKey = "mcp:user_tokens:" + cardHash, idx = (await kv.get(idxKey, "json")) || [];
  const nextIdx = idx.filter((x) => x?.expiresAt >= now).slice(-24);
  nextIdx.push({ tokenId: atH, refreshHash: rtH, clientId, clientName: clientName || "ChatGPT", scopes,
    issuedAt: now, expiresAt });
  await kv.put(idxKey, JSON.stringify(nextIdx), { expirationTtl: REFRESH_TTL });
}
function clientIp(req) { return req.headers.get("CF-Connecting-IP") || "unknown"; }
async function rateLimit(kv, bucket, id, limit, winSec) { const w = Math.floor(Date.now() / 1000 / winSec), k = "mcp:rl:" + bucket + ":" + id.replace(/[^A-Za-z0-9_.:-]/g, "_").slice(0, 64) + ":" + w, n = Number(await kv.get(k, "text")) || 0; if (n >= limit) return false; await kv.put(k, String(n + 1), { expirationTtl: Math.max(winSec + 5, 60) }); return true; }
function redirErr(uri, err, desc, state) { const u = new URL(uri); u.searchParams.set("error", err); u.searchParams.set("error_description", desc); if (state) u.searchParams.set("state", state); return Response.redirect(u.toString(), 302); }
function esc(s) { return String(s || "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;").replace(/'/g, "&#39;"); }
function jsonRes(data, status = 200, extra = {}) { return new Response(JSON.stringify(data), { status, headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store", "Access-Control-Allow-Origin": "*", "Access-Control-Allow-Headers": "Content-Type,Authorization,Accept,MCP-Protocol-Version,Mcp-Session-Id", "Access-Control-Allow-Methods": "GET,POST,DELETE,OPTIONS", "Access-Control-Expose-Headers": "WWW-Authenticate,Mcp-Session-Id", ...extra } }); }
function htmlRes(html, status = 200) { return new Response(html, { status, headers: { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-store", "X-Frame-Options": "DENY", "X-Content-Type-Options": "nosniff", "Referrer-Policy": "no-referrer" } }); }
function policyHtml(title, body) { return '<!DOCTYPE html><html lang="en"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/><title>' + esc(title) + ' — Tablics</title><style>body{font-family:system-ui,sans-serif;background:#0f172a;color:#e2e8f0;max-width:720px;margin:0 auto;padding:40px 24px;line-height:1.6}h1,h2{color:#f8fafc}</style></head><body>' + body + '</body></html>'; }
function errorHtml(msg) { return '<!DOCTYPE html><html lang="ru"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/><title>Tablics Auth Error</title><style>body{font-family:system-ui,sans-serif;background:#0f172a;color:#f8fafc;display:flex;align-items:center;justify-content:center;min-height:100vh;margin:0;padding:24px}.box{max-width:420px;background:#1e293b;border:1px solid #334155;border-radius:14px;padding:24px}h1{font-size:20px;margin:0 0 10px;color:#fca5a5}p{color:#cbd5e1;font-size:14px;margin:0}</style></head><body><div class="box"><h1>Ошибка авторизации</h1><p>' + esc(msg) + '</p></div></body></html>'; }
function consentHtml(p) {
  const items = p.scopes.map((s) => "<li><strong>" + esc(s) + "</strong> — " + esc(SCOPE_DESC[s] || s) + "</li>").join("");
  const pollScript = '<script>(function(){var sid=' + JSON.stringify(p.sessionId) + ';setInterval(function(){fetch("/oauth/session-status?session="+encodeURIComponent(sid)).then(function(r){return r.json()}).then(function(d){if(d.status==="approved"||d.status==="denied"){window.location.href="/oauth/session-complete?session="+encodeURIComponent(sid);}}).catch(function(){});},2000);})();</script>';
  return '<!DOCTYPE html><html lang="ru"><head><meta charset="utf-8"/><meta name="viewport" content="width=device-width,initial-scale=1"/><title>Tablics — Подключение к ChatGPT</title><style>:root{font-family:system-ui,-apple-system,sans-serif}body{margin:0;padding:24px;background:#0f172a;color:#f8fafc;display:flex;justify-content:center;align-items:center;min-height:100vh;box-sizing:border-box}.card{width:100%;max-width:440px;background:#1e293b;border:1px solid #334155;border-radius:16px;padding:28px;box-shadow:0 20px 50px rgba(0,0,0,.45)}.badge{display:inline-block;font-size:12px;font-weight:600;color:#38bdf8;background:rgba(56,189,248,.12);padding:4px 10px;border-radius:999px;margin-bottom:12px}h1{margin:0 0 8px;font-size:21px;line-height:1.3}p.sub{margin:0 0 14px;color:#94a3b8;font-size:14px}ul{margin:0 0 16px;padding-left:18px;color:#cbd5e1;font-size:13px}li{margin-bottom:5px}.appbtn{display:block;text-align:center;text-decoration:none;background:#22c55e;color:#052e16;font-weight:700;padding:13px;border-radius:10px;margin:14px 0 18px;font-size:15px}.divider{text-align:center;color:#64748b;font-size:12px;margin:10px 0 14px}label{display:block;font-size:13px;font-weight:600;margin:10px 0 6px}input{width:100%;box-sizing:border-box;padding:11px 12px;border-radius:10px;border:1px solid #475569;background:#0f172a;color:#f8fafc;font-size:15px}.err{padding:10px 12px;border-radius:10px;font-size:13px;margin-bottom:12px;background:rgba(239,68,68,.15);border:1px solid rgba(239,68,68,.4);color:#fca5a5}.info{padding:10px 12px;border-radius:10px;font-size:13px;margin-bottom:12px;background:rgba(56,189,248,.12);border:1px solid rgba(56,189,248,.35);color:#bae6fd}.actions{display:flex;gap:10px;margin-top:18px}button{flex:1;padding:12px;border-radius:10px;font-size:14px;font-weight:600;cursor:pointer;border:none}.primary{background:#38bdf8;color:#0f172a}.secondary{background:#334155;color:#e2e8f0}.note{margin-top:14px;font-size:12px;color:#94a3b8}</style></head><body><div class="card"><span class="badge">Tablics • OAuth 2.1</span><h1>Разрешить ' + esc(p.clientName) + ' доступ к расписанию и домашним заданиям?</h1><p class="sub">Запрашиваемые разрешения (только чтение):</p><ul>' + items + '</ul>' + (p.fallbackNote ? '<div class="info">' + esc(p.fallbackNote) + '</div>' : '') + (p.error ? '<div class="err">' + esc(p.error) + '</div>' : '') + '<a class="appbtn" href="' + esc(p.appLinkUrl) + '">Открыть в приложении Tablics</a><div class="divider">или войдите через браузер</div><form method="POST" action="/oauth/authorize"><input type="hidden" name="session" value="' + esc(p.sessionId) + '"/><input type="hidden" name="csrf_token" value="' + esc(p.csrfToken) + '"/><label for="identifier">Card ID, номер карты или подтверждённый Email</label><input id="identifier" name="identifier" type="text" required value="' + esc(p.identifier || "") + '" placeholder="AB12CD34 или email@example.com"/><label for="password">Пароль</label><input id="password" name="password" type="password" required placeholder="Пароль от Tablics"/><div class="actions"><button class="secondary" type="submit" name="action" value="deny" formnovalidate>Отмена</button><button class="primary" type="submit" name="action" value="approve">Разрешить доступ</button></div></form><p class="note">Только чтение. Access token не передаётся через deep link.</p></div>' + pollScript + '</body></html>';
}
