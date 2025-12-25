const { defineConfig } = require('cypress')

module.exports = defineConfig({
  e2e: {
    baseUrl: 'http://localhost:5000',
    supportFile: 'cypress/support/e2e.js',
    specPattern: 'cypress/e2e/**/*.cy.js',
    viewportWidth: 1280,
    viewportHeight: 720,
    video: false,
    screenshotOnRunFailure: true,
    defaultCommandTimeout: 10000,
    requestTimeout: 10000,
    responseTimeout: 30000,
    env: {
      apiUrl: 'http://localhost:8080/api/v1',
      adminUser: 'admin',
      adminPassword: 'admin123',
      operatorUser: 'operator',
      operatorPassword: 'operator123',
      viewerUser: 'viewer',
      viewerPassword: 'viewer123'
    },
    setupNodeEvents(on, config) {
      // Task for logging accessibility violations
      on('task', {
        log(message) {
          console.log(message)
          return null
        },
        table(message) {
          console.table(message)
          return null
        }
      })

      return config
    },
  },

  // Browser configuration for cross-browser testing
  // Run with: npx cypress run --browser chrome/firefox/edge
  // Supported browsers: chrome, chromium, edge, electron, firefox
})
