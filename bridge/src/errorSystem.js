'use strict';

const ERROR_CATEGORIES = {
  NETWORK: 'NETWORK',
  PAIRING_AUTH: 'PAIRING_AUTH',
  RATE_LIMIT: 'RATE_LIMIT',
  DATABASE: 'DATABASE',
  PLUGIN_EXECUTION: 'PLUGIN_EXECUTION'
};

const ERROR_SEVERITIES = {
  INFO: 'INFO',
  WARN: 'WARN',
  ERROR: 'ERROR',
  CRITICAL: 'CRITICAL'
};

/**
 * Redacts credentials, Mongo URIs, and bearer tokens before logging or returning to clients.
 */
function sanitizeText(value) {
  let text = String(value == null ? '' : value);
  text = text.replace(/mongodb(?:\+srv)?:\/\/[^@\s]+@/gi, 'mongodb://[REDACTED]@');
  text = text.replace(/Bearer\s+[A-Za-z0-9._-]+/gi, 'Bearer [REDACTED]');
  text = text.replace(/(token|password|secret|apiKey)=([^&\s]+)/gi, '$1=[REDACTED]');
  return text.trim().slice(0, 400);
}

/**
 * Computes exponential backoff with bounded random jitter.
 */
function computeBackoffDelayMs(attempt, options = {}) {
  const baseMs = Number.isFinite(options.baseMs) ? options.baseMs : 2000;
  const maxMs = Number.isFinite(options.maxMs) ? options.maxMs : 30000;
  const jitterRatio = Number.isFinite(options.jitterRatio) ? options.jitterRatio : 0.25;
  const safeAttempt = Math.max(1, Number(attempt) || 1);
  const exp = Math.min(maxMs, baseMs * Math.pow(2, safeAttempt - 1));
  const spread = exp * Math.max(0, Math.min(0.5, jitterRatio));
  const jitter = (Math.random() * 2 - 1) * spread;
  return Math.max(500, Math.round(exp + jitter));
}

/**
 * Classifies arbitrary JS/Baileys/Mongoose/HTTP errors into normalized bridge errors.
 */
