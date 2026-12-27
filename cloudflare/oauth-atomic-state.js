import { DurableObject } from "cloudflare:workers";

/**
 * SQLite-backed, globally serialized OAuth authorization state.
 * Callers pass SHA-256 hashes for authorization codes; raw codes are never persisted.
 * Session claims, CSRF rotation, code issuance and code consumption are transactional.
 */
export class OAuthAtomicState extends DurableObject {
  constructor(ctx, env) {
    super(ctx, env);
    this.ctx.storage.sql.exec(`
      CREATE TABLE IF NOT EXISTS authorization_codes (
        code_hash TEXT PRIMARY KEY,
        client_id TEXT NOT NULL,
        redirect_uri TEXT NOT NULL,
        pkce_challenge TEXT NOT NULL,
        expires_at INTEGER NOT NULL,
        payload_json TEXT NOT NULL,
        consumed_at INTEGER
      );
      CREATE TABLE IF NOT EXISTS oauth_sessions (
        session_id TEXT PRIMARY KEY,
        csrf_token TEXT NOT NULL,
        expires_at INTEGER NOT NULL,
        status TEXT NOT NULL,
        payload_json TEXT NOT NULL,
        consumed_at INTEGER,
        completion_url TEXT
      );
      CREATE TABLE IF NOT EXISTS android_link_codes (
        code_hash TEXT PRIMARY KEY,
        card_hash TEXT NOT NULL,
        card_id TEXT NOT NULL,
        expires_at INTEGER NOT NULL,
        bound_session_id TEXT,
        consumed_at INTEGER
      );
      CREATE TABLE IF NOT EXISTS refresh_tokens (
        token_hash TEXT PRIMARY KEY,
        client_id TEXT NOT NULL,
        card_hash TEXT NOT NULL,
        expires_at INTEGER NOT NULL,
        payload_json TEXT NOT NULL
      );
    `);
  }

  async createAuthorizationCode(codeHash, record) {
    if (!codeHash || !record?.client_id || !record?.redirect_uri ||
        !record?.code_challenge || !Number.isInteger(record?.expires_at)) {
      throw new TypeError("Invalid authorization code record");
    }
    const result = this.ctx.storage.sql.exec(
      `INSERT INTO authorization_codes
       (code_hash, client_id, redirect_uri, pkce_challenge, expires_at, payload_json, consumed_at)
       VALUES (?, ?, ?, ?, ?, ?, NULL)
       ON CONFLICT(code_hash) DO NOTHING
       RETURNING code_hash`,
      codeHash,
      record.client_id,
      record.redirect_uri,
      record.code_challenge,
      record.expires_at,
      JSON.stringify(record),
    );
    return result.toArray().length === 1;
  }

  async consumeAuthorizationCode(codeHash, clientId, redirectUri, pkceChallenge, now) {
    return this.ctx.storage.transactionSync(() => {
      const changed = this.ctx.storage.sql.exec(
        `UPDATE authorization_codes
         SET consumed_at = ?
         WHERE code_hash = ?
           AND client_id = ?
           AND redirect_uri = ?
           AND pkce_challenge = ?
           AND expires_at >= ?
           AND consumed_at IS NULL
         RETURNING code_hash`,
        now, codeHash, clientId, redirectUri, pkceChallenge, now,
      );
      if (changed.toArray().length !== 1) return null;
      const row = this.ctx.storage.sql
        .exec("SELECT payload_json FROM authorization_codes WHERE code_hash = ?", codeHash)
        .toArray()[0];
      return row ? JSON.parse(row.payload_json) : null;
    });
  }

  async getAuthorizationCodeState(codeHash) {
    const row = this.ctx.storage.sql
      .exec("SELECT client_id, expires_at, consumed_at FROM authorization_codes WHERE code_hash = ?", codeHash)
      .toArray()[0];
    return row || null;
  }


