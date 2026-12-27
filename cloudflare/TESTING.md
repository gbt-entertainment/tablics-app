# Tablics isolated OAuth test environment

This directory runs the existing `worker.js` and `mcp-module.js` behind a local-only Wrangler entrypoint. The schedule/business logic is not copied or reimplemented.

## Isolation guarantees

- `wrangler.test.toml` uses a distinct Worker name and synthetic local KV namespace IDs.
- Vitest uses Cloudflare's local Workers runtime; no `--remote` flags or Production resource IDs are present.
- No Production secrets, account IDs, KV namespace IDs, routes, domains, or custom domains are configured.
- The test KV is seeded only with synthetic records in test code.
- `worker.test.js` delegates application requests to the existing `worker.js`.
- The SQLite Durable Object binding exists only in this local test config.

Do not run `wrangler deploy` with this config. Do not add a Production KV namespace ID or secrets to this directory.

## Run locally

From the repository root:

```sh
cd cloudflare
# Use Node.js 22.9+ and npm 11
npm install --global npm@11
npm install --no-audit --no-fund
npm test
npm run dev
```

The dev command uses `wrangler.test.toml` and `--local`. It starts a local Worker only. Stop it with Ctrl+C.

To run only the Durable Object tests:

```sh
npx vitest run --config vitest.config.js test/oauth-atomic-state.test.mjs
```

To run only MCP smoke tests:

```sh
npx vitest run --config vitest.config.js test/mcp-worker.test.mjs
```

## What is covered now

- ChatGPT-shaped and Gemini-shaped synthetic client state in the SQLite Durable Object.
- PKCE S256 challenge binding.
- Invalid PKCE, client ID, redirect URI and expiry do not consume a code.
- One-time code consumption and parallel exchange (exactly one winner).
- One-time/parallel session confirmation.
- Isolation between synthetic client IDs.
- MCP `initialize` and `tools/list` against the existing Worker.

## Deliberate gaps (not represented as passing)

The current `mcp-module.js` still uses `env.Tablics` KV directly for OAuth codes, sessions and refresh tokens. This stage does not silently claim those handlers now use the Durable Object. The following tests are TODO until the OAuth handlers are explicitly integrated and fixed:

- Gemini refresh-token Persistent Linking.
- Existing ChatGPT refresh behavior under the new integration.
- End-to-end OAuth register/authorize/token flow through the Durable Object.
- Real schedule retrieval through MCP (requires synthetic account/password/schedule fixtures matching the current account schema).

The next stage should integrate the tested DO transaction methods into the existing OAuth handlers without copying or changing schedule logic.