function classifyError(err, context = {}) {
  const rawMessage = typeof err === 'string'
    ? err
    : (err && (err.userMessage || err.message)) || 'Unexpected bridge error';
  const message = sanitizeText(rawMessage);
  const lower = message.toLowerCase();
  const statusCode = Number(
    (err && (err.statusCode || err.output?.statusCode || err.status)) || context.statusCode || 0
  );
  const errName = String((err && err.name) || '');
  const explicitCategory = context.category || (err && err.category) || null;
  const explicitCode = context.code || (err && err.code) || null;

  if (explicitCategory === ERROR_CATEGORIES.RATE_LIMIT || statusCode === 429 || lower.includes('rate limit') || lower.includes('cooldown') || lower.includes('too many') || lower.includes('daily safe send cap')) {
    return {
      category: ERROR_CATEGORIES.RATE_LIMIT,
      severity: ERROR_SEVERITIES.WARN,
      code: explicitCode || 'RATE_LIMITED',
      httpStatus: 429,
      message,
      userMessage: (err && err.userMessage) || message || 'Too many requests right now. Wait a moment before retrying.',
      retryable: true,
      retryAfterMs: Number((err && err.retryAfterMs) || context.retryAfterMs || 5000)
    };
  }

  if (
    explicitCategory === ERROR_CATEGORIES.DATABASE ||
    errName.includes('Mongo') ||
    errName.includes('Mongoose') ||
    lower.includes('mongodb') ||
    lower.includes('mongoose') ||
    lower.includes('session restore') ||
    lower.includes('session save')
  ) {
    return {
      category: ERROR_CATEGORIES.DATABASE,
      severity: context.severity || ERROR_SEVERITIES.ERROR,
      code: explicitCode || 'DB_ERROR',
      httpStatus: statusCode >= 400 ? statusCode : 503,
      message,
      userMessage: (err && err.userMessage) || 'Database storage had an issue; local auth cache remains active.',
      retryable: true,
      retryAfterMs: Number((err && err.retryAfterMs) || 3000)
    };
  }

  if (explicitCategory === ERROR_CATEGORIES.PLUGIN_EXECUTION || lower.includes('plugin')) {
    return {
      category: ERROR_CATEGORIES.PLUGIN_EXECUTION,
      severity: context.severity || ERROR_SEVERITIES.WARN,
      code: explicitCode || 'PLUGIN_FAILURE',
      httpStatus: 500,
      message,
      userMessage: (err && err.userMessage) || 'A companion command/plugin failed safely without crashing the session.',
      retryable: false,
      retryAfterMs: null
    };
  }

  if (
    explicitCategory === ERROR_CATEGORIES.PAIRING_AUTH ||
    statusCode === 401 ||
    statusCode === 403 ||
    statusCode === 409 ||
    lower.includes('pairing') ||
    lower.includes('logged out') ||
    lower.includes('unauthorized') ||
    lower.includes('bearer token') ||
    lower.includes('phone number')
  ) {
    const isLoggedOut = statusCode === 401 && lower.includes('logged');
    const isUnauthorizedToken = statusCode === 401 && !isLoggedOut;
    const isConflict = statusCode === 409 || explicitCode === 'PAIR_IN_PROGRESS';
    const isInvalidPhone = statusCode === 400 || explicitCode === 'INVALID_PHONE_NUMBER';

    return {
      category: ERROR_CATEGORIES.PAIRING_AUTH,
      severity: isLoggedOut ? ERROR_SEVERITIES.CRITICAL : ERROR_SEVERITIES.WARN,
      code: explicitCode || (
        isLoggedOut ? 'SESSION_LOGGED_OUT'
          : isUnauthorizedToken ? 'UNAUTHORIZED_TOKEN'
            : isConflict ? 'PAIR_IN_PROGRESS'
              : isInvalidPhone ? 'INVALID_PHONE_NUMBER'
                : 'PAIRING_FAILED'
      ),
      httpStatus: statusCode >= 400 ? statusCode : (isConflict ? 409 : isInvalidPhone ? 400 : 401),
      message,
      userMessage: (err && err.userMessage) || (
        isLoggedOut
          ? 'WhatsApp device was logged out. Stale session was cleared — generate a fresh Pairing Code.'
          : isUnauthorizedToken
            ? 'Invalid Bridge Bearer Token. Check token settings and try again.'
            : isConflict
              ? 'A pairing code request is already running for this number. Please wait a few seconds.'
              : message
      ),
      retryable: !isUnauthorizedToken && !isInvalidPhone,
      retryAfterMs: isConflict ? 3500 : (isLoggedOut ? 1000 : null)
    };
  }

  if (
    explicitCategory === ERROR_CATEGORIES.NETWORK ||
    statusCode === 408 ||
    statusCode === 502 ||
    statusCode === 503 ||
    statusCode === 504 ||
    statusCode === 515 ||
    lower.includes('econn') ||
    lower.includes('etimedout') ||
    lower.includes('enotfound') ||
    lower.includes('timeout') ||
    lower.includes('socket') ||
    lower.includes('disconnect') ||
    lower.includes('stream') ||
    lower.includes('connection')
  ) {
    return {
      category: ERROR_CATEGORIES.NETWORK,
      severity: statusCode === 515 ? ERROR_SEVERITIES.INFO : ERROR_SEVERITIES.WARN,
      code: explicitCode || (lower.includes('timeout') ? 'REQUEST_TIMEOUT' : 'NETWORK_DISCONNECT'),
      httpStatus: statusCode >= 400 ? statusCode : 503,
      message,
      userMessage: (err && err.userMessage) || 'WhatsApp socket or network interrupted. Automatic reconnect is active.',
      retryable: true,
      retryAfterMs: Number((err && err.retryAfterMs) || 3000)
    };
  }

  return {
    category: explicitCategory || ERROR_CATEGORIES.NETWORK,
    severity: context.severity || ERROR_SEVERITIES.ERROR,
    code: explicitCode || 'INTERNAL_BRIDGE_ERROR',
    httpStatus: statusCode >= 400 ? statusCode : 500,
    message,
    userMessage: (err && err.userMessage) || message || 'Bridge action failed.',
    retryable: statusCode >= 500,
    retryAfterMs: statusCode >= 500 ? 3000 : null
  };
}

/**
 * Structured logger + ring buffer with time-window deduplication so repeated disconnects do not flood logs.
 */
class ErrorTracker {
  constructor(options = {}) {
    this.dedupWindowMs = Number.isFinite(options.dedupWindowMs) ? options.dedupWindowMs : 15000;
    this.maxEntries = Number.isFinite(options.maxEntries) ? options.maxEntries : 50;
    this.logger = options.logger || null;
    this.entries = [];
  }

  record(err, context = {}) {
    const classified = classifyError(err, context);
    const sessionId = String(context.sessionId || 'default');
    const now = Date.now();
    const sig = `${sessionId}:${classified.category}:${classified.code}:${classified.message}`;

    const existing = this.entries.find(
      (item) => item.signature === sig && (now - item.lastSeenAt) <= this.dedupWindowMs
    );

    if (existing) {
      existing.count += 1;
      existing.lastSeenAt = now;
      existing.timestamp = new Date(now).toISOString();
      return this._toPublicEntry(existing);
    }

