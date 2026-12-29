import test from "node:test";
import assert from "node:assert/strict";
import worker from "./worker.js";

function createMockKv() {
  const store = new Map();
  return {
    async get(key, type = "text") {
      const value = store.has(key) ? store.get(key) : null;
      if (value === null) return null;
      if (type === "json") return JSON.parse(value);
      return value;
    },
    async put(key, value, options) {
      store.set(key, typeof value === "string" ? value : JSON.stringify(value));
    },
    async delete(key) {
      store.delete(key);
    },
    _store: store,
  };
}

async function sha256Hex(value) {
  const bytes = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value)));
  return Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join("");
}

async function hashPassword(password) {
  const salt = new Uint8Array(16);
  crypto.getRandomValues(salt);
  const key = await crypto.subtle.importKey(
    "raw", new TextEncoder().encode(password), { name: "PBKDF2" }, false, ["deriveBits"]
  );
  const bits = await crypto.subtle.deriveBits(
    { name: "PBKDF2", salt, iterations: 65_536, hash: "SHA-256" }, key, 256
  );
  const hex = (bytes) => Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join("");
  return `PBKDF2_SHA256:${hex(salt)}:${hex(new Uint8Array(bits))}`;
}

async function seedAccount(kv, cardId, password) {
  const cardHash = (await sha256Hex(`tablics:${cardId}`)).slice(0, 32);
  await kv.put(`account:${cardHash}`, JSON.stringify({
    cardId,
    passwordHash: await hashPassword(password),
    roleName: "STUDENT",
  }));
  return cardHash;
}

async function callWorker(kv, path, body, env = {}) {
  const request = new Request(`https://tablics.example${path}`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "CF-Connecting-IP": "192.0.2.10" },
    body: JSON.stringify(body),
  });
  return worker.fetch(request, { Tablics: kv, ...env });
}

test("push admin check rejects non-administrator even with valid account credentials", async () => {
  const kv = createMockKv();
  const cardId = "AAAA1111";
  const password = "SecretPassword1";
  const cardHash = await seedAccount(kv, cardId, password);
  const res = await callWorker(kv, "/api/push/admin-check", { cardId, password }, {
    TABLICS_ADMIN_CARD_HASH: "00000000000000000000000000000000",
  });
  assert.equal(res.status, 403);
  assert.equal((await res.json()).error, "Administrator access required");
  assert.ok(cardHash);
});

test("push admin check accepts only the configured administrator identity", async () => {
  const kv = createMockKv();
  const cardId = "ADMIN123";
  const password = "StrongPassword1";
  const cardHash = await seedAccount(kv, cardId, password);
  const res = await callWorker(kv, "/api/push/admin-check", { cardId, password }, {
    TABLICS_ADMIN_CARD_HASH: cardHash,
  });
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), { ok: true, isAdmin: true });
});

test("broadcast rejects malformed link before attempting FCM delivery", async () => {
  const kv = createMockKv();
  const cardId = "ADMIN123";
  const password = "StrongPassword1";
  const cardHash = await seedAccount(kv, cardId, password);
  const res = await callWorker(kv, "/api/push/broadcast", {
    cardId, password, title: "Update", body: "Hello", url: "javascript:alert(1)",
  }, { TABLICS_ADMIN_CARD_HASH: cardHash });
  assert.equal(res.status, 400);
  assert.match((await res.json()).error, /HTTPS/);
});

test("broadcast stores announcement without an FCM service account", async () => {
  const kv = createMockKv();
  const cardId = "ADMIN123";
  const password = "StrongPassword1";
  const cardHash = await seedAccount(kv, cardId, password);
  const res = await callWorker(kv, "/api/push/broadcast", {
    cardId, password, title: "Update", body: "Hello",
  }, { TABLICS_ADMIN_CARD_HASH: cardHash });
  assert.equal(res.status, 200);
  const result = await res.json();
  assert.equal(result.ok, true);
  assert.equal(result.delivery, "polling");
  assert.equal((await kv.get(`push:broadcast:${result.id}`, "json")).body, "Hello");
});

test("public polling endpoint returns only announcements newer than cursor", async () => {
  const kv = createMockKv();
  const oldItem = { id: "old", title: "Old", body: "Old body", sentAtMs: 100 };
  const newItem = { id: "new", title: "New", body: "New body", sentAtMs: 200, url: "" };
  await kv.put("push:broadcast:old", JSON.stringify(oldItem));
  await kv.put("push:broadcast:new", JSON.stringify(newItem));
  await kv.put("push:broadcast:index", JSON.stringify([
    { id: "new", sentAtMs: 200 }, { id: "old", sentAtMs: 100 },
  ]));
  const res = await worker.fetch(new Request("https://tablics.example/api/push/updates?since=100"), { Tablics: kv });
  assert.equal(res.status, 200);
  const result = await res.json();
  assert.deepEqual(result.updates.map((item) => item.id), ["new"]);
});
