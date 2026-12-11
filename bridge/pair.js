'use strict';

const express = require('express');
const fs = require('fs');
const path = require('path');
const pino = require('pino');
const qrcode = require('qrcode-terminal');
const {
  default: makeWASocket,
  Browsers,
  DisconnectReason,
  downloadContentFromMessage,
  fetchLatestBaileysVersion,
  makeCacheableSignalKeyStore,
  useMultiFileAuthState
} = require('@whiskeysockets/baileys');

const {
  ERROR_CATEGORIES,
  ERROR_SEVERITIES,
  computeBackoffDelayMs,
  ErrorTracker,
  PairingLockManager,
  createSingleResponder
} = require('./src/errorSystem');

function loadLocalEnvFile(envPath) {
  try {
    if (!fs.existsSync(envPath)) return;
    const raw = fs.readFileSync(envPath, 'utf8');
    for (const line of raw.split(/\r?\n/)) {
      const trimmed = line.trim();
      if (!trimmed || trimmed.startsWith('#')) continue;
      const eqIdx = trimmed.indexOf('=');
      if (eqIdx <= 0) continue;
      const key = trimmed.slice(0, eqIdx).trim();
      let val = trimmed.slice(eqIdx + 1).trim();
      if ((val.startsWith('"') && val.endsWith('"')) || (val.startsWith("'") && val.endsWith("'"))) {
        val = val.slice(1, -1);
      }
      if (process.env[key] === undefined) {
        process.env[key] = val;
      }
    }
  } catch (_) {
    // Non-fatal env loader
  }
}

loadLocalEnvFile(path.join(__dirname, '.env'));

const PORT = Number(process.env.PORT || 3000);
const BRIDGE_TOKEN = String(process.env.BRIDGE_TOKEN || 'change-me-wa-toolkit-token').trim();
const MONGODB_URI = String(process.env.MONGODB_URI || '').trim();
const OWNER_JID = String(process.env.OWNER_JID || '').trim();
const DAILY_SEND_CAP = Math.max(1, Number(process.env.DAILY_SEND_CAP || 40));
const MIN_SEND_DELAY_MS = Math.max(1000, Number(process.env.MIN_SEND_DELAY_MS || 4000));
const PAIR_TIMEOUT_MS = Math.max(8000, Number(process.env.PAIR_TIMEOUT_MS || 22000));
const MAX_RECONNECT_ATTEMPTS = Math.max(1, Number(process.env.MAX_RECONNECT_ATTEMPTS || 6));
const SESSION_KEEPALIVE_MS = Math.max(10000, Number(process.env.SESSION_KEEPALIVE_MS || 25000));
const SESSION_SAVE_DEBOUNCE_MS = Math.max(500, Number(process.env.SESSION_SAVE_DEBOUNCE_MS || 2500));
const ERROR_DEDUP_WINDOW_MS = Math.max(2000, Number(process.env.ERROR_DEDUP_WINDOW_MS || 15000));

const AUTH_BASE_DIR = path.join(__dirname, 'auth_info');
const PLUGINS_DIR = path.join(__dirname, 'plugins');
const VAULT_CACHE_DIR = path.join(__dirname, 'wa_toolkit_vault');
const DEFAULT_SESSION_ID = 'default';

const logger = pino({ level: process.env.LOG_LEVEL || 'info' });
const errorTracker = new ErrorTracker({
  dedupWindowMs: ERROR_DEDUP_WINDOW_MS,
  maxEntries: 50,
  logger
});
const pairingLocks = new PairingLockManager();

// Active session runtime registries
const activeSessions = new Map(); // sessionId -> socket
const keepAliveTimers = new Map(); // sessionId -> interval handle
const reconnectTimers = new Map(); // sessionId -> timeout handle
const sessionSaveTimers = new Map(); // sessionId -> debounced save timeout
const messageStore = new Map(); // messageId -> cached message metadata
const MAX_CACHED_MESSAGES = 400;
const sseClients = new Set();

let dbStatus = MONGODB_URI ? 'connecting' : 'disabled'; // 'disabled' | 'connecting' | 'connected' | 'disconnected' | 'error'
let mongooseInstance = null;
let SessionModel = null;

let isSocketConnected = false;
let connectionState = 'connecting'; // 'connecting' | 'open' | 'reconnecting' | 'logged_out'
let lastPairingCode = null;
let lastConnectedAt = null;
let lastHeartbeatAt = Date.now();
let reconnectAttempts = 0;
let lastDisconnectReason = null;
let lastSendTimestamp = 0;
let dailySendDate = new Date().toISOString().slice(0, 10);
let dailySendCount = 0;
let readyForPairingWaiters = [];
let loadedPlugins = [];

const botLogs = [];
const MAX_BOT_LOGS = 60;
const clippedNotes = [];

let botConfig = {
  masterEnabled: true,
  commandPrefix: '.',
  afkEnabled: false,
  afkMessage: "Hi! I'm away/studying right now and will respond shortly.",
  timeGreetingsEnabled: true,
  welcomeGroupEnabled: false,
  welcomeMessage: 'Welcome to the group!',
  goodbyeMessage: 'Goodbye!',
  antiLinkGuardEnabled: false,
  guardWarnReply: true,
  guardWarnMessage: 'Links or restricted words are guarded here.',
  forbiddenWords: [],
  autoVaultHookEnabled: true
};

function appendBotLog(tag, detail) {
  const item = {
    timestamp: new Date().toISOString(),
    tag: String(tag || 'BOT'),
    detail: String(detail || '').slice(0, 240)
  };
  botLogs.unshift(item);
  if (botLogs.length > MAX_BOT_LOGS) botLogs.length = MAX_BOT_LOGS;
  broadcastEvent('bot_log', item);
}

function buildDailyDigestText() {
  const all = Array.from(messageStore.values());
  const deletedCount = all.filter((m) => m.isDeleted).length;
  const editedCount = all.filter((m) => m.isEdited).length;
  const voCount = all.filter((m) => m.isViewOnce).length;
  return [
    '*WA Toolkit Daily Digest*',
    `• Cached Messages: ${all.length}`,
    `• View-Once Captured: ${voCount}`,
    `• Deleted Tracked: ${deletedCount}`,
    `• Edits Tracked: ${editedCount}`,
    `• Clipped Notes: ${clippedNotes.length}`
  ].join('\n');
}

function getAuthDir(sessionId = DEFAULT_SESSION_ID) {
  const safeId = String(sessionId || DEFAULT_SESSION_ID).replace(/[^a-zA-Z0-9_-]/g, '_');
  return safeId === DEFAULT_SESSION_ID ? AUTH_BASE_DIR : path.join(AUTH_BASE_DIR, safeId);
}