    const entry = {
      signature: sig,
      timestamp: new Date(now).toISOString(),
      createdAt: now,
      lastSeenAt: now,
      sessionId,
      category: classified.category,
      severity: classified.severity,
      code: classified.code,
      httpStatus: classified.httpStatus,
      message: classified.message,
      userMessage: classified.userMessage,
      retryable: classified.retryable,
      retryAfterMs: classified.retryAfterMs,
      count: 1
    };

    this.entries.unshift(entry);
    if (this.entries.length > this.maxEntries) {
      this.entries.length = this.maxEntries;
    }

    if (this.logger) {
      const logLine = `[${entry.timestamp}] [${entry.severity}] [${entry.category}/${entry.code}] (session=${entry.sessionId}) ${entry.message}`;
      if (entry.severity === ERROR_SEVERITIES.CRITICAL || entry.severity === ERROR_SEVERITIES.ERROR) {
        this.logger.error(logLine);
      } else {
        this.logger.warn(logLine);
      }
    }

    return this._toPublicEntry(entry);
  }

  _toPublicEntry(entry) {
    return {
      timestamp: entry.timestamp,
      createdAt: entry.createdAt,
      lastSeenAt: entry.lastSeenAt,
      sessionId: entry.sessionId,
      category: entry.category,
      severity: entry.severity,
      code: entry.code,
      httpStatus: entry.httpStatus,
      message: entry.message,
      userMessage: entry.userMessage,
      retryable: entry.retryable,
      retryAfterMs: entry.retryAfterMs,
      count: entry.count
    };
  }

  getRecent(limit = 20) {
    return this.entries.slice(0, Math.max(1, limit)).map((e) => this._toPublicEntry(e));
  }

  getLatest() {
    return this.entries.length > 0 ? this._toPublicEntry(this.entries[0]) : null;
  }

  clear() {
    this.entries = [];
  }
}

/**
 * Per-number / per-session pairing lock manager preventing race conditions.
 */
class PairingLockManager {
  constructor() {
    this.activeLocks = new Map();
  }

  isLocked(key) {
    return this.activeLocks.has(String(key));
  }

  acquire(key) {
    const cleanKey = String(key);
    if (this.activeLocks.has(cleanKey)) {
      const err = new Error(`Pairing request already in progress for ${cleanKey}.`);
      err.statusCode = 409;
      err.category = ERROR_CATEGORIES.PAIRING_AUTH;
      err.code = 'PAIR_IN_PROGRESS';
      err.retryAfterMs = 3500;
      throw err;
    }
    this.activeLocks.set(cleanKey, Date.now());
    let released = false;
    return () => {
      if (!released) {
        released = true;
        this.activeLocks.delete(cleanKey);
      }
    };
  }
}

/**
 * Ensures an Express response object is resolved at most once, even under timeouts or async races.
 */
function createSingleResponder(res, timeoutMs = 22000, onTimeout = null) {
  let settled = false;
  const timer = setTimeout(() => {
    if (settled) return;
    settled = true;
    if (typeof onTimeout === 'function') {
      try {
        onTimeout();
      } catch (_) {}
    }
    if (!res.headersSent) {
      res.status(504).json({
        ok: false,
        error: 'Bridge request timed out before WhatsApp responded.',
        userMessage: 'Pairing timed out. Check your connection and tap Retry.',
        errorCode: 'REQUEST_TIMEOUT',
        category: ERROR_CATEGORIES.NETWORK,
        severity: ERROR_SEVERITIES.WARN,
        retryable: true,
        retryAfterMs: 3000
      });
    }
  }, timeoutMs);

  return {
    isSettled: () => settled,
    sendJson: (status, payload) => {
      if (settled) return false;
      settled = true;
      clearTimeout(timer);
      if (!res.headersSent) {
        res.status(status).json(payload);
      }
      return true;
    },
    sendError: (entry) => {
      if (settled) return false;
      settled = true;
      clearTimeout(timer);
      if (!res.headersSent) {
        res.status(entry.httpStatus || 500).json({
          ok: false,
          error: entry.userMessage || entry.message,
          userMessage: entry.userMessage || entry.message,
          technicalMessage: entry.message,
          errorCode: entry.code,
          category: entry.category,
          severity: entry.severity,
          retryable: Boolean(entry.retryable),
          retryAfterMs: entry.retryAfterMs ?? null
        });
      }
      return true;
    },
    dispose: () => {
      clearTimeout(timer);
    }
  };
}

module.exports = {
  ERROR_CATEGORIES,
  ERROR_SEVERITIES,
  sanitizeText,
  computeBackoffDelayMs,
  classifyError,
  ErrorTracker,
  PairingLockManager,
  createSingleResponder
};