  async createAndroidLinkCode(codeHash, cardHash, cardId, expiresAt, now, sessionId = null) {
    if (!codeHash || !/^[A-Za-z0-9_-]{16,64}$/.test(String(cardHash || "")) ||
        !String(cardId || "").trim() || !Number.isInteger(expiresAt)) {
      throw new TypeError("Invalid Android link code record");
    }
    return this.ctx.storage.transactionSync(() => {
      if (sessionId) {
        const session = this.ctx.storage.sql.exec(
          `SELECT payload_json FROM oauth_sessions
           WHERE session_id = ? AND status = 'pending' AND expires_at >= ? AND consumed_at IS NULL`,
          sessionId, now,
        ).toArray()[0];
        if (!session) return false;
        const payload = JSON.parse(session.payload_json);
        if ((payload.card_hash && payload.card_hash !== cardHash) ||
            (payload.card_id && payload.card_id !== cardId)) return false;
      }
      const inserted = this.ctx.storage.sql.exec(
        `INSERT INTO android_link_codes
         (code_hash, card_hash, card_id, expires_at, bound_session_id, consumed_at)
         VALUES (?, ?, ?, ?, ?, NULL)
         ON CONFLICT(code_hash) DO NOTHING RETURNING code_hash`,
        codeHash, cardHash, cardId, expiresAt, sessionId,
      );
      return inserted.toArray().length === 1;
    });
  }

  async getAndroidLinkCode(codeHash) {
    const row = this.ctx.storage.sql.exec(
      `SELECT code_hash, card_hash, card_id, expires_at, bound_session_id, consumed_at
       FROM android_link_codes WHERE code_hash = ?`,
      codeHash,
    ).toArray()[0];
    return row || null;
  }

  async consumeAndroidLinkCode(codeHash, sessionId, now) {
    return this.ctx.storage.transactionSync(() => {
      const link = this.ctx.storage.sql.exec(
        `SELECT card_hash, card_id, expires_at, bound_session_id, consumed_at
         FROM android_link_codes WHERE code_hash = ?`,
        codeHash,
      ).toArray()[0];
      if (!link || link.expires_at < now || link.consumed_at !== null ||
          (link.bound_session_id && link.bound_session_id !== sessionId)) return null;
      const session = this.ctx.storage.sql.exec(
        `SELECT payload_json FROM oauth_sessions
         WHERE session_id = ? AND status = 'pending' AND expires_at >= ? AND consumed_at IS NULL`,
        sessionId, now,
      ).toArray()[0];
      if (!session || !link.card_hash || !link.card_id) return null;
      const payload = JSON.parse(session.payload_json);
      if ((payload.card_hash && payload.card_hash !== link.card_hash) ||
          (payload.card_id && payload.card_id !== link.card_id)) return null;

      const consumed = this.ctx.storage.sql.exec(
        `UPDATE android_link_codes
         SET bound_session_id = ?, consumed_at = ?
         WHERE code_hash = ? AND expires_at >= ? AND consumed_at IS NULL
           AND (bound_session_id IS NULL OR bound_session_id = ?)
         RETURNING code_hash`,
        sessionId, now, codeHash, now, sessionId,
      );
      if (consumed.toArray().length !== 1) return null;

      const nextPayload = { ...payload, card_hash: link.card_hash, card_id: link.card_id };
      const updated = this.ctx.storage.sql.exec(
        `UPDATE oauth_sessions SET payload_json = ?
         WHERE session_id = ? AND status = 'pending' AND expires_at >= ? AND consumed_at IS NULL
         RETURNING session_id`,
        JSON.stringify(nextPayload), sessionId, now,
      );
      if (updated.toArray().length !== 1) throw new Error("OAuth session binding lost; transaction rolled back");
      return { card_hash: link.card_hash, card_id: link.card_id, session_id: sessionId };
    });
  }

  async storeRefreshToken(tokenHash, clientId, cardHash, expiresAt, payload = {}) {
    const result = this.ctx.storage.sql.exec(
      `INSERT INTO refresh_tokens (token_hash, client_id, card_hash, expires_at, payload_json)
       VALUES (?, ?, ?, ?, ?)
       ON CONFLICT(token_hash) DO NOTHING
       RETURNING token_hash`,
      tokenHash, clientId, cardHash, expiresAt, JSON.stringify(payload),
    );
    return result.toArray().length === 1;
  }