function broadcastEvent(eventName, payload) {
  const frame = `event: ${eventName}\ndata: ${JSON.stringify(payload)}\n\n`;
  for (const res of sseClients) {
    try {
      res.write(frame);
    } catch (_) {
      sseClients.delete(res);
    }
  }
}

function recordBridgeError(err, context = {}) {
  const entry = errorTracker.record(err, context);
  broadcastEvent('error_event', entry);
  return entry;
}

function notifyPairingReady() {
  while (readyForPairingWaiters.length > 0) {
    const resolve = readyForPairingWaiters.shift();
    resolve();
  }
}

function waitForSocketHandshake(sessionId = DEFAULT_SESSION_ID, timeoutMs = 6000) {
  const sock = activeSessions.get(sessionId);
  if (sock && (connectionState === 'connecting' || isSocketConnected)) {
    return Promise.resolve();
  }
  return new Promise((resolve) => {
    const timer = setTimeout(() => {
      readyForPairingWaiters = readyForPairingWaiters.filter((fn) => fn !== done);
      resolve();
    }, timeoutMs);
    const done = () => {
      clearTimeout(timer);
      resolve();
    };
    readyForPairingWaiters.push(done);
  });
}

async function initMongoSessionStore() {
  if (!MONGODB_URI) {
    dbStatus = 'disabled';
    return null;
  }

  try {
    mongooseInstance = require('mongoose');
  } catch (err) {
    dbStatus = 'error';
    recordBridgeError(err, {
      category: ERROR_CATEGORIES.DATABASE,
      code: 'MONGOOSE_MISSING',
      severity: ERROR_SEVERITIES.WARN,
      userMessage: 'Mongoose is not installed; using local file auth storage instead.'
    });
    return null;
  }

  try {
    await mongooseInstance.connect(MONGODB_URI, {
      serverSelectionTimeoutMS: 6000,
      connectTimeoutMS: 6000
    });

    const sessionSchema = new mongooseInstance.Schema({
      sessionId: { type: String, required: true, unique: true, index: true },
      credsJson: { type: String, default: '{}' },
      updatedAt: { type: Date, default: Date.now }
    });
    SessionModel =
      mongooseInstance.models.Session || mongooseInstance.model('Session', sessionSchema);
    dbStatus = 'connected';

    mongooseInstance.connection.on('disconnected', () => {
      dbStatus = 'disconnected';
      recordBridgeError(new Error('MongoDB connection disconnected'), {
        category: ERROR_CATEGORIES.DATABASE,
        code: 'DB_DISCONNECTED',
        severity: ERROR_SEVERITIES.WARN
      });
    });

    mongooseInstance.connection.on('reconnected', () => {
      dbStatus = 'connected';
    });

    return SessionModel;
  } catch (err) {
    dbStatus = 'error';
    recordBridgeError(err, {
      category: ERROR_CATEGORIES.DATABASE,
      code: 'DB_CONNECT_FAILED',
      severity: ERROR_SEVERITIES.ERROR,
      userMessage: 'MongoDB unreachable; running with local file auth cache.'
    });
    return null;
  }
}

async function restoreSessionFromDb(sessionId = DEFAULT_SESSION_ID) {
  if (!SessionModel || dbStatus !== 'connected') return false;
  try {
    const doc = await SessionModel.findOne({ sessionId }).lean();
    if (!doc || !doc.credsJson) return false;
    const authDir = getAuthDir(sessionId);
    const credsPath = path.join(authDir, 'creds.json');
    if (!fs.existsSync(credsPath)) {
      fs.mkdirSync(authDir, { recursive: true });
      fs.writeFileSync(credsPath, doc.credsJson, 'utf8');
      return true;
    }
    return false;
  } catch (err) {
    recordBridgeError(err, {
      category: ERROR_CATEGORIES.DATABASE,
      code: 'DB_SESSION_RESTORE_FAILED',
      sessionId
    });
    return false;
  }
}

function scheduleDebouncedSessionSave(sessionId = DEFAULT_SESSION_ID) {
  if (!SessionModel || dbStatus !== 'connected') return;
  if (sessionSaveTimers.has(sessionId)) {
    clearTimeout(sessionSaveTimers.get(sessionId));
  }
  const timer = setTimeout(async () => {
    sessionSaveTimers.delete(sessionId);
    try {
      const credsPath = path.join(getAuthDir(sessionId), 'creds.json');
      if (!fs.existsSync(credsPath)) return;
      const credsJson = fs.readFileSync(credsPath, 'utf8');
      await SessionModel.findOneAndUpdate(
        { sessionId },
        { sessionId, credsJson, updatedAt: new Date() },
        { upsert: true, new: true }
      );
    } catch (err) {
      recordBridgeError(err, {
        category: ERROR_CATEGORIES.DATABASE,
        code: 'DB_SESSION_SAVE_FAILED',
        sessionId
      });
    }
  }, SESSION_SAVE_DEBOUNCE_MS);
  sessionSaveTimers.set(sessionId, timer);
}

function loadPlugins() {
  loadedPlugins = [];
  try {
    if (!fs.existsSync(PLUGINS_DIR)) {
      return loadedPlugins;
    }
    const files = fs.readdirSync(PLUGINS_DIR).filter((f) => f.endsWith('.js'));
    for (const file of files) {
      const fullPath = path.join(PLUGINS_DIR, file);
      try {
        delete require.cache[require.resolve(fullPath)];
        const mod = require(fullPath);
        if (mod && typeof mod.handler === 'function') {
          loadedPlugins.push({
            name: mod.name || file,
            on: mod.on || 'body',
            jid: mod.jid || null,
            ownerOnly: Boolean(mod.ownerOnly),
            handler: mod.handler
          });
        }
      } catch (pluginLoadErr) {
        recordBridgeError(pluginLoadErr, {
          category: ERROR_CATEGORIES.PLUGIN_EXECUTION,
          code: 'PLUGIN_LOAD_FAILED',
          userMessage: `Failed loading plugin ${file}`
        });
      }
    }
  } catch (err) {
    recordBridgeError(err, {
      category: ERROR_CATEGORIES.PLUGIN_EXECUTION,
      code: 'PLUGIN_SCAN_FAILED'
    });
  }
  return loadedPlugins;
}

function resolveDispatchEventTypes(msg) {
  const m = msg?.message?.ephemeralMessage?.message || msg?.message;
  if (!m) return ['body'];
  const types = new Set(['body']);
  if (m.conversation || m.extendedTextMessage?.text) types.add('text');
  if (m.imageMessage) {
    types.add('image');
    types.add('photo');
  }
  if (m.stickerMessage) types.add('sticker');
  return Array.from(types);
}

