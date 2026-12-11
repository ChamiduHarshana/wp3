'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');

const {
  ERROR_CATEGORIES,
  ERROR_SEVERITIES,
  sanitizeText,
  computeBackoffDelayMs,
  classifyError,
  ErrorTracker,
  PairingLockManager,
  createSingleResponder
} = require('../src/errorSystem');

test('sanitizeText redacts mongodb URIs and bearer tokens', () => {
  const dirty = 'Failed connecting mongodb+srv://admin:supersecret@cluster.mongodb.net/wa with Bearer tok_12345';
  const clean = sanitizeText(dirty);
  assert.equal(clean.includes('supersecret'), false);
  assert.equal(clean.includes('tok_12345'), false);
  assert.match(clean, /\[REDACTED\]/);
});

test('classifyError categorizes rate limit, database, auth, and network errors accurately', () => {
  const rateErr = classifyError(new Error('Rate-limit cooldown active'), { statusCode: 429 });
  assert.equal(rateErr.category, ERROR_CATEGORIES.RATE_LIMIT);
  assert.equal(rateErr.severity, ERROR_SEVERITIES.WARN);
  assert.equal(rateErr.retryable, true);

  const dbErr = classifyError({ name: 'MongooseServerSelectionError', message: 'MongoDB timeout' });
  assert.equal(dbErr.category, ERROR_CATEGORIES.DATABASE);
  assert.equal(dbErr.httpStatus, 503);

  const authErr = classifyError(new Error('Unauthorized: invalid Bearer token'), { statusCode: 401 });
  assert.equal(authErr.category, ERROR_CATEGORIES.PAIRING_AUTH);
  assert.equal(authErr.code, 'UNAUTHORIZED_TOKEN');
  assert.equal(authErr.retryable, false);

  const netErr = classifyError(new Error('ECONNRESET socket hang up'));
  assert.equal(netErr.category, ERROR_CATEGORIES.NETWORK);
  assert.equal(netErr.retryable, true);
});

test('ErrorTracker deduplicates identical errors inside window and caps ring buffer', () => {
  const tracker = new ErrorTracker({ dedupWindowMs: 10000, maxEntries: 3 });

  const first = tracker.record(new Error('Socket closed ECONNRESET'), { sessionId: 's1' });
  const second = tracker.record(new Error('Socket closed ECONNRESET'), { sessionId: 's1' });

  assert.equal(first.count, 1);
  assert.equal(second.count, 2);
  assert.equal(tracker.getRecent().length, 1);

  tracker.record(new Error('Plugin failed A'), { category: ERROR_CATEGORIES.PLUGIN_EXECUTION });
  tracker.record(new Error('DB failed B'), { category: ERROR_CATEGORIES.DATABASE });
  tracker.record(new Error('Rate limit C'), { statusCode: 429 });

  assert.equal(tracker.getRecent().length, 3);
  assert.equal(tracker.getLatest().category, ERROR_CATEGORIES.RATE_LIMIT);
});

test('PairingLockManager prevents concurrent pairing races and releases cleanly', () => {
  const locks = new PairingLockManager();
  const release = locks.acquire('phone:94771234567');
  assert.equal(locks.isLocked('phone:94771234567'), true);

  assert.throws(
    () => locks.acquire('phone:94771234567'),
    (err) => err.code === 'PAIR_IN_PROGRESS' && err.statusCode === 409
  );

  release();
  assert.equal(locks.isLocked('phone:94771234567'), false);
});

test('computeBackoffDelayMs scales with attempt number and stays bounded', () => {
  const d1 = computeBackoffDelayMs(1, { baseMs: 2000, maxMs: 20000, jitterRatio: 0 });
  const d3 = computeBackoffDelayMs(3, { baseMs: 2000, maxMs: 20000, jitterRatio: 0 });
  const d9 = computeBackoffDelayMs(9, { baseMs: 2000, maxMs: 20000, jitterRatio: 0 });

  assert.equal(d1, 2000);
  assert.equal(d3, 8000);
  assert.equal(d9, 20000);
});

