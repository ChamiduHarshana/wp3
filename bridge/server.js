'use strict';

const pairEngine = require('./pair');

if (require.main === module) {
  pairEngine.startServer();
}

module.exports = pairEngine;
