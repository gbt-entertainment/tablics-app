# Tablics isolated OAuth test environment

This directory runs the actual `cloudflare/worker.js` entrypoint in Wrangler's local Workers runtime. The Worker itself exports `OAuthAtomicState`; the `OAUTH_ATOMIC_STATE` binding and SQLite migration point to that exact class. OAuth sessions, authorization codes, and Android one-time link codes are stored in the SQLite Durable Object; client registrations and access/refresh token records remain in the synthetic local KV namespace.

## Isolation guarantees

- `wrangler.test.toml` uses a separate Worker name and synthetic local KV namespace IDs.
- Vitest uses Cloudflare's local Workers runtime; no `--remote` flags or Production resource IDs are present.
- No Production secrets, account IDs, KV namespace IDs, routes, domains, or custom domains are configured.
- Tests seed only synthetic records in the local test KV.
- The SQLite Durable Object binding uses the stable name `tablics-oauth-global`.
- The test config allowlists one synthetic Gemini client ID through `GEMINI_PERSISTENT_CLIENT_IDS`; dynamic clients named `Google` or `Gemini` are not trusted.
- Android link-code creation is exercised through `/api/mcp/link-code`; approval consumes the code and issues the OAuth authorization code in one SQLite transaction.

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

- 28 HTTP test cases through `SELF.fetch`: DCR registration, browser consent/login, Android approval, token exchange, session lookup/status/completion, revoke, and authenticated MCP requests.
- A regression test imports `OAuthAtomicState` from the actual Worker entrypoint and resolves the same class through `env.OAUTH_ATOMIC_STATE` after an HTTP-created session.
- Wrong PKCE, client ID, redirect URI, expiry, replay, parallel token exchange, and parallel session approval.
- Browser CSRF rejection and atomic CSRF rotation after failed credentials.
- ChatGPT refresh-token rotation and server-allowlisted Google/Gemini Persistent Linking (same refresh token retained, expiry extended, client and account owner checked).
- Dynamic clients named `Google` and `Gemini` do not receive Persistent Linking.
- Android link-code success, expiry, replay, owner mismatch, session binding, same-session confirmation race and cross-session parallel consumption through HTTP; code consumption and OAuth approval/code issuance share one SQLite transaction.
- MCP `initialize` and `tools/list` after OAuth-issued access tokens.
- SQLite primitive tests independently verify transaction-level code consumption, session claims, client binding, and refresh-token ownership.

The expired authorization-code and Android link-code HTTP tests seed already-expired synthetic DO records, then exercise the real HTTP handlers. Test setup may seed DO fixtures directly; all behavior under test is exercised through `SELF.fetch`.

## Production deployment boundary

The repository's Production Worker configuration is intentionally not changed here. Before deploying this source, the Production Worker must be separately configured with a SQLite Durable Object binding and its migration, and `GEMINI_PERSISTENT_CLIENT_IDS` must be set to a comma-separated allowlist of exact trusted Google/Gemini OAuth client IDs. Do not grant this privilege based on `client_name`. Until that separate, explicitly approved deployment/configuration step is completed, OAuth and Android link-code issuance fail closed if `OAUTH_ATOMIC_STATE` is absent. This branch does not run or authorize a Production migration.

