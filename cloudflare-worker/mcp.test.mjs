import test from "node:test";
import assert from "node:assert/strict";
import worker from "./worker.js";

function createMockKv() {
  const store = new Map();
  return {
    async get(key, type = "text") {
      const val = store.has(key) ? store.get(key) : null;
      if (val === null) return null;
      if (type === "json") return JSON.parse(val);
      return val;
    },
    async put(key, value) {
      store.set(key, typeof value === "string" ? value : JSON.stringify(value));
    },
    async delete(key) {
      store.delete(key);
    },
    _store: store,
  };
}

async function sha256Hex(str) {
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str)));
  return Array.from(digest, (b) => b.toString(16).padStart(2, "0")).join("");
}

async function sha256B64Url(str) {
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(str)));
  let bin = "";
  for (const b of digest) bin += String.fromCharCode(b);
  return btoa(bin).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

async function hashAndroidPassword(password) {
  const salt = new Uint8Array(16);
  crypto.getRandomValues(salt);
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(password), { name: "PBKDF2" }, false, ["deriveBits"]);
  const bits = await crypto.subtle.deriveBits({ name: "PBKDF2", salt, iterations: 65_536, hash: "SHA-256" }, key, 256);
  const hex = (arr) => Array.from(arr, (b) => b.toString(16).padStart(2, "0")).join("");
  return `PBKDF2_SHA256:${hex(salt)}:${hex(new Uint8Array(bits))}`;
}

async function seedStudent(kv, { cardId, password, firstName, lessons, schoolEvents = [], classId = "", useAndroidSyncKey = false }) {
  const cleanId = cardId.trim().toUpperCase();
  const cardHash = (await sha256Hex(`tablics:${cleanId}`)).slice(0, 32);
  const passwordHash = await hashAndroidPassword(password);
  await kv.put(`account:${cardHash}`, JSON.stringify({
    cardId: cleanId,
    firstName,
    surname: "Test",
    roleName: "STUDENT",
    grade: 9,
    countryCode: "AZ",
    schoolShiftName: "FIRST",
    languageCode: "ru",
    passwordHash,
  }));
  const stateKeyHash = useAndroidSyncKey ? cardHash.slice(0, 16) : cardHash;
  await kv.put(`state:card_${stateKeyHash}`, JSON.stringify({
    key: `card_${stateKeyHash}`,
    updatedAtMs: Date.now(),
    data: {
      app: "Tablics",
      lessons,
      schoolEvents,
      countryCode: "AZ",
      schoolShift: "FIRST",
      languageCode: "ru",
    },
  }));
  if (classId) {
    await kv.put(`binding:${cardHash}`, JSON.stringify({ classId }));
  }
  return cardHash;
}

const ORIGIN = "https://tablics.shamxalrasul.workers.dev";

async function callWorker(kv, path, options = {}) {
  const req = new Request(`${ORIGIN}${path}`, options);
  return worker.fetch(req, { Tablics: kv });
}

test("OAuth discovery metadata & no wildcard CORS on /mcp", async () => {
  const kv = createMockKv();

  const resMeta = await callWorker(kv, "/.well-known/oauth-protected-resource");
  assert.equal(resMeta.status, 200);
  const meta = await resMeta.json();
  assert.equal(meta.resource, `${ORIGIN}/mcp`);
  assert.deepEqual(meta.authorization_servers, [ORIGIN]);

  const authMetaRes = await callWorker(kv, "/.well-known/oauth-authorization-server");
  assert.equal(authMetaRes.status, 200);
  const authMeta = await authMetaRes.json();
  assert.equal(authMeta.authorization_endpoint, `${ORIGIN}/oauth/authorize`);
  assert.equal(authMeta.token_endpoint, `${ORIGIN}/oauth/token`);
  assert.equal(authMeta.registration_endpoint, `${ORIGIN}/oauth/register`);

  const unauthMcp = await callWorker(kv, "/mcp", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ jsonrpc: "2.0", id: 1, method: "tools/list" }),
  });
  assert.equal(unauthMcp.status, 401);
  assert.equal(unauthMcp.headers.get("Access-Control-Allow-Origin"), null);
  assert.match(unauthMcp.headers.get("WWW-Authenticate") || "", /oauth-protected-resource/);
});

