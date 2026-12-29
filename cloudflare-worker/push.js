const PUSH_TOPIC = "tablics_all";
const PUSH_RATE_LIMIT = 8;
const PUSH_RATE_WINDOW_SEC = 900;
const PUSH_HISTORY_LIMIT = 50;

export async function handlePushAdminCheck(request, env) {
  const auth = await authenticatePushAdmin(request, env);
  if (!auth.ok) return json({ ok: false, error: auth.error }, auth.status);
  return json({ ok: true, isAdmin: true }, 200);
}

export async function handlePushBroadcast(request, env) {
  const auth = await authenticatePushAdmin(request, env);
  if (!auth.ok) return json({ ok: false, error: auth.error }, auth.status);

  const body = auth.body;

  const title = String(body.title || "").trim();
  const messageBody = String(body.body || "").trim();
  const targetUrl = String(body.url || "").trim();

  if (!title || title.length > 80) {
    return json({ ok: false, error: "Title is required and must be at most 80 characters" }, 400);
  }
  if (!messageBody || messageBody.length > 500) {
    return json({ ok: false, error: "Message is required and must be at most 500 characters" }, 400);
  }
  if (targetUrl) {
    try {
      const parsed = new URL(targetUrl);
      if (parsed.protocol !== "https:" || parsed.username || parsed.password) throw new Error("Invalid URL");
    } catch {
      return json({ ok: false, error: "URL must be a valid HTTPS link" }, 400);
    }
  }

  if (!env.FCM_SERVICE_ACCOUNT_JSON) {
    return json({ ok: false, error: "FCM service account is not configured" }, 503);
  }

  try {
    const serviceAccount = JSON.parse(env.FCM_SERVICE_ACCOUNT_JSON);
    const accessToken = await getFcmAccessToken(serviceAccount);
    const endpoint = `https://fcm.googleapis.com/v1/projects/${encodeURIComponent(serviceAccount.project_id)}/messages:send`;
    const fcmResponse = await fetch(endpoint, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        message: {
          topic: PUSH_TOPIC,
          // Data-only high-priority messages are rendered by TablicsMessagingService,
          // including while the app is in the background, so the optional URL is retained.
          data: { title, body: messageBody, url: targetUrl },
          android: { priority: "HIGH" },
        },
      }),
    });

    if (!fcmResponse.ok) {
      return json({ ok: false, error: "FCM delivery failed", upstreamStatus: fcmResponse.status }, 502);
    }

    const result = await fcmResponse.json();
    const id = `${Date.now()}_${randomHex(6)}`;
    const item = {
      id,
      title,
      body: messageBody,
      url: targetUrl,
      topic: PUSH_TOPIC,
      sentAtMs: Date.now(),
      fcmMessageName: String(result.name || ""),
      sentByCardHash: auth.cardHash,
    };
    let historySaved = true;
    try {
      await env.Tablics.put(`push:broadcast:${id}`, JSON.stringify(item), { expirationTtl: 60 * 60 * 24 * 180 });
      const index = (await env.Tablics.get("push:broadcast:index", "json")) || [];
      index.unshift({ id, title, sentAtMs: item.sentAtMs });
      await env.Tablics.put("push:broadcast:index", JSON.stringify(index.slice(0, PUSH_HISTORY_LIMIT)), {
        expirationTtl: 60 * 60 * 24 * 180,
      });
    } catch {
      // FCM already accepted the message; do not report failure and cause a duplicate retry.
      historySaved = false;
    }

    return json({ ok: true, id, sentAtMs: item.sentAtMs, topic: PUSH_TOPIC, historySaved }, 200);
  } catch {
    return json({ ok: false, error: "FCM service configuration or request failed" }, 502);
  }
}

async function authenticatePushAdmin(request, env) {
  const kv = env.Tablics;
  if (!kv) return { ok: false, status: 503, error: "KV storage is not configured" };
  if (!env.TABLICS_ADMIN_CARD_HASH) {
    return { ok: false, status: 503, error: "Administrator identity is not configured" };
  }

  const ip = String(request.headers.get("CF-Connecting-IP") || "unknown").replace(/[^A-Za-z0-9_.:-]/g, "").slice(0, 64);
  const rateKey = `push:admin-rate:${ip}`;
  const rate = (await kv.get(rateKey, "json")) || { count: 0 };
  if (Number(rate.count || 0) >= PUSH_RATE_LIMIT) {
    return { ok: false, status: 429, error: "Too many authentication attempts. Try again later." };
  }

  const body = await readJson(request);
  if (!body || typeof body !== "object") return { ok: false, status: 400, error: "Invalid JSON" };

  const cardId = normalizeCardId(body.cardId);
  const password = String(body.password || "");
  if (cardId.length !== 8 || !password) {
    await recordPushAuthFailure(rateKey, rate, kv);
    return { ok: false, status: 401, error: "Invalid administrator credentials" };
  }

  const cardHash = (await sha256Hex(`tablics:${cardId}`)).slice(0, 32);
  const account = await kv.get(`account:${cardHash}`, "json");
  if (!account || normalizeCardId(account.cardId) !== cardId || !(await verifyAndroidPassword(password, account.passwordHash))) {
    await recordPushAuthFailure(rateKey, rate, kv);
    return { ok: false, status: 401, error: "Invalid administrator credentials" };
  }

  if (!constantTimeEqual(cardHash, String(env.TABLICS_ADMIN_CARD_HASH).trim().toLowerCase())) {
    await recordPushAuthFailure(rateKey, rate, kv);
    return { ok: false, status: 403, error: "Administrator access required" };
  }

  await kv.delete(rateKey);
  return { ok: true, cardHash, body };
}

