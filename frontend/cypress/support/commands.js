// ***********************************************
// Custom Cypress commands for Environmental Monitoring System
// ***********************************************

// Login command - authenticates user via API and stores token
Cypress.Commands.add('login', (username, password) => {
  const user = username || Cypress.env('adminUser')
  const pass = password || Cypress.env('adminPassword')

  cy.request({
    method: 'POST',
    url: `${Cypress.env('apiUrl')}/auth/login`,
    body: {
      username: user,
      password: pass
    }
  }).then((response) => {
    expect(response.status).to.eq(200)
    window.localStorage.setItem('token', response.body.accessToken)
    window.localStorage.setItem('refreshToken', response.body.refreshToken)
    window.localStorage.setItem('user', JSON.stringify(response.body.user))
  })
})

// Login via UI - uses the login form
Cypress.Commands.add('loginViaUI', (username, password) => {
  const user = username || Cypress.env('adminUser')
  const pass = password || Cypress.env('adminPassword')

  cy.get('#loginBtn').click()
  cy.get('#loginModal').should('be.visible')
  cy.get('#loginUsername').type(user)
  cy.get('#loginPassword').type(pass)
  cy.get('#loginForm button[type="submit"]').click()
  cy.get('#loginModal').should('not.be.visible')
  cy.get('#userMenu').should('be.visible')
})

// Logout command
Cypress.Commands.add('logout', () => {
  cy.window().then((win) => {
    win.localStorage.removeItem('token')
    win.localStorage.removeItem('refreshToken')
    win.localStorage.removeItem('user')
  })
  cy.reload()
})

// Navigate to a specific page
Cypress.Commands.add('navigateTo', (page) => {
  const pageMap = {
    'dashboard': 'dashboard',
    'sensors': 'sensors',
    'map': 'map',
    'history': 'history',
    'analytics': 'analytics',
    'alerts': 'alerts',
    'reports': 'reports'
  }

  const targetPage = pageMap[page.toLowerCase()]
  if (targetPage) {
    cy.get(`[data-page="${targetPage}"]`).click()
    cy.get(`#${targetPage}`).should('be.visible')
  }
})

// Wait for API to be ready
Cypress.Commands.add('waitForApi', () => {
  cy.request({
    method: 'GET',
    url: `${Cypress.env('apiUrl')}/sensors/stats`,
    failOnStatusCode: false
  }).then((response) => {
    if (response.status !== 200) {
      cy.wait(1000)
      cy.waitForApi()
    }
  })
})

// Create a test sensor via API
Cypress.Commands.add('createSensor', (sensorData) => {
  cy.window().then((win) => {
    const token = win.localStorage.getItem('token')

    const defaultData = {
      name: `Test Sensor ${Date.now()}`,
      sensorType: 'AIR_QUALITY',
      status: 'ACTIVE',
      latitude: 40.7128,
      longitude: -74.0060,
      description: 'Test sensor created by Cypress'
    }

    const data = { ...defaultData, ...sensorData }

    cy.request({
      method: 'POST',
      url: `${Cypress.env('apiUrl')}/sensors`,
      headers: {
        'Authorization': `Bearer ${token}`,
        'Content-Type': 'application/json'
      },
      body: data
    }).then((response) => {
      expect(response.status).to.eq(201)
      return response.body
    })
  })
})

// Delete a sensor via API
Cypress.Commands.add('deleteSensor', (sensorId) => {
  cy.window().then((win) => {
    const token = win.localStorage.getItem('token')

    cy.request({
      method: 'DELETE',
      url: `${Cypress.env('apiUrl')}/sensors/${sensorId}`,
      headers: {
        'Authorization': `Bearer ${token}`
      },
      failOnStatusCode: false
    })
  })
})

// Submit sensor data via API
Cypress.Commands.add('submitSensorData', (sensorId, data) => {
  cy.window().then((win) => {
    const token = win.localStorage.getItem('token')

    const defaultData = {
      sensorId: sensorId,
      metricType: 'temperature',
      value: 25.5,
      unit: 'celsius'
    }

    const submitData = { ...defaultData, ...data }

    cy.request({
      method: 'POST',
      url: `${Cypress.env('apiUrl')}/data`,
      headers: {
        'Authorization': `Bearer ${token}`,
        'Content-Type': 'application/json'
      },
      body: submitData
    })
  })
})

// Check if element is visible in viewport
Cypress.Commands.add('isInViewport', (element) => {
  cy.get(element).then($el => {
    const rect = $el[0].getBoundingClientRect()
    expect(rect.top).to.be.lessThan(window.innerHeight)
    expect(rect.bottom).to.be.greaterThan(0)
    expect(rect.left).to.be.lessThan(window.innerWidth)
    expect(rect.right).to.be.greaterThan(0)
  })
})

// Tab navigation command
Cypress.Commands.add('tab', { prevSubject: 'optional' }, (subject) => {
  const tabKey = { keyCode: 9, which: 9, key: 'Tab' }

  if (subject) {
    cy.wrap(subject).trigger('keydown', tabKey)
  } else {
    cy.get('body').trigger('keydown', tabKey)
  }
})

// Shift+Tab navigation command
Cypress.Commands.add('shiftTab', { prevSubject: 'optional' }, (subject) => {
  const tabKey = { keyCode: 9, which: 9, key: 'Tab', shiftKey: true }

  if (subject) {
    cy.wrap(subject).trigger('keydown', tabKey)
  } else {
    cy.get('body').trigger('keydown', tabKey)
  }
})

// Check accessibility with axe-core
Cypress.Commands.add('checkPageA11y', (options = {}) => {
  cy.injectAxe()
  cy.checkA11y(null, {
    includedImpacts: ['critical', 'serious'],
    ...options,
  })
})
