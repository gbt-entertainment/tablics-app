import { env } from "cloudflare:workers";
import { describe, expect, it } from "vitest";

const now = () => Math.floor(Date.now() / 1000);
const randomId = (prefix) => prefix + crypto.randomUUID().replaceAll("-", "");

async function sha256Hex(value) {
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value)));
  return Array.from(digest, (byte) => byte.toString(16).padStart(2, "0")).join("");
}

async function pkceS256(verifier) {
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier)));
  let binary = "";
  for (const byte of digest) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function state() {
  const id = env.OAUTH_ATOMIC_STATE.idFromName(randomId("oauth-test-"));
  return env.OAUTH_ATOMIC_STATE.get(id);
}

function codeRecord(clientId, redirectUri, challenge, expiresAt) {
  return {
    client_id: clientId,
    redirect_uri: redirectUri,
    code_challenge: challenge,
    code_challenge_method: "S256",
    scopes: ["schedule:read"],
    card_hash: "synthetic-student-hash",
    card_id: "TEST0001",
    expires_at: expiresAt,
  };
}

async function approvedCode(stub, { clientId, redirectUri, verifier, ttl = 300 } = {}) {
  const sessionId = randomId("tbs_");
  const csrf = randomId("csrf_");
  const code = randomId("code_");
  const codeHash = await sha256Hex(code);
  const challenge = await pkceS256(verifier);
  const created = await stub.createSession(sessionId, csrf, now() + 600, { client_id: clientId });
  expect(created).toBe(true);
  const session = await stub.approveSessionAndCreateCode(
    sessionId,
    csrf,
    now(),
    codeHash,
    codeRecord(clientId, redirectUri, challenge, now() + ttl),
    redirectUri + "?code=" + encodeURIComponent(code),
  );
  expect(session).not.toBeNull();
  return { sessionId, csrf, code, codeHash, challenge, clientId, redirectUri, verifier };
}