async function recordPushAuthFailure(key, previous, kv) {
  await kv.put(key, JSON.stringify({
    count: Number(previous.count || 0) + 1,
    updatedAtMs: Date.now(),
  }), { expirationTtl: PUSH_RATE_WINDOW_SEC });
}

async function verifyAndroidPassword(password, storedHash) {
  if (!password || typeof storedHash !== "string") return false;
  const parts = storedHash.split(":");
  if (parts.length !== 3) return false;
  const hash = parts[0] === "PBKDF2_SHA256" ? "SHA-256"
    : parts[0] === "PBKDF2_SHA1" ? "SHA-1" : "";
  if (!hash) return false;
  const salt = hexToBytes(parts[1]);
  const expected = hexToBytes(parts[2]);
  if (!salt || !expected || !salt.length || !expected.length) return false;
  try {
    const key = await crypto.subtle.importKey(
      "raw", new TextEncoder().encode(password), { name: "PBKDF2" }, false, ["deriveBits"]
    );
    const bits = await crypto.subtle.deriveBits(
      { name: "PBKDF2", salt, iterations: 65_536, hash }, key, expected.length * 8
    );
    return constantTimeBytesEqual(new Uint8Array(bits), expected);
  } catch {
    return false;
  }
}

async function getFcmAccessToken(serviceAccount) {
  if (!serviceAccount || !serviceAccount.project_id || !serviceAccount.client_email || !serviceAccount.private_key) {
    throw new Error("Incomplete FCM service account");
  }
  const now = Math.floor(Date.now() / 1000);
  const header = base64UrlJson({ alg: "RS256", typ: "JWT" });
  const claims = base64UrlJson({
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  });
  const unsigned = `${header}.${claims}`;
  const pem = String(serviceAccount.private_key).replace(/\\n/g, "\n");
  const keyBytes = base64ToBytes(pem.replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, ""));
  const privateKey = await crypto.subtle.importKey(
    "pkcs8",
    keyBytes,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const signature = new Uint8Array(await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5", privateKey, new TextEncoder().encode(unsigned)
  ));
  const assertion = `${unsigned}.${bytesToBase64Url(signature)}`;
  const tokenResponse = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });
  if (!tokenResponse.ok) throw new Error("Google OAuth token exchange failed");
  const tokenData = await tokenResponse.json();
  if (!tokenData.access_token) throw new Error("Google OAuth response did not include access token");
  return tokenData.access_token;
}

async function readJson(request) {
  const declaredLength = Number(request.headers.get("Content-Length") || 0);
  if (declaredLength > 16_384) return null;
  try {
    const raw = await request.text();
    if (!raw || raw.length > 16_384) return null;
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

async function sha256Hex(value) {
  const digest = new Uint8Array(await crypto.subtle.digest(
    "SHA-256",
    new TextEncoder().encode(value)
  ));
  return Array.from(digest, (byte) => byte.toString(16).padStart(2, "0")).join("");
}

function normalizeCardId(raw) {
  return String(raw || "").trim().toUpperCase().replace(/[^A-Z0-9]/g, "");
}

function hexToBytes(hex) {
  if (!hex || hex.length % 2 || !/^[0-9a-f]+$/i.test(hex)) return null;
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) out[i] = parseInt(hex.slice(i * 2, i * 2 + 2), 16);
  return out;
}

function base64ToBytes(value) {
  const binary = atob(value);
  return Uint8Array.from(binary, (char) => char.charCodeAt(0));
}

function bytesToBase64Url(bytes) {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function base64UrlJson(value) {
  return bytesToBase64Url(new TextEncoder().encode(JSON.stringify(value)));
}

function constantTimeEqual(a, b) {
  if (a.length !== b.length || !a.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

function constantTimeBytesEqual(a, b) {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a[i] ^ b[i];
  return diff === 0;
}

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" },
  });
}

function randomHex(length) {
  const bytes = new Uint8Array(length);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join("");
}
