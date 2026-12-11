'use strict';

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

module.exports = {
  extractTextFromWAMessage
};
