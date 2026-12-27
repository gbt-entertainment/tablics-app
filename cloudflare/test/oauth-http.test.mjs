import { env } from "cloudflare:workers";
import { OAuthAtomicState } from "../worker.js";
import { SELF } from "cloudflare:test";
import { describe, expect, it } from "vitest";

const BASE = "https://tablics-oauth-test.local";
const now = () => Math.floor(Date.now() / 1000);
const random = (p = "") => p + crypto.randomUUID().replaceAll("-", "");
const hex = (bytes) => Array.from(bytes, b => b.toString(16).padStart(2, "0")).join("");
async function sha256(value) {
  return hex(new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value))));
}
async function challenge(verifier) {
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier)));
  let raw = ""; for (const b of digest) raw += String.fromCharCode(b);
  return btoa(raw).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}
let requestIp = 1;
async function post(path, body, headers = {}) {
  const ip = "203.0.113." + (requestIp++);
  return SELF.fetch(BASE + path, { method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded", "CF-Connecting-IP": ip, ...headers },
    body: body instanceof URLSearchParams ? body.toString() : new URLSearchParams(body).toString() });
}
let registrationIp = 1;
async function register(clientName = "ChatGPT", redirect = "https://client.example/callback") {
  const ip = "192.0.2." + (registrationIp++);
  const response = await SELF.fetch(BASE + "/oauth/register", { method: "POST",
    headers: { "Content-Type": "application/json", "CF-Connecting-IP": ip },
    body: JSON.stringify({ client_name: clientName, redirect_uris: [redirect], token_endpoint_auth_method: "none",
      grant_types: ["authorization_code", "refresh_token"], response_types: ["code"] }) });
  expect(response.status).toBe(201);
  return response.json();
}
async function authorize(client, redirect, verifier = random("verifier-0123456789-")) {
  const params = new URLSearchParams({ response_type: "code", client_id: client.client_id, redirect_uri: redirect,
    code_challenge: await challenge(verifier), code_challenge_method: "S256", state: random("state-"), scope: "schedule:read homework:read events:read profile:read" });
  const response = await SELF.fetch(BASE + "/oauth/authorize?" + params.toString());
  expect(response.status).toBe(200);
  const html = await response.text();
  const sessionId = html.match(/name="session" value="([^"]+)"/)?.[1];
  const csrf = html.match(/name="csrf_token" value="([^"]+)"/)?.[1];
  expect(sessionId).toBeTruthy(); expect(csrf).toBeTruthy();
  return { sessionId, csrf, verifier, html };
}
let linkCodeIp = 1;
async function seedLinkAccount() {
  const cardHash = random("link-student-"), cardId = "L" + random().slice(0, 10).toUpperCase();
  const password = "Synthetic-Link-Password-123!";
  const salt = crypto.getRandomValues(new Uint8Array(16));
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(password), "PBKDF2", false, ["deriveBits"]);
  const bits = new Uint8Array(await crypto.subtle.deriveBits({ name: "PBKDF2", hash: "SHA-256", salt, iterations: 10000 }, key, 256));
  await env.Tablics.put("account:" + cardHash, JSON.stringify({ cardId, passwordHash: "PBKDF2_SHA256:" + hex(salt) + ":" + hex(bits) }));
  return { cardHash, cardId, password };
}
async function seedLinkCodeRecord({ sessionId = null, expiresAt = null } = {}) {
  const owner = await seedLinkAccount(), code = String(100000 + Math.floor(Math.random() * 899999));
  if (expiresAt !== null) {
    const stub = env.OAUTH_ATOMIC_STATE.get(env.OAUTH_ATOMIC_STATE.idFromName("tablics-oauth-global"));
    const created = await stub.createAndroidLinkCode(await sha256("link:" + code), owner.cardHash, owner.cardId, expiresAt, now(), sessionId);
    expect(created).toBe(true);
  } else {
    const ip = "198.51.100." + (linkCodeIp++);
    const response = await SELF.fetch(BASE + "/api/mcp/link-code", { method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": ip },
      body: JSON.stringify({ cardHash: owner.cardHash, password: owner.password, ...(sessionId ? { sessionId } : {}) }) });
    expect(response.status).toBe(200);
    const body = await response.json();
    expect(body.linkCode).toMatch(/^\d{6}$/);
    return { ...owner, code: body.linkCode };
  }
  return { ...owner, code };
}
async function seedLinkCode(options = {}) { return (await seedLinkCodeRecord(options)).code; }
let appApproveIp = 1;
async function appApprove(sessionId, linkCode, decision = "approve") {
  const ip = "192.0.2." + (appApproveIp++);
  return SELF.fetch(BASE + "/oauth/app-approve", { method: "POST", headers: { "Content-Type": "application/json", "CF-Connecting-IP": ip },
    body: JSON.stringify({ sessionId, linkCode, decision }) });
}
async function getCode(client, redirect, linkCode) {
  const flow = await authorize(client, redirect);
  const approval = await appApprove(flow.sessionId, linkCode);
  expect(approval.status).toBe(200);
  const approved = await approval.json();
  expect(approved.status).toBe("approved");
  const code = new URL(approved.redirectUrl).searchParams.get("code");
  expect(code).toBeTruthy();
  return { ...flow, code };
}
async function exchange(clientId, code, redirect, verifier, overrides = {}) {
  return post("/oauth/token", { grant_type: "authorization_code", client_id: overrides.client_id || clientId,
    code, redirect_uri: overrides.redirect_uri || redirect, code_verifier: overrides.code_verifier || verifier });
}
async function tokenFor(client, redirect) {
  const link = await seedLinkCodeRecord();
  const code = await getCode(client, redirect, link.code);
  const response = await exchange(client.client_id, code.code, redirect, code.verifier);
  expect(response.status).toBe(200);
  return { response, token: await response.json(), flow: { ...code, cardHash: link.cardHash, cardId: link.cardId } };
}
async function seedBrowserAccount() {
  const cardHash = "synthetic-browser-student-0001", password = "Synthetic-Password-123!";
  const salt = crypto.getRandomValues(new Uint8Array(16));
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(password), "PBKDF2", false, ["deriveBits"]);
  const bits = new Uint8Array(await crypto.subtle.deriveBits({ name: "PBKDF2", hash: "SHA-256", salt, iterations: 10000 }, key, 256));
  await env.Tablics.put("account:" + cardHash, JSON.stringify({ cardId: "BROWSER01", passwordHash: "PBKDF2_SHA256:" + hex(salt) + ":" + hex(bits) }));
  return { cardHash, password };
}

