# Требования для Cloudflare Worker (Android App Links + OAuth 2.1)

По результатам проверки живого Worker (`https://tablics.shamxalrasul.workers.dev`):

## 1. Обязательно для Android App Links (сейчас возвращает 404)
Добавить маршрут:
- `GET /.well-known/assetlinks.json`
- Ответ: `200 OK`, `Content-Type: application/json; charset=utf-8`, без редиректов (301/302 ломают верификацию Android).
- Тело: содержимое файла `cloudflare-worker/assetlinks.json`.
- Для release-сборок (Google Play / RuStore / upload keystore) добавить в массив `sha256_cert_fingerprints` SHA-256 отпечаток релизного сертификата.

## 2. Подтверждённый текущий контракт OAuth 2.1 на живом Worker
Android-приложение уже настроено строго под существующие маршруты и параметры:
- `GET /.well-known/oauth-authorization-server` -> `200 OK`
- `GET /.well-known/oauth-protected-resource` -> `200 OK`
- `GET /oauth/authorize?response_type=code&client_id=...&redirect_uri=...&code_challenge=...&code_challenge_method=S256&state=...&scope=...` -> `200 OK` (HTML) или `400` при неизвестном/просроченном `client_id`
- `POST /oauth/authorize` (`application/x-www-form-urlencoded`):
  - поля: `client_id`, `redirect_uri`, `code_challenge`, `state`, `scope`, `identifier` (Card ID / номер карты / подтверждённый Email), `password`, `action` (`approve` | `deny`)
  - при `approve`: `302 Location: <redirect_uri>?code=<one_time_code>&state=<state>` (без `access_token`)
  - при `deny`: `302 Location: <redirect_uri>?error=access_denied&error_description=Cancelled+by+user&state=<state>`
  - при ошибке: `401` / `400` HTML с `<div class="err">...</div>`
- `POST /oauth/token` -> обмен одноразового `code` + `code_verifier` (PKCE S256)
- `POST /oauth/revoke` -> отзыв токена
- `GET /privacy` -> `200 OK`

## 3. Рекомендуемые доработки безопасности на стороне Cloudflare
1. **Серверная CSRF-сессия и срок жизни на `/oauth/authorize`:**
   - Сейчас `GET /oauth/authorize` передаёт параметры только в hidden inputs без `csrf` и без TTL.
   - Нужно сохранять сессию в KV (`oauth_session:<id>`, TTL 600 сек), передавать `<input type="hidden" name="csrf" value="...">` (Android-клиент уже автоматически прокидывает `csrf`, если сервер его прислал!), проверять TTL и одноразовость на `POST /oauth/authorize`.
2. **Обязательная проверка `code_challenge_method=S256` и `redirect_uri` на `POST /oauth/authorize`:**
   - Проверять точное совпадение `redirect_uri` со списком зарегистрированных URI клиента и наличие PKCE S256.
3. **JSON-ответы при `Accept: application/json` (опционально):**
   - `GET /oauth/authorize` -> `{ ok, clientName, redirectUri, scope, state, csrf, expiresAtMs }`
   - `POST /oauth/authorize` -> `{ ok, redirectUrl }` (вместо HTML-парсинга ошибок и заголовка).
4. **CORS на `/oauth/token` и `/mcp`:**
   - Убрать `Access-Control-Allow-Origin: *` с защищённых маршрутов (`/mcp`, `/oauth/token`, `/oauth/revoke`).
5. **Маршруты управления MCP из настроек приложения (сейчас возвращают 404 на живом Worker):**
   - Если нужны кнопки создания 6-значного кода, списка подключений и отзыва токенов прямо в разделе «ChatGPT и MCP», добавить маршруты `POST /api/mcp/link-code`, `POST /api/mcp/tokens`, `POST /api/mcp/tokens/revoke` (готовая реализация есть в `cloudflare-worker/worker.js`).
