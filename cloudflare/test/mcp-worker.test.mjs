import { env } from "cloudflare:workers";
import { SELF } from "cloudflare:test";
import { describe, expect, it } from "vitest";

async function sha256Hex(value) {
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value)));
  return Array.from(digest, (byte) => byte.toString(16).padStart(2, "0")).join("");
}

async function seedAccessToken(scopes = ["schedule:read", "homework:read", "events:read"]) {
  const token = "synthetic-test-access-token-" + crypto.randomUUID();
  const tokenHash = await sha256Hex(token);
  await env.Tablics.put("mcp:at:" + tokenHash, JSON.stringify({
    t: "a",
    client_id: "local-mcp-test-client",
    card_hash: "synthetic-student-hash",
    card_id: "TEST0001",
    scopes,
    exp: Math.floor(Date.now() / 1000) + 3600,
    rth: null,
  }), { expirationTtl: 3600 });
  return token;
}

describe("Existing Tablics Worker — local MCP smoke tests", () => {
  it("handles MCP initialize with a test-only bearer token", async () => {
    const token = await seedAccessToken();
    const response = await SELF.fetch("https://tablics-oauth-test.local/mcp", {
      method: "POST",
      headers: { Authorization: "Bearer " + token, "Content-Type": "application/json" },
      body: JSON.stringify({
        jsonrpc: "2.0",
        id: 1,
        method: "initialize",
        params: { protocolVersion: "2025-03-26" },
      }),
    });
    expect(response.status).toBe(200);
    const body = await response.json();
    expect(body.result.serverInfo.name).toBe("Tablics");
    expect(body.result.capabilities.tools.listChanged).toBe(false);
  });

  it("returns the seven tools from MCP tools/list", async () => {
    const token = await seedAccessToken();
    const response = await SELF.fetch("https://tablics-oauth-test.local/mcp", {
      method: "POST",
      headers: { Authorization: "Bearer " + token, "Content-Type": "application/json" },
      body: JSON.stringify({ jsonrpc: "2.0", id: 2, method: "tools/list", params: {} }),
    });
    expect(response.status).toBe(200);
    const body = await response.json();
    expect(body.result.tools).toHaveLength(7);
    expect(body.result.tools.map((tool) => tool.name)).toContain("get_tomorrow_schedule");
  });
});