  async extendPersistentRefreshToken(tokenHash, clientId, cardHash, now, nextExpiresAt) {
    return this.ctx.storage.transactionSync(() => {
      const changed = this.ctx.storage.sql.exec(
        `UPDATE refresh_tokens SET expires_at = ?
         WHERE token_hash = ? AND client_id = ? AND card_hash = ? AND expires_at >= ?
         RETURNING token_hash`,
        nextExpiresAt, tokenHash, clientId, cardHash, now,
      );
      return changed.toArray().length === 1;
    });
  }

  async getRefreshTokenState(tokenHash) {
    const row = this.ctx.storage.sql
      .exec("SELECT token_hash, client_id, card_hash, expires_at, payload_json FROM refresh_tokens WHERE token_hash = ?", tokenHash)
      .toArray()[0];
    return row ? { ...row, payload: JSON.parse(row.payload_json) } : null;
  }

  async createSession(sessionId, csrfToken, expiresAt, payload) {
    return this.ctx.storage.transactionSync(() => {
      const result = this.ctx.storage.sql.exec(`INSERT INTO oauth_sessions
        (session_id, csrf_token, expires_at, status, payload_json, consumed_at, completion_url)
        VALUES (?, ?, ?, 'pending', ?, NULL, NULL)
        ON CONFLICT(session_id) DO NOTHING RETURNING session_id`,
        sessionId, csrfToken, expiresAt, JSON.stringify(payload ?? {}));
      return result.toArray().length === 1;
    });
  }

  async rotateSessionCsrf(sessionId, expectedCsrf, nextCsrf, now) {
    return this.ctx.storage.transactionSync(() => {
      const changed = this.ctx.storage.sql.exec(`UPDATE oauth_sessions
        SET csrf_token = ?
        WHERE session_id = ? AND csrf_token = ? AND status = 'pending'
          AND expires_at >= ? AND consumed_at IS NULL
        RETURNING session_id`, nextCsrf, sessionId, expectedCsrf, now);
      return changed.toArray().length === 1;
    });
  }

  async deleteCompletedSession(sessionId, expectedStatus, now) {
    if (expectedStatus !== "approved" && expectedStatus !== "denied") return false;
    return this.ctx.storage.transactionSync(() => {
      const changed = this.ctx.storage.sql.exec(`DELETE FROM oauth_sessions
        WHERE session_id = ? AND status = ? AND consumed_at IS NOT NULL
        RETURNING session_id`, sessionId, expectedStatus);
      return changed.toArray().length === 1;
    });
  }

  async getSession(sessionId) {
    const row = this.ctx.storage.sql
      .exec("SELECT session_id, csrf_token, expires_at, status, payload_json, consumed_at, completion_url FROM oauth_sessions WHERE session_id = ?", sessionId)
      .toArray()[0];
    if (!row) return null;
    return {
      sessionId: row.session_id,
      csrfToken: row.csrf_token,
      expiresAt: row.expires_at,
      status: row.status,
      consumedAt: row.consumed_at,
      completionUrl: row.completion_url,
      payload: JSON.parse(row.payload_json),
    };
  }

  async claimSession(sessionId, csrfToken, decision, now, completionUrl = null) {
    if (decision !== "approved" && decision !== "denied") {
      throw new TypeError("Decision must be approved or denied");
    }
    return this.ctx.storage.transactionSync(() => {
      const changed = this.ctx.storage.sql.exec(
        `UPDATE oauth_sessions
         SET status = ?, consumed_at = ?, completion_url = ?
         WHERE session_id = ?
           AND csrf_token = ?
           AND status = 'pending'
           AND expires_at >= ?
           AND consumed_at IS NULL
         RETURNING session_id`,
        decision, now, completionUrl, sessionId, csrfToken, now,
      );
      return changed.toArray().length === 1;
    });
  }

