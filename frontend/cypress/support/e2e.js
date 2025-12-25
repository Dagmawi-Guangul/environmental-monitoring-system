// ***********************************************************
// This file is processed and loaded automatically before test files.
// You can put global configuration and behavior that modifies Cypress.
// ***********************************************************

import './commands'
import 'cypress-axe'

// Hide fetch/XHR requests from command log to reduce noise
const app = window.top;
if (!app.document.head.querySelector('[data-hide-command-log-request]')) {
  const style = app.document.createElement('style');
  style.setAttribute('data-hide-command-log-request', '');
  style.innerHTML =
    '.command-name-request, .command-name-xhr { display: none }';
  app.document.head.appendChild(style);
}

// Prevent uncaught exceptions from failing tests
Cypress.on('uncaught:exception', (err, runnable) => {
  // Returning false prevents Cypress from failing the test
  console.log('Uncaught exception:', err.message)
  return false
})