describe("OAuth HTTP handlers — SELF.fetch, isolated Worker + SQLite DO", () => {
  it("uses the Durable Object exported by the actual Worker and resolves it through the configured binding", async () => {
    expect(typeof OAuthAtomicState).toBe("function");
    const client = await register(), flow = await authorize(client, "https://client.example/callback");
    const stub = env.OAUTH_ATOMIC_STATE.get(env.OAUTH_ATOMIC_STATE.idFromName("tablics-oauth-global"));
    const session = await stub.getSession(flow.sessionId);
    expect(session).not.toBeNull();
    expect(session.payload.client_id).toBe(client.client_id);
  });


  it("registers a public OAuth client through HTTP", async () => {
    const c = await register();
    expect(c.client_id).toMatch(/^tb_/);
    expect(c.token_endpoint_auth_method).toBe("none");
  });

  it("renders browser consent and completes browser approval through HTTP", async () => {
    const client = await register("ChatGPT Browser");
    const account = await seedBrowserAccount();
    const flow = await authorize(client, "https://client.example/callback");
    expect((await (await SELF.fetch(BASE + "/oauth/app-consent?session=" + flow.sessionId)).text())).toContain("Tablics");
    const response = await SELF.fetch(BASE + "/oauth/authorize", { method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ session: flow.sessionId, csrf_token: flow.csrf, identifier: "BROWSER01",
        password: account.password, action: "approve" }).toString(), redirect: "manual" });
    expect(response.status).toBe(302);
    const code = new URL(response.headers.get("Location")).searchParams.get("code");
    expect(code).toBeTruthy();
    const token = await exchange(client.client_id, code, "https://client.example/callback", flow.verifier);
    expect(token.status).toBe(200);
  });

  it("completes Android app approval and exposes session status", async () => {
    const c = await register("Tablics Android");
    const flow = await authorize(c, "https://client.example/callback");
    const response = await appApprove(flow.sessionId, await seedLinkCode());
    expect(response.status).toBe(200);
    expect((await response.json()).status).toBe("approved");
    const status = await SELF.fetch(BASE + "/oauth/session-status?session=" + flow.sessionId);
    expect((await status.json()).status).toBe("approved");
  });

  it("exchanges a valid authorization code through POST /oauth/token", async () => {
    const c = await register();
    const flow = await getCode(c, "https://client.example/callback", await seedLinkCode());
    const response = await exchange(c.client_id, flow.code, "https://client.example/callback", flow.verifier);
    expect(response.status).toBe(200);
    expect((await response.json()).access_token).toMatch(/^tbat_/);
  });

  it("rejects wrong PKCE without consuming the code", async () => {
    const c = await register(), redirect = "https://client.example/callback";
    const flow = await getCode(c, redirect, await seedLinkCode());
    expect((await exchange(c.client_id, flow.code, redirect, random("wrong-verifier-"))).status).toBe(400);
    expect((await exchange(c.client_id, flow.code, redirect, flow.verifier)).status).toBe(200);
  });

  it("rejects a different client_id without consuming the code", async () => {
    const a = await register("Client A"), b = await register("Client B"), redirect = "https://client.example/callback";
    const flow = await getCode(a, redirect, await seedLinkCode());
    expect((await exchange(b.client_id, flow.code, redirect, flow.verifier)).status).toBe(400);
    expect((await exchange(a.client_id, flow.code, redirect, flow.verifier)).status).toBe(200);
  });

  it("rejects a different redirect_uri without consuming the code", async () => {
    const c = await register(), redirect = "https://client.example/callback";
    const flow = await getCode(c, redirect, await seedLinkCode());
    expect((await exchange(c.client_id, flow.code, "https://attacker.example/callback", flow.verifier)).status).toBe(400);
    expect((await exchange(c.client_id, flow.code, redirect, flow.verifier)).status).toBe(200);
  });

  it("rejects expired authorization codes at the HTTP token endpoint", async () => {
    const c = await register(), redirect = "https://client.example/callback", verifier = random("expired-verifier-");
    const code = "tbac_" + random("expired-"), hash = await sha256(code), nowSec = now();
    const stub = env.OAUTH_ATOMIC_STATE.get(env.OAUTH_ATOMIC_STATE.idFromName("tablics-oauth-global"));
    await stub.createAuthorizationCode(hash, { client_id: c.client_id, redirect_uri: redirect,
      code_challenge: await challenge(verifier), code_challenge_method: "S256", scopes: ["schedule:read"],
      card_hash: "synthetic-student-hash-0001", card_id: "TEST0001", created_at: nowSec - 400, expires_at: nowSec - 1 });
    expect((await exchange(c.client_id, code, redirect, verifier)).status).toBe(400);
  });

  it("rejects authorization-code replay", async () => {
    const c = await register(), redirect = "https://client.example/callback";
    const flow = await getCode(c, redirect, await seedLinkCode());
    expect((await exchange(c.client_id, flow.code, redirect, flow.verifier)).status).toBe(200);
    expect((await exchange(c.client_id, flow.code, redirect, flow.verifier)).status).toBe(400);
  });

  it("allows exactly one of two parallel HTTP token exchanges", async () => {
    const c = await register(), redirect = "https://client.example/callback";
    const flow = await getCode(c, redirect, await seedLinkCode());
    const results = await Promise.all([exchange(c.client_id, flow.code, redirect, flow.verifier),
      exchange(c.client_id, flow.code, redirect, flow.verifier)]);
    expect(results.filter(r => r.status === 200)).toHaveLength(1);
    expect(results.filter(r => r.status === 400)).toHaveLength(1);
  });

  it("rejects replay of an Android link code across separate OAuth sessions", async () => {
    const c = await register(), a = await authorize(c, "https://client.example/callback"), b = await authorize(c, "https://client.example/callback");
    const linkCode = await seedLinkCode();
    expect((await appApprove(a.sessionId, linkCode)).status).toBe(200);
    expect((await appApprove(b.sessionId, linkCode)).status).toBe(401);
  });

  it("rejects an expired Android link code through the app-approve HTTP route", async () => {
    const c = await register(), flow = await authorize(c, "https://client.example/callback");
    const link = await seedLinkCodeRecord({ expiresAt: now() - 1 });
    const response = await appApprove(flow.sessionId, link.code);
    expect(response.status).toBe(401);
  });

  it("rejects a link code when the account owner no longer matches", async () => {
    const c = await register(), flow = await authorize(c, "https://client.example/callback");
    const link = await seedLinkCodeRecord();
    const owner = await env.Tablics.get("account:" + link.cardHash, "json");
    await env.Tablics.put("account:" + link.cardHash, JSON.stringify({ ...owner, cardId: "OTHER-OWNER" }));
    const response = await appApprove(flow.sessionId, link.code);
    expect(response.status).toBe(401);
  });

  it("rejects an Android link code bound to a different OAuth session", async () => {
    const c = await register(), a = await authorize(c, "https://client.example/callback"), b = await authorize(c, "https://client.example/callback");
    const link = await seedLinkCodeRecord({ sessionId: a.sessionId });
    expect((await appApprove(b.sessionId, link.code)).status).toBe(400);
    expect((await appApprove(a.sessionId, link.code)).status).toBe(200);
  });

  it("allows exactly one of two parallel Android approvals", async () => {
    const c = await register(), flow = await authorize(c, "https://client.example/callback");
    const code = await seedLinkCode();
    const results = await Promise.all([appApprove(flow.sessionId, code), appApprove(flow.sessionId, code)]);
    const bodies = await Promise.all(results.map(r => r.json()));
    expect(bodies.filter(x => x.status === "approved")).toHaveLength(1);
    expect(results.filter(r => r.status >= 400)).toHaveLength(1);
  });

  it("allows only one of two parallel OAuth sessions to consume the same Android link code", async () => {
    const c = await register(), a = await authorize(c, "https://client.example/callback"), b = await authorize(c, "https://client.example/callback");
    const linkCode = await seedLinkCode();
    const results = await Promise.all([appApprove(a.sessionId, linkCode), appApprove(b.sessionId, linkCode)]);
    expect(results.filter(r => r.status === 200)).toHaveLength(1);
    expect(results.filter(r => r.status >= 400)).toHaveLength(1);
  });

  it("preserves ChatGPT refresh-token rotation", async () => {
    const c = await register("ChatGPT"), { token } = await tokenFor(c, "https://client.example/callback");
    const response = await post("/oauth/token", { grant_type: "refresh_token", client_id: c.client_id, refresh_token: token.refresh_token });
    expect(response.status).toBe(200);
    const next = await response.json();
    expect(next.refresh_token).not.toBe(token.refresh_token);
  });

  it.each(["Google", "Gemini"])("does not grant Persistent Linking to a dynamically registered client named %s", async (name) => {
    const c = await register(name), { token } = await tokenFor(c, "https://client.example/callback");
    const response = await post("/oauth/token", { grant_type: "refresh_token", client_id: c.client_id, refresh_token: token.refresh_token });
    expect(response.status).toBe(200);
    expect((await response.json()).refresh_token).not.toBe(token.refresh_token);
  });

  it("allows Persistent Linking only for a server-allowlisted Google/Gemini client ID", async () => {
    const clientId = "tb_gemini_trusted_test_0000000000000000";
    const c = { client_id: clientId, client_name: "Google", redirect_uris: ["https://client.example/callback"],
      grant_types: ["authorization_code", "refresh_token"], response_types: ["code"], token_endpoint_auth_method: "none" };
    await env.Tablics.put("mcp:client:" + clientId, JSON.stringify(c), { expirationTtl: 86400 });
    const { token } = await tokenFor(c, "https://client.example/callback");
    const beforeHash = await sha256(token.refresh_token), before = await env.Tablics.get("mcp:rt:" + beforeHash, "json");
    const response = await post("/oauth/token", { grant_type: "refresh_token", client_id: clientId, refresh_token: token.refresh_token });
    expect(response.status).toBe(200);
    const next = await response.json();
    expect(next.refresh_token).toBe(token.refresh_token);
    const after = await env.Tablics.get("mcp:rt:" + beforeHash, "json");
    expect(after.exp).toBeGreaterThan(before.exp);
  });

  it("rejects a trusted Gemini refresh token when its stored owner no longer matches", async () => {
    const clientId = "tb_gemini_trusted_test_0000000000000000";
    const c = { client_id: clientId, client_name: "Gemini", redirect_uris: ["https://client.example/callback"],
      grant_types: ["authorization_code", "refresh_token"], response_types: ["code"], token_endpoint_auth_method: "none" };
    await env.Tablics.put("mcp:client:" + clientId, JSON.stringify(c), { expirationTtl: 86400 });
    const { token, flow } = await tokenFor(c, "https://client.example/callback");
    const account = await env.Tablics.get("account:" + flow.cardHash, "json");
    await env.Tablics.put("account:" + flow.cardHash, JSON.stringify({ ...account, cardId: "DIFFERENT-OWNER" }));
    const response = await post("/oauth/token", { grant_type: "refresh_token", client_id: clientId, refresh_token: token.refresh_token });
    expect(response.status).toBe(400);
  });

  it("revokes an issued access token through HTTP", async () => {
    const c = await register(), { token } = await tokenFor(c, "https://client.example/callback");
    const response = await post("/oauth/revoke", { token: token.access_token });
    expect(response.status).toBe(200);
    const hash = await sha256(token.access_token);
    expect(await env.Tablics.get("mcp:at:" + hash)).toBeNull();
  });

  it("accepts MCP initialize using an OAuth-issued access token", async () => {
    const c = await register(), { token } = await tokenFor(c, "https://client.example/callback");
    const response = await SELF.fetch(BASE + "/mcp", { method: "POST", headers: { Authorization: "Bearer " + token.access_token,
      "Content-Type": "application/json" }, body: JSON.stringify({ jsonrpc: "2.0", id: 1, method: "initialize",
      params: { protocolVersion: "2025-03-26" } }) });
    expect(response.status).toBe(200);
    expect((await response.json()).result.serverInfo.name).toBe("Tablics");
  });

  it("returns MCP tools/list using an OAuth-issued access token", async () => {
    const c = await register(), { token } = await tokenFor(c, "https://client.example/callback");
    const response = await SELF.fetch(BASE + "/mcp", { method: "POST", headers: { Authorization: "Bearer " + token.access_token,
      "Content-Type": "application/json" }, body: JSON.stringify({ jsonrpc: "2.0", id: 2, method: "tools/list", params: {} }) });
    expect(response.status).toBe(200);
    const tools = (await response.json()).result.tools;
    expect(tools).toHaveLength(7);
    expect(tools.map(t => t.name)).toContain("get_tomorrow_schedule");
  });

  it("returns the Android session payload and deletes a completed session after callback", async () => {
    const c = await register(), flow = await authorize(c, "https://client.example/callback");
    const detail = await SELF.fetch(BASE + "/oauth/session?session=" + flow.sessionId);
    expect(detail.status).toBe(200);
    expect((await detail.json()).status).toBe("pending");
    await appApprove(flow.sessionId, await seedLinkCode());
    const complete = await SELF.fetch(BASE + "/oauth/session-complete?session=" + flow.sessionId, { redirect: "manual" });
    expect(complete.status).toBe(302);
    expect((await (await SELF.fetch(BASE + "/oauth/session-status?session=" + flow.sessionId)).json()).status).toBe("expired");
  });

  it("keeps authorization state isolated between independently registered clients", async () => {
    const a = await register("ChatGPT"), b = await register("Google"), redirect = "https://client.example/callback";
    const flow = await getCode(a, redirect, await seedLinkCode());
    expect((await exchange(b.client_id, flow.code, redirect, flow.verifier)).status).toBe(400);
    expect((await exchange(a.client_id, flow.code, redirect, flow.verifier)).status).toBe(200);
  });

  it("rejects invalid CSRF and atomically rotates CSRF after failed browser credentials", async () => {
    const c = await register(), account = await seedBrowserAccount();
    const flow = await authorize(c, "https://client.example/callback");
    const invalid = await SELF.fetch(BASE + "/oauth/authorize", { method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ session: flow.sessionId, csrf_token: "bad-csrf", identifier: "BROWSER01",
        password: account.password, action: "approve" }).toString() });
    expect(invalid.status).toBe(403);
    const failed = await SELF.fetch(BASE + "/oauth/authorize", { method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ session: flow.sessionId, csrf_token: flow.csrf, identifier: "BROWSER01",
        password: "incorrect", action: "approve" }).toString() });
    expect(failed.status).toBe(401);
    const retryHtml = await failed.text();
    const rotated = retryHtml.match(/name="csrf_token" value="([^"]+)"/)?.[1];
    expect(rotated).toBeTruthy();
    expect(rotated).not.toBe(flow.csrf);
    const retry = await SELF.fetch(BASE + "/oauth/authorize", { method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ session: flow.sessionId, csrf_token: rotated, identifier: "BROWSER01",
        password: account.password, action: "approve" }).toString(), redirect: "manual" });
    expect(retry.status).toBe(302);
  });
});
