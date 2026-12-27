# Tablics MCP compatibility and security notes

## Supported protocol revisions

The Worker keeps compatibility with the legacy initialization-based Streamable HTTP revisions:
- 2025-03-26
- 2025-06-18
- 2025-11-25

It also implements the stateless request shape for 2026-07-28:
- `server/discover`
- per-request protocol metadata in `params._meta`
- `MCP-Protocol-Version`, `Mcp-Method`, and `Mcp-Name` validation
- cache metadata on discovery, list, and resource responses
- no `initialize` handshake for 2026-07-28 requests

The legacy and stateless request shapes are handled separately. The 2026-07-28 support currently covers the Tablics tools and resources; optional subscriptions and streaming notifications are not implemented.

## Origin validation

The Worker accepts requests with no `Origin` header (typical for server-to-server requests) and same-origin requests. If a browser sends a cross-origin `Origin`, it must exactly match an entry in the optional Worker environment variable:

`MCP_ALLOWED_ORIGINS`

Set it to a comma-separated list of exact origins, for example `https://example-client.invalid`. Do not include paths or trailing slashes. Only add origins that are confirmed to be used by the intended MCP client. An unlisted origin receives HTTP 403.

This variable is optional. Production configuration must be reviewed separately before deployment; this branch does not change Cloudflare production settings.

## Authorization scopes

- `schedule:read`: daily, date-specific, weekly, and next-lesson tools; weekly schedule resource.
- `homework:read`: homework tool and active-homework resource.
- `events:read`: school-events tool and upcoming-events resource.
- `profile:read`: student-profile tool.

Unknown scopes are rejected. Tool and resource handlers check the token's granted scope before loading student data.