describe("OAuthAtomicState — SQLite atomicity contract", () => {
  it("supports an isolated ChatGPT authorization-code flow", async () => {
    const stub = state();
    const flow = await approvedCode(stub, {
      clientId: "chatgpt-test-client",
      redirectUri: "https://chatgpt.example/callback",
      verifier: "chatgpt-verifier-012345678901234567890123456789012345",
    });
    const result = await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now(),
    );
    expect(result.client_id).toBe("chatgpt-test-client");
    expect(result.card_hash).toBe("synthetic-student-hash");
  });

  it("supports a separate Gemini authorization-code flow", async () => {
    const stub = state();
    const flow = await approvedCode(stub, {
      clientId: "gemini-test-client",
      redirectUri: "https://oauth-redirect.googleusercontent.test/callback",
      verifier: "gemini-verifier-012345678901234567890123456789012345",
    });
    const result = await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now(),
    );
    expect(result.client_id).toBe("gemini-test-client");
  });

  it("requires the S256 PKCE challenge and leaves a code available after a wrong verifier", async () => {
    const stub = state();
    const flow = await approvedCode(stub, {
      clientId: "pkce-test-client",
      redirectUri: "https://client.example/callback",
      verifier: "correct-verifier-012345678901234567890123456789012345",
    });
    const wrongChallenge = await pkceS256("wrong-verifier-012345678901234567890123456789012345");
    expect(await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, flow.redirectUri, wrongChallenge, now(),
    )).toBeNull();
    expect((await stub.getAuthorizationCodeState(flow.codeHash)).consumed_at).toBeNull();
    expect(await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now(),
    )).not.toBeNull();
  });

  it("rejects authorization-code replay", async () => {
    const stub = state();
    const flow = await approvedCode(stub, {
      clientId: "replay-test-client",
      redirectUri: "https://client.example/callback",
      verifier: "replay-verifier-012345678901234567890123456789012345",
    });
    const first = await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now(),
    );
    const second = await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now(),
    );
    expect(first).not.toBeNull();
    expect(second).toBeNull();
  });

  it("allows exactly one of two parallel exchanges", async () => {
    const stub = state();
    const flow = await approvedCode(stub, {
      clientId: "parallel-test-client",
      redirectUri: "https://client.example/callback",
      verifier: "parallel-verifier-012345678901234567890123456789012345",
    });
    const results = await Promise.all([
      stub.consumeAuthorizationCode(flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now()),
      stub.consumeAuthorizationCode(flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now()),
    ]);
    expect(results.filter(Boolean)).toHaveLength(1);
  });

  it("rejects expired authorization codes without consuming a live record", async () => {
    const stub = state();
    const flow = await approvedCode(stub, {
      clientId: "expired-test-client",
      redirectUri: "https://client.example/callback",
      verifier: "expired-verifier-012345678901234567890123456789012345",
      ttl: -10,
    });
    expect(await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now(),
    )).toBeNull();
    expect((await stub.getAuthorizationCodeState(flow.codeHash)).consumed_at).toBeNull();
  });

  it("does not consume a code for a different client_id or redirect_uri", async () => {
    const stub = state();
    const flow = await approvedCode(stub, {
      clientId: "bound-test-client",
      redirectUri: "https://client.example/callback",
      verifier: "binding-verifier-012345678901234567890123456789012345",
    });
    expect(await stub.consumeAuthorizationCode(
      flow.codeHash, "another-client", flow.redirectUri, flow.challenge, now(),
    )).toBeNull();
    expect(await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, "https://attacker.example/callback", flow.challenge, now(),
    )).toBeNull();
    expect((await stub.getAuthorizationCodeState(flow.codeHash)).consumed_at).toBeNull();
    expect(await stub.consumeAuthorizationCode(
      flow.codeHash, flow.clientId, flow.redirectUri, flow.challenge, now(),
    )).not.toBeNull();
  });

  it("prevents duplicate and parallel session confirmation", async () => {
    const stub = state();
    const sessionId = randomId("tbs_");
    const csrf = randomId("csrf_");
    expect(await stub.createSession(sessionId, csrf, now() + 600, { client_id: "session-test-client" })).toBe(true);
    const decisions = await Promise.all([
      stub.claimSession(sessionId, csrf, "approved", now(), "https://client.example/callback"),
      stub.claimSession(sessionId, csrf, "approved", now(), "https://client.example/callback"),
    ]);
    expect(decisions.filter(Boolean)).toHaveLength(1);
    expect(await stub.claimSession(sessionId, csrf, "approved", now())).toBe(false);
    expect((await stub.getSession(sessionId)).status).toBe("approved");
  });

  it("keeps ChatGPT and Gemini authorization state independent", async () => {
    const stub = state();
    const a = await approvedCode(stub, {
      clientId: "chatgpt-isolation-client",
      redirectUri: "https://chatgpt.example/callback",
      verifier: "chatgpt-isolation-verifier-012345678901234567890123",
    });
    const b = await approvedCode(stub, {
      clientId: "gemini-isolation-client",
      redirectUri: "https://gemini.example/callback",
      verifier: "gemini-isolation-verifier-012345678901234567890123",
    });
    expect(await stub.consumeAuthorizationCode(
      a.codeHash, b.clientId, a.redirectUri, a.challenge, now(),
    )).toBeNull();
    expect(await stub.consumeAuthorizationCode(
      b.codeHash, b.clientId, b.redirectUri, b.challenge, now(),
    )).not.toBeNull();
    expect(await stub.consumeAuthorizationCode(
      a.codeHash, a.clientId, a.redirectUri, a.challenge, now(),
    )).not.toBeNull();
  });

  it("models Gemini Persistent Linking: same refresh-token hash is retained and expiry is extended", async () => {
    const stub = state();
    const tokenHash = await sha256Hex("synthetic-gemini-refresh-token");
    const originalExpiry = now() + 3600;
    expect(await stub.storeRefreshToken(
      tokenHash, "gemini-persistent-client", "synthetic-gemini-student", originalExpiry,
      { scopes: ["schedule:read"] },
    )).toBe(true);

    expect(await stub.extendPersistentRefreshToken(
      tokenHash, "gemini-persistent-client", "synthetic-gemini-student", now(), now() + 86400,
    )).toBe(true);
    const refreshed = await stub.getRefreshTokenState(tokenHash);
    expect(refreshed.token_hash).toBe(tokenHash);
    expect(refreshed.expires_at).toBeGreaterThan(originalExpiry);
    expect(refreshed.client_id).toBe("gemini-persistent-client");
  });

  it("does not extend a refresh token for a different client or student", async () => {
    const stub = state();
    const tokenHash = await sha256Hex("synthetic-owned-refresh-token");
    expect(await stub.storeRefreshToken(
      tokenHash, "gemini-owner-client", "synthetic-owner-student", now() + 3600,
    )).toBe(true);
    expect(await stub.extendPersistentRefreshToken(
      tokenHash, "chatgpt-other-client", "synthetic-owner-student", now(), now() + 86400,
    )).toBe(false);
    expect(await stub.extendPersistentRefreshToken(
      tokenHash, "gemini-owner-client", "different-student", now(), now() + 86400,
    )).toBe(false);
    expect((await stub.getRefreshTokenState(tokenHash)).expires_at).toBeLessThan(now() + 86400);
  });

  it.todo("Existing ChatGPT refresh behavior remains backward-compatible when the DO-backed OAuth flow is integrated");
  it.todo("End-to-end /oauth/register → /oauth/authorize → /oauth/token uses OAUTH_ATOMIC_STATE");
});