async function dispatchPlugins({ sock, msg, text, sessionId }) {
  if (!loadedPlugins.length) return;
  const from = msg?.key?.remoteJid || '';
  const senderJid = msg?.key?.participant || from;
  const isOwner = Boolean(
    msg?.key?.fromMe ||
      (OWNER_JID && (senderJid === OWNER_JID || from === OWNER_JID))
  );
  const matchedTypes = resolveDispatchEventTypes(msg);

  for (const plugin of loadedPlugins) {
    if (!matchedTypes.includes(plugin.on) && plugin.on !== 'body') continue;
    if (plugin.jid && plugin.jid !== from && plugin.jid !== senderJid) continue;
    if (plugin.ownerOnly && !isOwner) continue;

    try {
      await plugin.handler({
        sock,
        msg,
        from,
        senderJid,
        isOwner,
        text,
        ev: sock.ev,
        botConfig,
        botLog: appendBotLog,
        extractViewOnceFn: extractViewOnceFromMessage,
        saveNoteFn: (author, body) => {
          clippedNotes.unshift({ author, body, createdAt: Date.now() });
          if (clippedNotes.length > 100) clippedNotes.length = 100;
        },
        buildDigestFn: buildDailyDigestText,
        safeSendFn: async (jid, replyText) => {
          const now = Date.now();
          rollDailySendCounter();
          if (dailySendCount >= DAILY_SEND_CAP || (now - lastSendTimestamp) < MIN_SEND_DELAY_MS) {
            return false;
          }
          await sock.sendMessage(jid, { text: replyText });
          lastSendTimestamp = Date.now();
          dailySendCount += 1;
          return true;
        }
      });
    } catch (err) {
      recordBridgeError(err, {
        category: ERROR_CATEGORIES.PLUGIN_EXECUTION,
        code: 'PLUGIN_RUNTIME_ERROR',
        sessionId,
        userMessage: `Plugin "${plugin.name}" threw an error but the bridge stayed online.`
      });
    }
  }
}

function startKeepAliveTimer(sessionId = DEFAULT_SESSION_ID, sock) {
  if (keepAliveTimers.has(sessionId)) {
    clearInterval(keepAliveTimers.get(sessionId));
    keepAliveTimers.delete(sessionId);
  }
  const timer = setInterval(async () => {
    lastHeartbeatAt = Date.now();
    try {
      if (isSocketConnected && sock && typeof sock.sendPresenceUpdate === 'function') {
        await sock.sendPresenceUpdate('available').catch(() => {});
      }
    } catch (err) {
      recordBridgeError(err, {
        category: ERROR_CATEGORIES.NETWORK,
        code: 'KEEPALIVE_WARN',
        severity: ERROR_SEVERITIES.WARN,
        sessionId
      });
    }
  }, SESSION_KEEPALIVE_MS);
  keepAliveTimers.set(sessionId, timer);
}

async function cleanupSession(
  sessionId = DEFAULT_SESSION_ID,
  options = { deleteAuthFiles: false, deleteDbSession: false }
) {
  if (keepAliveTimers.has(sessionId)) {
    clearInterval(keepAliveTimers.get(sessionId));
    keepAliveTimers.delete(sessionId);
  }
  if (reconnectTimers.has(sessionId)) {
    clearTimeout(reconnectTimers.get(sessionId));
    reconnectTimers.delete(sessionId);
  }
  if (sessionSaveTimers.has(sessionId)) {
    clearTimeout(sessionSaveTimers.get(sessionId));
    sessionSaveTimers.delete(sessionId);
  }

  const sock = activeSessions.get(sessionId);
  if (sock) {
    try {
      sock.ev?.removeAllListeners?.();
      sock.end?.(undefined);
    } catch (_) {}
    activeSessions.delete(sessionId);
  }

  if (options.deleteAuthFiles) {
    try {
      fs.rmSync(getAuthDir(sessionId), { recursive: true, force: true });
    } catch (err) {
      recordBridgeError(err, {
        category: ERROR_CATEGORIES.PAIRING_AUTH,
        code: 'AUTH_CLEANUP_FAILED',
        sessionId
      });
    }
  }

  if (options.deleteDbSession && SessionModel && dbStatus === 'connected') {
    try {
      await SessionModel.deleteOne({ sessionId });
    } catch (err) {
      recordBridgeError(err, {
        category: ERROR_CATEGORIES.DATABASE,
        code: 'DB_SESSION_DELETE_FAILED',
        sessionId
      });
    }
  }

  isSocketConnected = false;
}

function extractTextFromWAMessage(rawMessage) {
  const m = rawMessage?.message?.ephemeralMessage?.message || rawMessage?.message || rawMessage;
  if (!m || typeof m !== 'object') return '';
  return (
    m.conversation ||
    m.extendedTextMessage?.text ||
    m.imageMessage?.caption ||
    m.videoMessage?.caption ||
    m.documentMessage?.caption ||
    m.editedMessage?.message?.protocolMessage?.editedMessage?.conversation ||
    m.editedMessage?.message?.protocolMessage?.editedMessage?.extendedTextMessage?.text ||
    ''
  );
}

function detectMediaType(rawMessage) {
  const m = rawMessage?.message?.ephemeralMessage?.message || rawMessage?.message;
  const unwrappedVo =
    m?.viewOnceMessageV2?.message ||
    m?.viewOnceMessageV2Extension?.message ||
    m?.viewOnceMessage?.message;

  if (unwrappedVo?.imageMessage) return 'image';
  if (unwrappedVo?.videoMessage) return 'video';
  if (unwrappedVo?.audioMessage) return 'audio';
  if (m?.imageMessage) return 'image';
  if (m?.videoMessage) return 'video';
  if (m?.audioMessage) return 'audio';
  if (m?.documentMessage || m?.documentWithCaptionMessage) return 'document';
  return 'text';
}