test('createSingleResponder sends exactly one HTTP response even when called twice', () => {
  let sendCount = 0;
  let lastStatus = null;
  const fakeRes = {
    headersSent: false,
    status(code) {
      lastStatus = code;
      return this;
    },
    json() {
      sendCount += 1;
      this.headersSent = true;
    }
  };

  const responder = createSingleResponder(fakeRes, 5000);
  assert.equal(responder.sendJson(200, { ok: true }), true);
  assert.equal(responder.sendJson(500, { ok: false }), false);
  assert.equal(sendCount, 1);
  assert.equal(lastStatus, 200);
  responder.dispose();
});

test('bot_commands cleanTrackingUrls strips utm/fbclid params cleanly', () => {
  const { cleanTrackingUrls, getTimeGreetingPrefix } = require('../plugins/bot_commands');
  const cleaned = cleanTrackingUrls('Check https://shop.example.com/item?id=7&utm_source=wa&fbclid=xyz123');
  assert.equal(cleaned, 'Check https://shop.example.com/item?id=7');

  assert.equal(getTimeGreetingPrefix(new Date('2026-01-01T09:00:00')), 'Good morning!');
  assert.equal(getTimeGreetingPrefix(new Date('2026-01-01T14:00:00')), 'Good afternoon!');
  assert.equal(getTimeGreetingPrefix(new Date('2026-01-01T20:00:00')), 'Good evening!');
});

test('ping_helper respects dynamic commandPrefix and masterEnabled flag', async () => {
  const pingPlugin = require('../plugins/ping_helper');
  const sent = [];
  const fakeSock = {
    async sendMessage(jid, payload) {
      sent.push({ jid, payload });
    }
  };

  await pingPlugin.handler({
    sock: fakeSock,
    msg: { key: { id: 'm1' } },
    from: '94771234567@s.whatsapp.net',
    text: '!ping',
    botConfig: { masterEnabled: true, commandPrefix: '!' }
  });
  assert.equal(sent.length, 1);
  assert.match(sent[0].payload.text, /prefix: !/);

  await pingPlugin.handler({
    sock: fakeSock,
    msg: { key: { id: 'm2' } },
    from: '94771234567@s.whatsapp.net',
    text: '!ping',
    botConfig: { masterEnabled: false, commandPrefix: '!' }
  });
  assert.equal(sent.length, 1);
});

test('bot_commands handles !vo failure gracefully and supports !greet', async () => {
  const botSuite = require('../plugins/bot_commands');
  const sent = [];
  const fakeSock = {
    async sendMessage(jid, payload) {
      sent.push({ jid, payload });
    }
  };
  const cfg = {
    masterEnabled: true,
    commandPrefix: '!',
    timeGreetingsEnabled: true,
    antiLinkGuardEnabled: false,
    afkEnabled: false
  };

  await botSuite.handler({
    sock: fakeSock,
    msg: { key: { id: 'm3', fromMe: true } },
    from: '94771234567@s.whatsapp.net',
    isOwner: true,
    text: '!greet',
    botConfig: cfg,
    botLog: () => {}
  });
  assert.equal(sent.length, 1);
  assert.match(sent[0].payload.text, /WA Toolkit session is active/);

  await botSuite.handler({
    sock: fakeSock,
    msg: {
      key: { id: 'm4', fromMe: true },
      message: { extendedTextMessage: { contextInfo: { quotedMessage: { conversation: 'plain text' } } } }
    },
    from: '94771234567@s.whatsapp.net',
    isOwner: true,
    text: '!vo',
    botConfig: cfg,
    botLog: () => {},
    extractViewOnceFn: async () => {
      throw new Error('Target message is not a View-Once media message.');
    }
  });
  assert.equal(sent.length, 2);
  assert.match(sent[1].payload.text, /not a View-Once media message/);
});
