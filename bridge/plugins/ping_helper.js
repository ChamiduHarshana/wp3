'use strict';

/**
 * Sample WA Toolkit companion plugin demonstrating safe message event handling.
 * Matches exact '.watoolkit' or '.ping' text commands inside owner/self or incoming chats.
 */
module.exports = {
  name: 'watoolkit-ping',
  on: 'text',
  ownerOnly: true,
  async handler({ sock, msg, from, text, botConfig, botLog }) {
    if (botConfig && botConfig.masterEnabled === false) return;
    const prefix = String(botConfig?.commandPrefix || '.').trim() || '.';
    const cmd = String(text || '').trim().toLowerCase();
    if (cmd === `${prefix.toLowerCase()}ping` || cmd === `${prefix.toLowerCase()}watoolkit`) {
      if (typeof botLog === 'function') {
        botLog('PING', `Health ping from ${from} (${prefix})`);
      }
      await sock.sendMessage(from, {
        text: `WA Toolkit Bridge is online and healthy. (prefix: ${prefix}, uptime: ${Math.floor(process.uptime())}s)`
      }, { quoted: msg });
    }
  }
};
