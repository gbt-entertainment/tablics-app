# Tablics isolated OAuth test environment

This directory runs the existing Worker and MCP module behind a local-only Wrangler entrypoint. OAuth authorization sessions and authorization codes are stored in the SQLite Durable Object; client registrations and access/refresh token records remain in the synthetic local KV namespace.

## Isolation guarantees

- `wrangler.test.toml` uses a separate Worker name and synthetic local KV namespace IDs.
- Vitest uses Cloudflare's local Workers runtime; no `--remote` flags or Production resource IDs are present.
- No Production secrets, account IDs, KV namespace IDs, routes, domains, or custom domains are configured.
- Tests seed only synthetic records in the local test KV.
- `worker.test.js` delegates requests to the existing `worker.js`; schedule and business logic are not copied.
- The test-only SQLite Durable Object binding uses the stable name `tablics-oauth-global`.

Do not run `wrangler deploy` with this config. Do not add a Production KV namespace ID or secrets to this directory.

## Run locally

From the repository root:

```sh
cd cloudflare
npm install --global npm@11
npm install --no-audit --no-fund
npm test
npm run dev
```

Use Node.js 22.9+ and npm 11. The dev command uses `wrangler.test.toml` with `--local`; stop it with Ctrl+C.

## Coverage

- Real HTTP flows through `SELF.fetch`: DCR registration, browser consent/login, Android approval, token exchange, session lookup/status/completion, revoke, and authenticated MCP requests.
- Wrong PKCE, client ID, redirect URI, expiry, replay, parallel token exchange, and parallel session approval.
- Browser CSRF rejection and atomic CSRF rotation after failed credentials.
- ChatGPT refresh-token rotation and Google/Gemini Persistent Linking (same refresh token retained, expiry extended).
- MCP `initialize` and `tools/list` after OAuth-issued access tokens.
- SQLite primitive tests independently verify transaction-level code consumption, session claims, client binding, and refresh-token ownership.

The expired-code HTTP test seeds an already-expired synthetic DO record, then exercises the real `/oauth/token` HTTP handler. The token exchange itself is not a direct DO-method test.

## Production deployment boundary

The repository's Production Worker configuration is intentionally not changed here. Before deploying this source, the Production Worker must be separately configured with a SQLite Durable Object binding and its migration. Until that separate, explicitly approved deployment/configuration step is completed, OAuth endpoints fail closed if `OAUTH_ATOMIC_STATE` is absent. This branch does not run or authorize a Production migration.