function extractUrls(text) {
  if (!text) return [];
  const matches = String(text).match(/https?:\/\/[^\s<>"{}|\\^`[\]]+/gi);
  return matches ? Array.from(new Set(matches)) : [];
}

/**
 * Unwraps ephemeral / viewOnce wrappers and downloads the decrypted media buffer
 * using Baileys downloadContentFromMessage.
 */
async function extractViewOnceFromMessage(rawMessage) {
  if (!rawMessage || typeof rawMessage !== 'object') {
    const err = new Error('Message object is required.');
    err.statusCode = 400;
    err.code = 'INVALID_VIEW_ONCE_INPUT';
    throw err;
  }

  let content = rawMessage.message || rawMessage;
  if (content.ephemeralMessage?.message) {
    content = content.ephemeralMessage.message;
  }

  const viewOnceContainer =
    content.viewOnceMessageV2?.message ||
    content.viewOnceMessageV2Extension?.message ||
    content.viewOnceMessage?.message;

  const quotedContainer =
    content.extendedTextMessage?.contextInfo?.quotedMessage?.viewOnceMessageV2?.message ||
    content.extendedTextMessage?.contextInfo?.quotedMessage?.viewOnceMessageV2Extension?.message ||
    content.extendedTextMessage?.contextInfo?.quotedMessage?.viewOnceMessage?.message;

  const target = viewOnceContainer || quotedContainer;
  if (!target) {
    const err = new Error('Target message is not a View-Once media message.');
    err.statusCode = 422;
    err.code = 'NOT_VIEW_ONCE_MEDIA';
    throw err;
  }

  let mediaType;
  let mediaNode;
  let defaultMime;

  if (target.imageMessage) {
    mediaType = 'image';
    mediaNode = target.imageMessage;
    defaultMime = 'image/jpeg';
  } else if (target.videoMessage) {
    mediaType = 'video';
    mediaNode = target.videoMessage;
    defaultMime = 'video/mp4';
  } else if (target.audioMessage) {
    mediaType = 'audio';
    mediaNode = target.audioMessage;
    defaultMime = 'audio/ogg; codecs=opus';
  } else {
    const err = new Error('View-Once container does not contain image, video, or audio media.');
    err.statusCode = 422;
    err.code = 'UNSUPPORTED_VIEW_ONCE_MEDIA';
    throw err;
  }

  const stream = await downloadContentFromMessage(mediaNode, mediaType);
  const chunks = [];
  for await (const chunk of stream) {
    chunks.push(chunk);
  }

  const buffer = Buffer.concat(chunks);
  if (!buffer.length) {
    const err = new Error('Downloaded View-Once media buffer was empty.');
    err.statusCode = 502;
    err.code = 'VIEW_ONCE_EMPTY';
    throw err;
  }

  return {
    buffer,
    mediaType,
    mimetype: mediaNode.mimetype || defaultMime,
    caption: mediaNode.caption || ''
  };
}

const extractViewOnceBuffer = extractViewOnceFromMessage;

function isViewOnceMessage(msg) {
  const m = msg?.message?.ephemeralMessage?.message || msg?.message;
  return Boolean(
    m?.viewOnceMessageV2?.message ||
    m?.viewOnceMessageV2Extension?.message ||
    m?.viewOnceMessage?.message
  );
}

function extensionForVaultMime(mediaType, mimetype) {
  const lower = String(mimetype || '').toLowerCase();
  if (lower.includes('png')) return 'png';
  if (lower.includes('webp')) return 'webp';
  if (lower.includes('mp4')) return 'mp4';
  if (lower.includes('mpeg')) return 'mp3';
  if (lower.includes('m4a') || lower.includes('aac')) return 'm4a';
  if (lower.includes('ogg') || lower.includes('opus')) return 'ogg';
  if (mediaType === 'video') return 'mp4';
  if (mediaType === 'audio') return 'ogg';
  return 'jpg';
}

async function autoExtractAndSaveViewOnce(entry) {
  if (!entry || entry.autoExtracted) return entry?.autoExtracted || null;
  try {
    const extracted = await extractViewOnceFromMessage(entry.raw);
    entry.autoExtracted = extracted;

    const safeId = String(entry.messageId || Date.now()).replace(/[^a-zA-Z0-9_-]/g, '_');
    const ext = extensionForVaultMime(extracted.mediaType, extracted.mimetype);
    await fs.promises.mkdir(VAULT_CACHE_DIR, { recursive: true });
    const outPath = path.join(VAULT_CACHE_DIR, `VO_${safeId}.${ext}`);
    await fs.promises.writeFile(outPath, extracted.buffer);
    entry.vaultFilePath = outPath;

    appendBotLog(
      'AUTO_VAULT',
      `Saved ${extracted.mediaType} (${Math.round(extracted.buffer.length / 1024)} KB) from ${entry.sender}`
    );
    broadcastEvent('view_once_saved', {
      messageId: entry.messageId,
      sender: entry.sender,
      mediaType: extracted.mediaType,
      sizeBytes: extracted.buffer.length
    });
    return extracted;
  } catch (err) {
    recordBridgeError(err, {
      category: ERROR_CATEGORIES.NETWORK,
      code: 'AUTO_VAULT_EXTRACT_WARN',
      severity: ERROR_SEVERITIES.WARN,
      userMessage: 'Auto-vault could not decrypt an incoming View-Once message.'
    });
    return null;
  }
}

function authMiddleware(req, res, next) {
  const header = req.headers.authorization || '';
  const bearer = header.startsWith('Bearer ') ? header.slice(7).trim() : '';
  const queryToken = req.query && typeof req.query.token === 'string' ? req.query.token.trim() : '';
  const token = bearer || queryToken;
  if (!token || token !== BRIDGE_TOKEN) {
    const entry = recordBridgeError(new Error('Unauthorized: invalid or missing Bearer token.'), {
      statusCode: 401,
      category: ERROR_CATEGORIES.PAIRING_AUTH,
      code: 'UNAUTHORIZED_TOKEN'
    });
    return res.status(401).json({
      ok: false,
      error: entry.userMessage,
      userMessage: entry.userMessage,
      errorCode: entry.code,
      category: entry.category,
      severity: entry.severity,
      retryable: false
    });
  }
  return next();
}

function formatPairingCode(rawCode) {
  const clean = String(rawCode || '').trim().toUpperCase();
  if (clean.length === 8) {
    return `${clean.slice(0, 4)}-${clean.slice(4)}`;
  }
  return clean;
}

function rollDailySendCounter() {
  const today = new Date().toISOString().slice(0, 10);
  if (today !== dailySendDate) {
    dailySendDate = today;
    dailySendCount = 0;
  }
}

async function startBaileysSocket(sessionId = DEFAULT_SESSION_ID) {
  await cleanupSession(sessionId, { deleteAuthFiles: false, deleteDbSession: false });
  connectionState = 'connecting';

  await restoreSessionFromDb(sessionId);

  const authDir = getAuthDir(sessionId);
  const { state, saveCreds } = await useMultiFileAuthState(authDir);
  let waVersion;
  try {
    const latest = await fetchLatestBaileysVersion();
    waVersion = latest.version;
  } catch (err) {
    recordBridgeError(err, {
      category: ERROR_CATEGORIES.NETWORK,
      code: 'WA_VERSION_FETCH_WARN',
      severity: ERROR_SEVERITIES.WARN,
      sessionId
    });
  }

  const sock = makeWASocket({
    ...(waVersion ? { version: waVersion } : {}),
    auth: {
      creds: state.creds,
      keys: makeCacheableSignalKeyStore(state.keys, pino({ level: 'silent' }))
    },
    logger: pino({ level: 'silent' }),
    printQRInTerminal: false,
    browser: Browsers.ubuntu('Chrome')
  });

  activeSessions.set(sessionId, sock);
  startKeepAliveTimer(sessionId, sock);

  sock.ev.on('creds.update', async () => {
    try {
      await saveCreds();
      scheduleDebouncedSessionSave(sessionId);
    } catch (err) {
      recordBridgeError(err, {
        category: ERROR_CATEGORIES.DATABASE,
        code: 'CREDS_SAVE_FAILED',
        sessionId
      });
    }
  });

  sock.ev.on('connection.update', async (update) => {
    const { connection, lastDisconnect, qr } = update;
    lastHeartbeatAt = Date.now();
    if (qr) {
      connectionState = 'connecting';
      notifyPairingReady();
      broadcastEvent('status', { status: connectionState, qrAvailable: true });
      logger.info('WhatsApp Link ready — enter phone number in WA Toolkit for a Pairing Code.');
      if (process.env.PRINT_QR_IN_TERMINAL === 'true') {
        qrcode.generate(qr, { small: true });
      }
    }

    if (connection === 'close') {
      isSocketConnected = false;
      const statusCode = lastDisconnect?.error?.output?.statusCode;
      lastDisconnectReason = lastDisconnect?.error?.message || `Code ${statusCode || 'unknown'}`;
      const loggedOut = statusCode === DisconnectReason.loggedOut;

      if (loggedOut) {
        connectionState = 'logged_out';
        lastPairingCode = null;
        await cleanupSession(sessionId, { deleteAuthFiles: true, deleteDbSession: true });
        recordBridgeError(new Error(`WhatsApp session logged out (${lastDisconnectReason})`), {
          statusCode: 401,
          category: ERROR_CATEGORIES.PAIRING_AUTH,
          code: 'SESSION_LOGGED_OUT',
          sessionId
        });
        broadcastEvent('status', { status: connectionState, reason: lastDisconnectReason });
        return;
      }

      if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
        connectionState = 'logged_out';
        recordBridgeError(
          new Error(`Max reconnect attempts (${MAX_RECONNECT_ATTEMPTS}) reached: ${lastDisconnectReason}`),
          {
            statusCode: 503,
            category: ERROR_CATEGORIES.NETWORK,
            code: 'RECONNECT_EXHAUSTED',
            severity: ERROR_SEVERITIES.CRITICAL,
            sessionId,
            userMessage: 'Connection lost after multiple retries. Check network and reset/re-pair.'
          }
        );
        broadcastEvent('status', { status: connectionState, reason: lastDisconnectReason });
        return;
      }

      connectionState = 'reconnecting';
      reconnectAttempts += 1;
      const delayMs = computeBackoffDelayMs(reconnectAttempts, { baseMs: 1800, maxMs: 30000, jitterRatio: 0.2 });

      recordBridgeError(
        new Error(`Socket closed (${lastDisconnectReason}). Reconnect #${reconnectAttempts} in ${delayMs}ms`),
        {
          statusCode: statusCode || 503,
          category: ERROR_CATEGORIES.NETWORK,
          code: statusCode === 515 ? 'STREAM_RESTART' : 'SOCKET_DISCONNECTED',
          severity: ERROR_SEVERITIES.WARN,
          sessionId,
          retryAfterMs: delayMs
        }
      );

      broadcastEvent('status', { status: connectionState, reason: lastDisconnectReason, retryAfterMs: delayMs });
      const timer = setTimeout(() => {
        reconnectTimers.delete(sessionId);
        startBaileysSocket(sessionId).catch((err) => {
          recordBridgeError(err, {
            category: ERROR_CATEGORIES.NETWORK,
            code: 'RECONNECT_FAILED',
            sessionId
          });
        });
      }, delayMs);
      reconnectTimers.set(sessionId, timer);
    } else if (connection === 'open') {
      isSocketConnected = true;
      connectionState = 'open';
      reconnectAttempts = 0;
      lastDisconnectReason = null;
      lastConnectedAt = Date.now();
      lastPairingCode = null;
      notifyPairingReady();
      broadcastEvent('status', { status: 'open', connected: true });
      logger.info(`Baileys socket (${sessionId}) connected and listening.`);
    }
  });

  sock.ev.on('messages.upsert', async ({ messages }) => {
    lastHeartbeatAt = Date.now();
    for (const msg of messages || []) {
      try {
        const id = msg?.key?.id;
        if (!id) continue;

        const proto = msg.message?.protocolMessage;
        if (proto?.key?.id) {
          const targetId = proto.key.id;
          const existing = messageStore.get(targetId);
          if (existing) {
            if (proto.type === 0) {
              existing.isDeleted = true;
              broadcastEvent('message_deleted', { messageId: targetId, sender: existing.sender });
            } else if (proto.editedMessage) {
              const newText = extractTextFromWAMessage(proto.editedMessage);
              if (newText && newText !== existing.text) {
                existing.editHistory.push(existing.text);
                existing.text = newText;
                existing.isEdited = true;
                existing.links = extractUrls(newText);
                broadcastEvent('message_edited', {
                  messageId: targetId,
                  sender: existing.sender,
                  newText
                });
              }
            }
            continue;
          }
        }

        const viewOnce = isViewOnceMessage(msg);
        const mediaType = detectMediaType(msg);
        const text = extractTextFromWAMessage(msg);
        const entry = {
          messageId: id,
          raw: msg,
          sender: msg.pushName || msg.key.remoteJid || 'Unknown',
          remoteJid: msg.key.remoteJid || '',
          text,
          isViewOnce: viewOnce,
          mediaType,
          isDeleted: false,
          isEdited: false,
          editHistory: [],
          links: extractUrls(text),
          timestamp: Number(msg.messageTimestamp || Date.now() / 1000) * 1000
        };

        messageStore.set(id, entry);
        if (viewOnce) {
          broadcastEvent('view_once', {
            messageId: id,
            sender: entry.sender,
            mediaType: entry.mediaType,
            timestamp: entry.timestamp
          });
          if (botConfig.masterEnabled && botConfig.autoVaultHookEnabled) {
            autoExtractAndSaveViewOnce(entry);
          }
        }

        if (messageStore.size > MAX_CACHED_MESSAGES) {
          const oldestKey = messageStore.keys().next().value;
          messageStore.delete(oldestKey);
        }

        await dispatchPlugins({ sock, msg, text, sessionId });
      } catch (msgErr) {
        recordBridgeError(msgErr, {
          category: ERROR_CATEGORIES.PLUGIN_EXECUTION,
          code: 'MESSAGE_UPSERT_ERROR',
          sessionId
        });
      }
    }
  });

  sock.ev.on('group-participants.update', async (event) => {
    try {
      if (!botConfig.masterEnabled || !botConfig.welcomeGroupEnabled) return;
      const { id, action, participants } = event || {};
      if (!id || !Array.isArray(participants) || !participants.length) return;
      if (action === 'add' || action === 'remove') {
        const msgText = action === 'add' ? botConfig.welcomeMessage : botConfig.goodbyeMessage;
        rollDailySendCounter();
        const now = Date.now();
        if (msgText && dailySendCount < DAILY_SEND_CAP && (now - lastSendTimestamp) >= MIN_SEND_DELAY_MS) {
          await sock.sendMessage(id, { text: msgText });
          lastSendTimestamp = Date.now();
          dailySendCount += 1;
          appendBotLog('GROUP', `${action} greeting in ${id}`);
        }
      }
    } catch (err) {
      recordBridgeError(err, {
        category: ERROR_CATEGORIES.PLUGIN_EXECUTION,
        code: 'GROUP_PARTICIPANT_HANDLER_ERROR',
        sessionId
      });
    }
  });

  return sock;
}

async function handlePairingRequest({ phoneNumber, resetSession = false, sessionId = DEFAULT_SESSION_ID }) {
  const cleanPhone = String(phoneNumber || '').replace(/\D/g, '');
  if (cleanPhone.length < 7 || cleanPhone.length > 15) {
    const err = new Error('Enter a valid international phone number without + (7-15 digits, e.g. 94771234567).');
    err.statusCode = 400;
    err.category = ERROR_CATEGORIES.PAIRING_AUTH;
    err.code = 'INVALID_PHONE_NUMBER';
    throw err;
  }

  const releaseNumberLock = pairingLocks.acquire(`phone:${cleanPhone}`);
  const releaseSessionLock = pairingLocks.acquire(`session:${sessionId}`);

  try {
    if (resetSession) {
      await cleanupSession(sessionId, { deleteAuthFiles: true, deleteDbSession: true });
      lastPairingCode = null;
      reconnectAttempts = 0;
      await startBaileysSocket(sessionId);
    } else if (!activeSessions.has(sessionId) || connectionState === 'logged_out') {
      await startBaileysSocket(sessionId);
    }

    const sock = activeSessions.get(sessionId);
    if (sock?.authState?.creds?.registered) {
      return {
        ok: true,
        alreadyLinked: true,
        connected: isSocketConnected,
        linkedPhone: sock?.user?.id ? String(sock.user.id).split(':')[0] : cleanPhone,
        status: connectionState
      };
    }

    await waitForSocketHandshake(sessionId);
    const liveSock = activeSessions.get(sessionId);
    if (!liveSock) {
      const err = new Error('Baileys socket is still initializing. Retry in 2 seconds.');
      err.statusCode = 503;
      err.category = ERROR_CATEGORIES.NETWORK;
      err.code = 'SOCKET_INITIALIZING';
      err.retryAfterMs = 2000;
      throw err;
    }

    const code = await liveSock.requestPairingCode(cleanPhone);
    const formattedCode = formatPairingCode(code);
    lastPairingCode = formattedCode;
    broadcastEvent('pairing_code', { formattedCode, phoneNumber: cleanPhone });

    return {
      ok: true,
      code: String(code || '').trim(),
      formattedCode,
      phoneNumber: cleanPhone,
      status: connectionState
    };
  } finally {
    releaseSessionLock();
    releaseNumberLock();
  }
}

function buildHealthPayload() {
  lastHeartbeatAt = Date.now();
  rollDailySendCounter();
  const sock = activeSessions.get(DEFAULT_SESSION_ID);
  const recentErrors = errorTracker.getRecent(10);
  let autoExtractedCount = 0;
  for (const entry of messageStore.values()) {
    if (entry.autoExtracted) autoExtractedCount += 1;
  }
  return {
    ok: true,
    connected: isSocketConnected,
    status: connectionState,
    registered: Boolean(sock?.authState?.creds?.registered),
    linkedPhone: sock?.user?.id ? String(sock.user.id).split(':')[0] : null,
    lastPairingCode,
    lastConnectedAt,
    lastHeartbeatAt,
    reconnectAttempts,
    maxReconnectAttempts: MAX_RECONNECT_ATTEMPTS,
    lastDisconnectReason,
    uptimeSec: Math.floor(process.uptime()),
    activeSessions: activeSessions.size,
    dbStatus,
    pluginsLoaded: loadedPlugins.length,
    dailySendCount,
    dailySendCap: DAILY_SEND_CAP,
    cachedMessages: messageStore.size,
    autoExtractedCount,
    lastError: recentErrors[0] || null,
    recentErrors
  };
}

function createBridgeApp() {
  const app = express();
  app.use(express.json({ limit: '8mb' }));

  app.get('/health', (_req, res) => {
    res.json(buildHealthPayload());
  });

  app.get('/api/health', (_req, res) => {
    res.json(buildHealthPayload());
  });

  app.get('/api/errors/recent', authMiddleware, (_req, res) => {
    res.json({
      ok: true,
      items: errorTracker.getRecent(30)
    });
  });

  app.post('/api/errors/clear', authMiddleware, (_req, res) => {
    errorTracker.clear();
    res.json({ ok: true });
  });

  app.get('/api/bot/config', authMiddleware, (_req, res) => {
    res.json({ ok: true, config: botConfig, pluginsLoaded: loadedPlugins.length });
  });

  app.post('/api/bot/config', authMiddleware, (req, res) => {
    const incoming = req.body || {};
    botConfig = {
      ...botConfig,
      ...(typeof incoming.masterEnabled === 'boolean' ? { masterEnabled: incoming.masterEnabled } : {}),
      ...(typeof incoming.commandPrefix === 'string' && incoming.commandPrefix.trim()
        ? { commandPrefix: incoming.commandPrefix.trim().slice(0, 2) }
        : {}),
      ...(typeof incoming.afkEnabled === 'boolean' ? { afkEnabled: incoming.afkEnabled } : {}),
      ...(typeof incoming.afkMessage === 'string' ? { afkMessage: incoming.afkMessage.trim().slice(0, 300) } : {}),
      ...(typeof incoming.timeGreetingsEnabled === 'boolean' ? { timeGreetingsEnabled: incoming.timeGreetingsEnabled } : {}),
      ...(typeof incoming.welcomeGroupEnabled === 'boolean' ? { welcomeGroupEnabled: incoming.welcomeGroupEnabled } : {}),
      ...(typeof incoming.welcomeMessage === 'string' ? { welcomeMessage: incoming.welcomeMessage.trim().slice(0, 250) } : {}),
      ...(typeof incoming.goodbyeMessage === 'string' ? { goodbyeMessage: incoming.goodbyeMessage.trim().slice(0, 250) } : {}),
      ...(typeof incoming.antiLinkGuardEnabled === 'boolean' ? { antiLinkGuardEnabled: incoming.antiLinkGuardEnabled } : {}),
      ...(typeof incoming.guardWarnReply === 'boolean' ? { guardWarnReply: incoming.guardWarnReply } : {}),
      ...(typeof incoming.guardWarnMessage === 'string' ? { guardWarnMessage: incoming.guardWarnMessage.trim().slice(0, 250) } : {}),
      ...(Array.isArray(incoming.forbiddenWords)
        ? { forbiddenWords: incoming.forbiddenWords.map((w) => String(w).trim()).filter(Boolean).slice(0, 50) }
        : {}),
      ...(typeof incoming.autoVaultHookEnabled === 'boolean' ? { autoVaultHookEnabled: incoming.autoVaultHookEnabled } : {})
    };
    appendBotLog('CONFIG', 'Updated Bot Studio configuration');
    res.json({ ok: true, config: botConfig });
  });

  app.get('/api/bot/logs', authMiddleware, (_req, res) => {
    res.json({
      ok: true,
      items: botLogs,
      clippedNotes
    });
  });

  app.get('/api/session/events', authMiddleware, (req, res) => {
    res.writeHead(200, {
      'Content-Type': 'text/event-stream',
      'Cache-Control': 'no-cache',
      Connection: 'keep-alive'
    });
    res.write(`event: status\ndata: ${JSON.stringify({ status: connectionState, connected: isSocketConnected })}\n\n`);
    sseClients.add(res);
    req.on('close', () => sseClients.delete(res));
  });

  // Race-free GET /pair?number=... endpoint preserving classic pair.js interface with single-response protection
  app.get('/pair', authMiddleware, async (req, res) => {
    const responder = createSingleResponder(res, PAIR_TIMEOUT_MS);
    try {
      const result = await handlePairingRequest({
        phoneNumber: req.query.number || req.query.phone,
        resetSession: String(req.query.reset || '').toLowerCase() === 'true'
      });
      responder.sendJson(200, result);
    } catch (err) {
      const entry = recordBridgeError(err, { sessionId: DEFAULT_SESSION_ID });
      responder.sendError(entry);
    }
  });

  // JSON POST /api/auth/pairing-code used by WA Toolkit Android companion
  app.post('/api/auth/pairing-code', authMiddleware, async (req, res) => {
    const responder = createSingleResponder(res, PAIR_TIMEOUT_MS);
    try {
      const { phoneNumber, resetSession } = req.body || {};
      const result = await handlePairingRequest({
        phoneNumber,
        resetSession: Boolean(resetSession)
      });
      responder.sendJson(200, result);
    } catch (err) {
      const entry = recordBridgeError(err, { sessionId: DEFAULT_SESSION_ID });
      responder.sendError(entry);
    }
  });

  app.post('/api/auth/reset', authMiddleware, async (_req, res) => {
    const responder = createSingleResponder(res, PAIR_TIMEOUT_MS);
    try {
      await cleanupSession(DEFAULT_SESSION_ID, { deleteAuthFiles: true, deleteDbSession: true });
      lastPairingCode = null;
      reconnectAttempts = 0;
      errorTracker.clear();
      await startBaileysSocket(DEFAULT_SESSION_ID);
      responder.sendJson(200, { ok: true, status: connectionState });
    } catch (err) {
      const entry = recordBridgeError(err, {
        category: ERROR_CATEGORIES.PAIRING_AUTH,
        code: 'SESSION_RESET_FAILED',
        sessionId: DEFAULT_SESSION_ID
      });
      responder.sendError(entry);
    }
  });

  app.get('/api/session/messages', authMiddleware, (_req, res) => {
    const items = Array.from(messageStore.values())
      .map((entry) => ({
        messageId: entry.messageId,
        sender: entry.sender,
        remoteJid: entry.remoteJid,
        text: entry.text,
        mediaType: entry.mediaType,
        isViewOnce: entry.isViewOnce,
        isDeleted: entry.isDeleted,
        isEdited: entry.isEdited,
        editHistory: entry.editHistory,
        links: entry.links,
        timestamp: entry.timestamp
      }))
      .reverse();

    res.json({ ok: true, items });
  });

  app.get('/api/view-once/recent', authMiddleware, (_req, res) => {
    const items = [];
    for (const [id, entry] of messageStore.entries()) {
      if (entry.isViewOnce) {
        items.push({
          messageId: id,
          sender: entry.sender,
          mediaType: entry.mediaType,
          timestamp: entry.timestamp
        });
      }
    }
    res.json({
      ok: true,
      items: items.reverse()
    });
  });

  app.post('/api/session/send', authMiddleware, async (req, res) => {
    try {
      const sock = activeSessions.get(DEFAULT_SESSION_ID);
      if (!isSocketConnected || !sock) {
        const entry = recordBridgeError(new Error('WhatsApp Baileys session is not open.'), {
          statusCode: 503,
          category: ERROR_CATEGORIES.NETWORK,
          code: 'SESSION_NOT_OPEN'
        });
        return res.status(503).json({
          ok: false,
          error: entry.userMessage,
          errorCode: entry.code,
          category: entry.category,
          severity: entry.severity,
          retryable: true,
          retryAfterMs: 3000
        });
      }

      rollDailySendCounter();
      if (dailySendCount >= DAILY_SEND_CAP) {
        const entry = recordBridgeError(
          new Error(`Daily safe send cap reached (${DAILY_SEND_CAP}/${DAILY_SEND_CAP}).`),
          {
            statusCode: 429,
            category: ERROR_CATEGORIES.RATE_LIMIT,
            code: 'DAILY_SEND_CAP_REACHED',
            retryAfterMs: 60000
          }
        );
        return res.status(429).json({
          ok: false,
          error: entry.userMessage,
          errorCode: entry.code,
          category: entry.category,
          severity: entry.severity,
          retryable: false,
          retryAfterMs: entry.retryAfterMs
        });
      }

      const now = Date.now();
      if (now - lastSendTimestamp < MIN_SEND_DELAY_MS) {
        const waitMs = MIN_SEND_DELAY_MS - (now - lastSendTimestamp);
        const entry = recordBridgeError(
          new Error(`Rate-limit cooldown active. Wait ${Math.ceil(waitMs / 1000)}s before next message.`),
          {
            statusCode: 429,
            category: ERROR_CATEGORIES.RATE_LIMIT,
            code: 'SEND_COOLDOWN_ACTIVE',
            retryAfterMs: waitMs
          }
        );
        return res.status(429).json({
          ok: false,
          error: entry.userMessage,
          errorCode: entry.code,
          category: entry.category,
          severity: entry.severity,
          retryable: true,
          retryAfterMs: waitMs
        });
      }

      const { phoneNumber, text } = req.body || {};
      const cleanPhone = String(phoneNumber || '').replace(/\D/g, '');
      const cleanText = String(text || '').trim();
      if (cleanPhone.length < 7 || !cleanText) {
        return res.status(400).json({
          ok: false,
          error: 'Valid phoneNumber and text are required.',
          errorCode: 'INVALID_SEND_INPUT',
          category: ERROR_CATEGORIES.PAIRING_AUTH,
          severity: ERROR_SEVERITIES.WARN,
          retryable: false
        });
      }

      const jid = `${cleanPhone}@s.whatsapp.net`;
      const sent = await sock.sendMessage(jid, { text: cleanText });
      lastSendTimestamp = Date.now();
      dailySendCount += 1;

      return res.json({
        ok: true,
        messageId: sent?.key?.id || null,
        dailySendCount,
        dailySendCap: DAILY_SEND_CAP
      });
    } catch (err) {
      const entry = recordBridgeError(err, { sessionId: DEFAULT_SESSION_ID });
      return res.status(entry.httpStatus || 500).json({
        ok: false,
        error: entry.userMessage,
        errorCode: entry.code,
        category: entry.category,
        severity: entry.severity,
        retryable: entry.retryable,
        retryAfterMs: entry.retryAfterMs
      });
    }
  });

  app.post('/api/view-once/extract', authMiddleware, async (req, res) => {
    try {
      const { messageId, messagePayload } = req.body || {};
      let targetMessage = messagePayload || null;
      let cachedEntry = null;

      if (!targetMessage && messageId) {
        cachedEntry = messageStore.get(String(messageId).trim());
        if (!cachedEntry) {
          return res.status(404).json({
            ok: false,
            error: `Message ID "${messageId}" not found in active bridge cache.`,
            errorCode: 'MESSAGE_NOT_IN_CACHE',
            category: ERROR_CATEGORIES.NETWORK,
            severity: ERROR_SEVERITIES.WARN,
            retryable: false
          });
        }
        if (cachedEntry.autoExtracted?.buffer?.length) {
          const cached = cachedEntry.autoExtracted;
          return res.json({
            ok: true,
            cached: true,
            mediaType: cached.mediaType,
            mimetype: cached.mimetype,
            caption: cached.caption,
            sizeBytes: cached.buffer.length,
            mediaBase64: cached.buffer.toString('base64')
          });
        }
        targetMessage = cachedEntry.raw;
      }

      if (!targetMessage) {
        return res.status(400).json({
          ok: false,
          error: 'Provide either "messageId" or "messagePayload" in the JSON request body.',
          errorCode: 'MISSING_MESSAGE_REFERENCE',
          category: ERROR_CATEGORIES.PAIRING_AUTH,
          severity: ERROR_SEVERITIES.WARN,
          retryable: false
        });
      }

      const extracted = await extractViewOnceFromMessage(targetMessage);
      if (cachedEntry) {
        cachedEntry.autoExtracted = extracted;
      }
      return res.json({
        ok: true,
        cached: false,
        mediaType: extracted.mediaType,
        mimetype: extracted.mimetype,
        caption: extracted.caption,
        sizeBytes: extracted.buffer.length,
        mediaBase64: extracted.buffer.toString('base64')
      });
    } catch (err) {
      const entry = recordBridgeError(err, { sessionId: DEFAULT_SESSION_ID });
      return res.status(entry.httpStatus || 500).json({
        ok: false,
        error: entry.userMessage,
        errorCode: entry.code,
        category: entry.category,
        severity: entry.severity,
        retryable: entry.retryable,
        retryAfterMs: entry.retryAfterMs
      });
    }
  });

  return app;
}

async function startServer() {
  loadPlugins();
  await initMongoSessionStore();

  const app = createBridgeApp();
  const server = app.listen(PORT, () => {
    logger.info(`WA Toolkit Baileys Bridge listening on http://0.0.0.0:${PORT}`);
    startBaileysSocket(DEFAULT_SESSION_ID).catch((err) => {
      recordBridgeError(err, {
        category: ERROR_CATEGORIES.NETWORK,
        code: 'SOCKET_BOOT_FAILED',
        severity: ERROR_SEVERITIES.CRITICAL,
        sessionId: DEFAULT_SESSION_ID
      });
    });
  });

  let shuttingDown = false;
  async function gracefulShutdown(signal) {
    if (shuttingDown) return;
    shuttingDown = true;
    logger.info(`Received ${signal}. Shutting down WA Toolkit Bridge gracefully...`);

    for (const res of sseClients) {
      try {
        res.end();
      } catch (_) {}
    }
    sseClients.clear();

    for (const sessionId of Array.from(activeSessions.keys())) {
      await cleanupSession(sessionId, { deleteAuthFiles: false, deleteDbSession: false });
    }

    if (mongooseInstance && mongooseInstance.connection?.readyState === 1) {
      await mongooseInstance.disconnect().catch(() => {});
    }

    server.close(() => {
      process.exit(0);
    });
    setTimeout(() => process.exit(0), 3000).unref();
  }

  process.on('SIGINT', () => gracefulShutdown('SIGINT'));
  process.on('SIGTERM', () => gracefulShutdown('SIGTERM'));

  process.on('uncaughtException', (err) => {
    recordBridgeError(err, {
      category: ERROR_CATEGORIES.NETWORK,
      code: 'UNCAUGHT_EXCEPTION',
      severity: ERROR_SEVERITIES.CRITICAL
    });
  });

  process.on('unhandledRejection', (reason) => {
    const err = reason instanceof Error ? reason : new Error(String(reason || 'Unhandled rejection'));
    recordBridgeError(err, {
      category: ERROR_CATEGORIES.NETWORK,
      code: 'UNHANDLED_REJECTION',
      severity: ERROR_SEVERITIES.ERROR
    });
  });

  return { app, server };
}

if (require.main === module) {
  startServer();
}

module.exports = {
  createBridgeApp,
  startServer,
  startBaileysSocket,
  cleanupSession,
  extractViewOnceFromMessage,
  extractViewOnceBuffer,
  formatPairingCode,
  extractUrls,
  loadPlugins,
  buildHealthPayload
};