  async approveSessionAndCreateCode(sessionId, csrfToken, now, codeHash, codeRecord, completionUrl, androidLinkCodeHash = null) {
    if (!codeHash || !codeRecord?.client_id || !codeRecord?.redirect_uri ||
        !codeRecord?.code_challenge || !Number.isInteger(codeRecord?.expires_at)) {
      throw new TypeError("Invalid authorization code record");
    }
    return this.ctx.storage.transactionSync(() => {
      const session = this.ctx.storage.sql
        .exec(
          `SELECT payload_json FROM oauth_sessions
           WHERE session_id = ? AND csrf_token = ?
             AND status = 'pending' AND expires_at >= ? AND consumed_at IS NULL`,
          sessionId, csrfToken, now,
        )
        .toArray()[0];
      if (!session) return null;
      let sessionPayload = JSON.parse(session.payload_json);
      if (androidLinkCodeHash) {
        const link = this.ctx.storage.sql.exec(
          `SELECT card_hash, card_id, expires_at, bound_session_id, consumed_at
           FROM android_link_codes WHERE code_hash = ?`,
          androidLinkCodeHash,
        ).toArray()[0];
        if (!link || link.expires_at < now || link.consumed_at !== null ||
            !link.card_hash || !link.card_id ||
            (link.bound_session_id && link.bound_session_id !== sessionId) ||
            (sessionPayload.card_hash && sessionPayload.card_hash !== link.card_hash) ||
            (sessionPayload.card_id && sessionPayload.card_id !== link.card_id)) return null;
        const consumedLink = this.ctx.storage.sql.exec(
          `UPDATE android_link_codes SET bound_session_id = ?, consumed_at = ?
           WHERE code_hash = ? AND expires_at >= ? AND consumed_at IS NULL
             AND (bound_session_id IS NULL OR bound_session_id = ?)
           RETURNING code_hash`,
          sessionId, now, androidLinkCodeHash, now, sessionId,
        );
        if (consumedLink.toArray().length !== 1) return null;
        sessionPayload = { ...sessionPayload, card_hash: link.card_hash, card_id: link.card_id };
        const bindOwner = this.ctx.storage.sql.exec(
          `UPDATE oauth_sessions SET payload_json = ?
           WHERE session_id = ? AND status = 'pending' AND expires_at >= ? AND consumed_at IS NULL
           RETURNING session_id`,
          JSON.stringify(sessionPayload), sessionId, now,
        );
        if (bindOwner.toArray().length !== 1) throw new Error("OAuth session owner binding lost; transaction rolled back");
      }
      if (sessionPayload.client_id !== codeRecord.client_id ||
          sessionPayload.redirect_uri !== codeRecord.redirect_uri ||
          sessionPayload.code_challenge !== codeRecord.code_challenge ||
          !Array.isArray(sessionPayload.scopes) ||
          (sessionPayload.card_hash && sessionPayload.card_hash !== codeRecord.card_hash) ||
          (sessionPayload.card_id && sessionPayload.card_id !== codeRecord.card_id)) return null;

      const inserted = this.ctx.storage.sql.exec(
        `INSERT INTO authorization_codes
         (code_hash, client_id, redirect_uri, pkce_challenge, expires_at, payload_json, consumed_at)
         VALUES (?, ?, ?, ?, ?, ?, NULL)
         ON CONFLICT(code_hash) DO NOTHING
         RETURNING code_hash`,
        codeHash,
        codeRecord.client_id,
        codeRecord.redirect_uri,
        codeRecord.code_challenge,
        codeRecord.expires_at,
        JSON.stringify(codeRecord),
      );
      if (inserted.toArray().length !== 1) return null;

      const changed = this.ctx.storage.sql.exec(
        `UPDATE oauth_sessions
         SET status = 'approved', consumed_at = ?, completion_url = ?
         WHERE session_id = ? AND csrf_token = ?
           AND status = 'pending' AND expires_at >= ? AND consumed_at IS NULL
         RETURNING session_id`,
        now, completionUrl, sessionId, csrfToken, now,
      );
      if (changed.toArray().length !== 1) {
        throw new Error("Session claim lost; transaction rolled back");
      }
      return sessionPayload;
    });
  }
}