test("Full OAuth 2.1 + PKCE S256 + MCP tools + per-student isolation + revocation", async () => {
  const kv = createMockKv();
  const todayBaku = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Baku", year: "numeric", month: "2-digit", day: "2-digit" }).format(new Date());
  const tomorrowDate = (() => {
    const [y, m, d] = todayBaku.split("-").map(Number);
    const dt = new Date(Date.UTC(y, m - 1, d + 1));
    return `${dt.getUTCFullYear()}-${String(dt.getUTCMonth() + 1).padStart(2, "0")}-${String(dt.getUTCDate()).padStart(2, "0")}`;
  })();
  const isoDayOf = (s) => {
    const [y, m, d] = s.split("-").map(Number);
    const dow = new Date(Date.UTC(y, m - 1, d)).getUTCDay();
    return dow === 0 ? 7 : dow;
  };
  const todayIso = isoDayOf(todayBaku);
  const tomorrowIso = isoDayOf(tomorrowDate);

  await seedStudent(kv, {
    cardId: "AAAA1111",
    password: "SecretPassword1",
    firstName: "Ali",
    useAndroidSyncKey: true,
    lessons: [
      { subject: "Математика", teacher: "Иванова", classroom: "204", dayOfWeek: todayIso, startTime: "08:30", endTime: "09:15", homework: "№45–48", isHomeworkDone: false, isControlWork: true, controlWorkTopic: "Квадратные уравнения", weekType: 0 },
      { subject: "Физика", teacher: "Петров", classroom: "301", dayOfWeek: tomorrowIso, startTime: "09:25", endTime: "10:10", homework: "Параграф 12", isHomeworkDone: false, weekType: 0 },
    ],
    schoolEvents: [
      { id: "ev1", title: "Школьная олимпиада по математике", date: tomorrowDate, startTime: "14:00", location: "Актовый зал", description: "Регистрация у входа", category: "olympiad" },
    ],
  });

  await seedStudent(kv, {
    cardId: "BBBB2222",
    password: "OtherPassword2",
    firstName: "Leyla",
    lessons: [
      { subject: "История", teacher: "Алиева", classroom: "102", dayOfWeek: todayIso, startTime: "10:25", endTime: "11:10", homework: "Стр. 90", isHomeworkDone: false, weekType: 0 },
    ],
  });

  // 1. Dynamic client registration
  const regRes = await callWorker(kv, "/oauth/register", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ client_name: "ChatGPT", redirect_uris: ["https://chatgpt.com/connector_platform_oauth_redirect"] }),
  });
  assert.equal(regRes.status, 201);
  const client = await regRes.json();
  assert.ok(client.client_id.startsWith("tab_cli_"));

  // Unknown scopes must not silently expand to every permission.
  const badScopeReg = await callWorker(kv, "/oauth/register", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ redirect_uris: ["https://chatgpt.com/connector_platform_oauth_redirect"], scope: "admin:write" }),
  });
  assert.equal(badScopeReg.status, 400);

  // Reject javascript: redirect URI
  const badReg = await callWorker(kv, "/oauth/register", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ redirect_uris: ["javascript:alert(1)"] }),
  });
  assert.equal(badReg.status, 400);

  // 2. PKCE challenge & authorize GET
  const verifier = "v".repeat(48);
  const challenge = await sha256B64Url(verifier);
  const authGet = await callWorker(
    kv,
    `/oauth/authorize?client_id=${encodeURIComponent(client.client_id)}&redirect_uri=${encodeURIComponent(client.redirect_uris[0])}&response_type=code&state=xyz&scope=schedule%3Aread+homework%3Aread+events%3Aread&code_challenge=${encodeURIComponent(challenge)}&code_challenge_method=S256`
  );
  assert.equal(authGet.status, 200);
  const html = await authGet.text();
  const csrfMatch = html.match(/name="csrf" value="([0-9a-f]{32})"/);
  assert.ok(csrfMatch, "Expected CSRF token in consent HTML");

  // 3. Create 6-digit link code from Android app endpoint (wrong password rejected!)
  const badLink = await callWorker(kv, "/api/mcp/link-code", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ cardId: "AAAA1111", password: "wrong" }),
  });
  assert.equal(badLink.status, 401);

  const linkRes = await callWorker(kv, "/api/mcp/link-code", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ cardId: "AAAA1111", password: "SecretPassword1", label: "ChatGPT Phone" }),
  });
  assert.equal(linkRes.status, 200);
  const linkData = await linkRes.json();
  assert.match(linkData.code, /^\d{6}$/);

  // 4. Approve OAuth consent using the 6-digit link code
  const authPost = await callWorker(kv, "/oauth/authorize", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ csrf: csrfMatch[1], action: "approve", link_code: linkData.code }).toString(),
  });
  assert.equal(authPost.status, 302);
  const redirectLoc = new URL(authPost.headers.get("Location"));
  assert.equal(redirectLoc.searchParams.get("state"), "xyz");
  const authCode = redirectLoc.searchParams.get("code");
  assert.ok(authCode);

  // 5. Wrong PKCE verifier rejected
  const badTokenRes = await callWorker(kv, "/oauth/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "authorization_code",
      code: authCode,
      client_id: client.client_id,
      redirect_uri: client.redirect_uris[0],
      code_verifier: "wrong-verifier",
    }).toString(),
  });
  assert.equal(badTokenRes.status, 400);

  // Re-issue auth code via Card ID + Password for valid token exchange
  const authGet2 = await callWorker(
    kv,
    `/oauth/authorize?client_id=${encodeURIComponent(client.client_id)}&redirect_uri=${encodeURIComponent(client.redirect_uris[0])}&response_type=code&state=s2&scope=schedule%3Aread+homework%3Aread+events%3Aread&code_challenge=${encodeURIComponent(challenge)}&code_challenge_method=S256`
  );
  const csrf2 = (await authGet2.text()).match(/name="csrf" value="([0-9a-f]{32})"/)[1];
  const authPost2 = await callWorker(kv, "/oauth/authorize", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({ csrf: csrf2, action: "approve", card_id: "AAAA1111", password: "SecretPassword1" }).toString(),
  });
  const authCode2 = new URL(authPost2.headers.get("Location")).searchParams.get("code");

  const tokenRes = await callWorker(kv, "/oauth/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "authorization_code",
      code: authCode2,
      client_id: client.client_id,
      redirect_uri: client.redirect_uris[0],
      code_verifier: verifier,
    }).toString(),
  });
  assert.equal(tokenRes.status, 200);
  const tokenJson = await tokenRes.json();
  assert.equal(tokenJson.token_type, "Bearer");
  assert.ok(tokenJson.access_token.startsWith("tab_mcp_"));

  // Confirm raw token is NOT stored in KV (only SHA-256 hash!)
  for (const rawVal of kv._store.values()) {
    assert.ok(!rawVal.includes(tokenJson.access_token), "Raw bearer token must never be stored in KV");
  }

  const modernCall = async (method, params = {}, id = 101, extraHeaders = {}) => {
    const modernParams = { ...params, _meta: { "io.modelcontextprotocol/protocolVersion": "2026-07-28", "io.modelcontextprotocol/clientInfo": { name: "TablicsTest", version: "1.0.0" }, "io.modelcontextprotocol/clientCapabilities": {} } };
    const headers = { "Content-Type": "application/json", "Authorization": `Bearer ${tokenJson.access_token}`, "MCP-Protocol-Version": "2026-07-28", "Mcp-Method": method, ...extraHeaders };
    if (method === "tools/call" && params.name) headers["Mcp-Name"] = params.name;
    if (method === "resources/read" && params.uri) headers["Mcp-Name"] = params.uri;
    const res = await callWorker(kv, "/mcp", { method: "POST", headers, body: JSON.stringify({ jsonrpc: "2.0", id, method, params: modernParams }) });
    return { status: res.status, body: await res.json() };
  };

  const mcpCall = async (method, params = {}, id = 1) => {
    const res = await callWorker(kv, "/mcp", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "Authorization": `Bearer ${tokenJson.access_token}`,
      },
      body: JSON.stringify({ jsonrpc: "2.0", id, method, params }),
    });
    assert.equal(res.status, 200);
    return res.json();
  };

  const foreignOrigin = await callWorker(kv, "/mcp", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "Authorization": `Bearer ${tokenJson.access_token}`,
      "Origin": "https://attacker.example",
    },
    body: JSON.stringify({ jsonrpc: "2.0", id: 99, method: "tools/list" }),
  });
  assert.equal(foreignOrigin.status, 403, "MCP must reject untrusted browser origins");

  // 6. Modern stateless discovery and header validation
  const discover = await modernCall("server/discover");
  assert.equal(discover.status, 200);
  assert.deepEqual(discover.body.result.supportedVersions, ["2026-07-28", "2025-11-25", "2025-06-18", "2025-03-26"]);
  const modernList = await modernCall("tools/list");
  assert.equal(modernList.status, 200);
  assert.equal(modernList.body.result.resultType, "complete");
  const badModernHeader = await modernCall("tools/list", {}, 102, { "Mcp-Method": "resources/list" });
  assert.equal(badModernHeader.status, 400);
  assert.equal(badModernHeader.body.error.code, -32020);
  const missingModernResource = await modernCall("resources/read", { uri: "tablics://missing" }, 103);
  assert.equal(missingModernResource.status, 200);
  assert.equal(missingModernResource.body.error.code, -32602);

  // 7. Legacy initialize remains supported for older ChatGPT MCP clients.
  const init = await mcpCall("initialize", { protocolVersion: "2025-03-26" });
  assert.equal(init.result.serverInfo.name, "tablics-mcp");
  const list = await mcpCall("tools/list");
  assert.equal(list.result.tools.length, 7);

  // 7. Homework fuzzy matching ("математике" -> "Математика"), strictly Ali's data (no Leyla's "История"!)
  const profileWithoutScope = await mcpCall("tools/call", { name: "get_student_profile", arguments: {} });
  assert.equal(profileWithoutScope.error.code, -32003, "Profile data must require profile:read");

  const hwAll = await mcpCall("tools/call", { name: "get_homework", arguments: {} });
  assert.equal(hwAll.result.structuredContent.totalCount, 2);
  const hwAllText = JSON.stringify(hwAll.result);
  assert.ok(!hwAllText.includes("История"), "Must isolate student data — Leyla's lessons must not leak to Ali");

  const hwMath = await mcpCall("tools/call", { name: "get_homework", arguments: { subject: "математике" } });
  assert.equal(hwMath.result.structuredContent.totalCount, 1);
  assert.equal(hwMath.result.structuredContent.items[0].subject, "Математика");
  assert.equal(hwMath.result.structuredContent.items[0].homework, "№45–48");

  // 8. Tomorrow schedule
  const tom = await mcpCall("tools/call", { name: "get_schedule_today_tomorrow", arguments: { which: "tomorrow" } });
  assert.equal(tom.result.structuredContent.timezone, "Asia/Baku");
  assert.equal(tom.result.structuredContent.days.length, 1);
  assert.equal(tom.result.structuredContent.days[0].lessons[0].subject, "Физика");

  // 9. Specific date + week + next lesson + school events
  const byDate = await mcpCall("tools/call", { name: "get_schedule_for_date", arguments: { date: tomorrowDate } });
  assert.equal(byDate.result.structuredContent.lessonsCount, 1);

  const week = await mcpCall("tools/call", { name: "get_week_schedule", arguments: { weekOffset: 0 } });
  assert.equal(week.result.structuredContent.days.length, 7);

  const nextLesson = await mcpCall("tools/call", { name: "get_next_lesson", arguments: {} });
  assert.ok(nextLesson.result.structuredContent.nextLesson);

  const events = await mcpCall("tools/call", { name: "get_school_events", arguments: { daysAhead: 14 } });
  assert.ok(events.result.structuredContent.events.some((e) => e.source === "tablics_event" && e.title.includes("олимпиада")));
  assert.ok(events.result.structuredContent.events.some((e) => e.source === "control_work" && e.title.includes("Математика")));

  // 10. List & revoke token from Android app endpoint
  const listTokensRes = await callWorker(kv, "/api/mcp/tokens", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ cardId: "AAAA1111", password: "SecretPassword1" }),
  });
  const listTokens = await listTokensRes.json();
  assert.equal(listTokens.tokens.length, 1);
  assert.ok(!JSON.stringify(listTokens).includes(tokenJson.access_token));

  const revokeRes = await callWorker(kv, "/api/mcp/tokens/revoke", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ cardId: "AAAA1111", password: "SecretPassword1", tokenId: listTokens.tokens[0].tokenId }),
  });
  assert.equal(revokeRes.status, 200);

  const afterRevoke = await callWorker(kv, "/mcp", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "Authorization": `Bearer ${tokenJson.access_token}`,
    },
    body: JSON.stringify({ jsonrpc: "2.0", id: 9, method: "tools/list" }),
  });
  assert.equal(afterRevoke.status, 401);
});
