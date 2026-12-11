'use strict';

/**
 * Unified 20-Feature Bot Plugin Suite for WA Toolkit Bridge.
 * Dispatched safely inside try/catch by pair.js.
 */
module.exports = {
  name: 'watoolkit-bot-suite',
  on: 'body',
  ownerOnly: false,
  async handler({
    sock,
    msg,
    from,
    isOwner,
    text,
    botConfig,
    botLog,
    extractViewOnceFn,
    saveNoteFn,
    buildDigestFn,
    safeSendFn
  }) {
    if (!botConfig || !botConfig.masterEnabled) return;
    const raw = String(text || '').trim();
    const prefix = String(botConfig.commandPrefix || '.').trim() || '.';

    // 9. Anti-link / forbidden-word guard
    if (botConfig.antiLinkGuardEnabled && !msg.key.fromMe) {
      const lower = raw.toLowerCase();
      const forbidden = Array.isArray(botConfig.forbiddenWords) ? botConfig.forbiddenWords : [];
      const hasBlockedUrl = /https?:\/\/[^\s]+/i.test(raw) && !isOwner;
      const hasForbiddenWord = forbidden.some((w) => w && lower.includes(String(w).toLowerCase()));
      if (hasBlockedUrl || hasForbiddenWord) {
        botLog('GUARD', `Flagged message in ${from}`);
        if (botConfig.guardWarnReply && typeof safeSendFn === 'function') {
          await safeSendFn(from, botConfig.guardWarnMessage || 'Link or restricted keyword flagged by WA Toolkit Guard.');
        }
        return;
      }
    }

    // 10. AFK / Study auto-responder (respects cooldown inside safeSendFn)
    if (botConfig.afkEnabled && !msg.key.fromMe && !raw.startsWith(prefix)) {
      const greeting = botConfig.timeGreetingsEnabled ? getTimeGreetingPrefix() + ' ' : '';
      const afkMsg = `${greeting}${botConfig.afkMessage || "I'm away right now and will reply soon."}`.trim();
      botLog('AFK', `Queued AFK reply to ${from}`);
      if (typeof safeSendFn === 'function') {
        await safeSendFn(from, afkMsg);
      }
    }

    // Prefix Command Router (1, 2, 3, 5, 6, 11, 17, 18)
    if (!raw.startsWith(prefix)) return;
    const parts = raw.slice(prefix.length).trim().split(/\s+/);
    const cmd = (parts.shift() || '').toLowerCase();
    const arg = parts.join(' ').trim();

    if (cmd === 'menu' || cmd === 'help') {
      botLog('MENU', `Sent command menu to ${from}`);
      const menuText = [
        `*WA Toolkit Bot Menu (${prefix})*`,
        `• ${prefix}ping — Bridge & socket health`,
        `• ${prefix}greet — Time-aware greeting`,
        `• ${prefix}info — Chat/Group metadata`,
        `• ${prefix}clean <url> — Strip tracking params`,
        `• ${prefix}vo — Extract quoted View-Once to Vault`,
        `• ${prefix}note <text> — Clip message to Vault Notes`,
        `• ${prefix}sticker — Sound-Sticker reminder`,
        `• ${prefix}digest — Today's captured digest`
      ].join('\n');
      await sock.sendMessage(from, { text: menuText }, { quoted: msg });
      return;
    }

    if (cmd === 'greet') {
      const greeting = botConfig.timeGreetingsEnabled ? getTimeGreetingPrefix() : 'Hello!';
      botLog('GREET', `Sent greeting to ${from}`);
      await sock.sendMessage(from, { text: `${greeting} WA Toolkit session is active.` }, { quoted: msg });
      return;
    }

    if (cmd === 'info' || cmd === 'groupinfo') {
      const isGroup = from.endsWith('@g.us');
      let metaLine = `Chat JID: ${from}\nType: ${isGroup ? 'Group' : 'Direct Chat'}`;
      if (isGroup && typeof sock.groupMetadata === 'function') {
        const meta = await sock.groupMetadata(from).catch(() => null);
        if (meta) {
          metaLine = `Group: ${meta.subject}\nMembers: ${meta.participants?.length || 0}\nJID: ${from}`;
        }
      }
      botLog('INFO', `Sent chat info for ${from}`);
      await sock.sendMessage(from, { text: metaLine }, { quoted: msg });
      return;
    }

    if (cmd === 'clean') {
      const cleaned = cleanTrackingUrls(arg || raw);
      botLog('CLEAN', `Cleaned links for ${from}`);
      await sock.sendMessage(from, { text: cleaned }, { quoted: msg });
      return;
    }

    if (cmd === 'note' && arg) {
      if (typeof saveNoteFn === 'function') {
        saveNoteFn(msg.pushName || from, arg);
      }
      botLog('NOTE', `Clipped note from ${from}`);
      await sock.sendMessage(from, { text: 'Saved note to WA Toolkit Vault.' }, { quoted: msg });
      return;
    }

    if (cmd === 'digest' && typeof buildDigestFn === 'function') {
      const digest = buildDigestFn();
      botLog('DIGEST', `Generated daily digest for ${from}`);
      await sock.sendMessage(from, { text: digest }, { quoted: msg });
      return;
    }

    if (cmd === 'vo' || cmd === 'viewonce') {
      if (typeof extractViewOnceFn === 'function') {
        const quoted = msg.message?.extendedTextMessage?.contextInfo?.quotedMessage;
        if (quoted) {
          try {
            const result = await extractViewOnceFn({ message: quoted });
            botLog('VIEW_ONCE', `Extracted ${result.mediaType} (${result.buffer.length} bytes)`);
            await sock.sendMessage(
              from,
              { text: `View-Once ${result.mediaType} extracted (${Math.round(result.buffer.length / 1024)} KB) into bridge cache.` },
              { quoted: msg }
            );
          } catch (voErr) {
            botLog('VIEW_ONCE', `Skipped non-view-once quote in ${from}`);
            await sock.sendMessage(
              from,
              { text: voErr?.message || `Quoted message does not contain View-Once media. Reply to a View-Once message with ${prefix}vo.` },
              { quoted: msg }
            );
          }
        } else {
          await sock.sendMessage(from, { text: `Reply to a View-Once message with ${prefix}vo to extract.` }, { quoted: msg });
        }
      }
      return;
    }

    if (cmd === 'sticker' || cmd === 'soundclip') {
      botLog('STICKER', `Sticker command noted from ${from}`);
      await sock.sendMessage(
        from,
        { text: 'Open WA Toolkit > Media > Sound Sticker Maker to render a 512x512 audio sticker clip.' },
        { quoted: msg }
      );
      return;
    }
  }
};

function getTimeGreetingPrefix(date = new Date()) {
  const hour = date.getHours();
  if (hour < 12) return 'Good morning!';
  if (hour < 17) return 'Good afternoon!';
  return 'Good evening!';
}

function cleanTrackingUrls(text) {
  return String(text || '').replace(/https?:\/\/[^\s<>"{}|\\^`[\]]+/gi, (rawUrl) => {
    try {
      const u = new URL(rawUrl);
      const drop = ['utm_source', 'utm_medium', 'utm_campaign', 'utm_term', 'utm_content', 'fbclid', 'gclid', 'si', 'igsh'];
      for (const k of drop) u.searchParams.delete(k);
      return u.toString();
    } catch (_) {
      return rawUrl;
    }
  });
}

module.exports.cleanTrackingUrls = cleanTrackingUrls;
module.exports.getTimeGreetingPrefix = getTimeGreetingPrefix;
