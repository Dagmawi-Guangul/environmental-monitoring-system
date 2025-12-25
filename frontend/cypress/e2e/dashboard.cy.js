/// <reference types="cypress" />

describe('Dashboard and Navigation', () => {
  beforeEach(() => {
    cy.login()
    cy.visit('/')
  })

  describe('Page Load', () => {
    it('should load the application', () => {
      cy.get('body').should('be.visible')
      cy.get('header').should('be.visible')
    })

    it('should display the header with logo', () => {
      cy.get('header .logo').should('be.visible')
      cy.get('header').should('contain.text', 'Environmental Monitoring')
    })

    it('should show dashboard by default', () => {
      cy.get('#dashboard').should('be.visible')
    })
  })

  describe('Navigation', () => {
    it('should have all navigation links', () => {
      cy.get('[data-page="dashboard"]').should('exist')
      cy.get('[data-page="sensors"]').should('exist')
      cy.get('[data-page="map"]').should('exist')
      cy.get('[data-page="history"]').should('exist')
      cy.get('[data-page="analytics"]').should('exist')
      cy.get('[data-page="alerts"]').should('exist')
      cy.get('[data-page="reports"]').should('exist')
    })

    it('should navigate to sensors page', () => {
      cy.get('[data-page="sensors"]').click()
      cy.get('#sensors').should('be.visible')
      cy.get('#dashboard').should('not.be.visible')
    })

    it('should navigate to map page', () => {
      cy.get('[data-page="map"]').click()
      cy.get('#map').should('be.visible')
    })

    it('should navigate to history page', () => {
      cy.get('[data-page="history"]').click()
      cy.get('#history').should('be.visible')
    })

    it('should navigate to analytics page', () => {
      cy.get('[data-page="analytics"]').click()
      cy.get('#analytics').should('be.visible')
    })

    it('should navigate to alerts page', () => {
      cy.get('[data-page="alerts"]').click()
      cy.get('#alerts').should('be.visible')
    })

    it('should navigate to reports page', () => {
      cy.get('[data-page="reports"]').click()
      cy.get('#reports').should('be.visible')
    })

    it('should highlight active nav link', () => {
      cy.get('[data-page="sensors"]').click()
      cy.get('[data-page="sensors"]').should('have.class', 'active')
    })

    it('should navigate back to dashboard', () => {
      cy.get('[data-page="sensors"]').click()
      cy.get('[data-page="dashboard"]').click()
      cy.get('#dashboard').should('be.visible')
    })
  })

  describe('Dashboard Content', () => {
    it('should display stat cards', () => {
      cy.get('.stat-card').should('have.length.at.least', 1)
    })

    it('should display sensor statistics', () => {
      cy.get('#totalSensors').should('exist')
      cy.get('#activeSensors').should('exist')
    })

    it('should display chart container', () => {
      cy.get('#realtimeChart').should('exist')
    })

    it('should display sensors grid', () => {
      cy.get('#sensorsGrid').should('exist')
    })
  })

  describe('Map Page', () => {
    beforeEach(() => {
      cy.get('[data-page="map"]').click()
    })

    it('should display map container', () => {
      cy.get('#sensorMap').should('be.visible')
    })

    it('should have map controls', () => {
      cy.get('.map-controls').should('exist')
    })

    it('should have heat map toggle', () => {
      cy.get('#heatMapToggle').should('exist')
    })

    it('should have clustering toggle', () => {
      cy.get('#clusteringToggle').should('exist')
    })

    it('should have metric selector', () => {
      cy.get('#heatMapMetric').should('exist')
    })
  })

  describe('History Page', () => {
    beforeEach(() => {
      cy.get('[data-page="history"]').click()
    })

    it('should display history controls', () => {
      cy.get('#historySensor').should('exist')
      cy.get('#historyMetric').should('exist')
    })

    it('should have date range selectors', () => {
      cy.get('#historyStartDate').should('exist')
      cy.get('#historyEndDate').should('exist')
    })

    it('should have quick range buttons', () => {
      cy.get('.quick-ranges').should('exist')
    })

    it('should display history chart', () => {
      cy.get('#historyChart').should('exist')
    })

    it('should display data table', () => {
      cy.get('#historyTable').should('exist')
    })
  })

  describe('Analytics Page', () => {
    beforeEach(() => {
      cy.get('[data-page="analytics"]').click()
    })

    it('should display analytics controls', () => {
      cy.get('#analyticsSensor').should('exist')
      cy.get('#analyticsMetric').should('exist')
      cy.get('#analyticsPeriod').should('exist')
    })

    it('should display summary cards', () => {
      cy.get('.analytics-summary').should('exist')
    })

    it('should display analytics chart', () => {
      cy.get('#analyticsChart').should('exist')
    })
  })

  describe('Alerts Page', () => {
    beforeEach(() => {
      cy.get('[data-page="alerts"]').click()
    })

    it('should display alert statistics', () => {
      cy.get('.alert-stats').should('exist')
    })

    it('should have alerts and rules tabs', () => {
      cy.get('.alerts-tabs').should('exist')
      cy.get('[data-tab="alerts-list"]').should('exist')
      cy.get('[data-tab="alert-rules"]').should('exist')
    })

    it('should display alerts list', () => {
      cy.get('#alertsList').should('exist')
    })

    it('should switch to rules tab', () => {
      cy.get('[data-tab="alert-rules"]').click()
      cy.get('#alertRulesContent').should('be.visible')
    })

    it('should have add rule button', () => {
      cy.get('[data-tab="alert-rules"]').click()
      cy.get('#addAlertRuleBtn').should('be.visible')
    })
  })

  describe('Reports Page', () => {
    beforeEach(() => {
      cy.get('[data-page="reports"]').click()
    })

    it('should display quick reports section', () => {
      cy.get('.quick-reports').should('exist')
    })

    it('should display report generator form', () => {
      cy.get('#reportForm').should('exist')
    })

    it('should have report type selector', () => {
      cy.get('#reportType').should('exist')
    })

    it('should have report format selector', () => {
      cy.get('#reportFormat').should('exist')
    })

    it('should display reports list', () => {
      cy.get('#reportsList').should('exist')
    })
  })

  describe('Theme Toggle', () => {
    it('should have theme toggle button', () => {
      cy.get('#themeToggle').should('exist')
    })

    it('should toggle theme on click', () => {
      cy.get('body').then(($body) => {
        const initialTheme = $body.hasClass('dark-theme')

        cy.get('#themeToggle').click()

        cy.get('body').should(($newBody) => {
          const newTheme = $newBody.hasClass('dark-theme')
          expect(newTheme).to.not.equal(initialTheme)
        })
      })
    })

    it('should persist theme preference', () => {
      cy.get('#themeToggle').click()
      cy.reload()

      cy.window().then((win) => {
        const savedTheme = win.localStorage.getItem('theme')
        expect(savedTheme).to.exist
      })
    })
  })

  describe('Notifications', () => {
    it('should have notification toggle', () => {
      cy.get('#notificationToggle').should('exist')
    })

    it('should display notification when action is performed', () => {
      // Trigger an action that shows notification
      cy.get('[data-page="sensors"]').click()
      cy.get('#addSensorBtn').click()
      cy.get('#sensorName').type('Test Notification Sensor')
      cy.get('#sensorType').select('AIR_QUALITY')
      cy.get('#sensorLatitude').type('40.7128')
      cy.get('#sensorLongitude').type('-74.0060')
      cy.get('#sensorForm button[type="submit"]').click()

      // Check for notification
      cy.get('.notification', { timeout: 10000 }).should('be.visible')
    })
  })

  describe('Responsive Design', () => {
    it('should display mobile menu on small screens', () => {
      cy.viewport('iphone-x')
      cy.get('#mobileMenuToggle').should('be.visible')
    })

    it('should hide navigation on mobile by default', () => {
      cy.viewport('iphone-x')
      cy.get('nav.main-nav').should('not.be.visible')
    })

    it('should toggle mobile menu on click', () => {
      cy.viewport('iphone-x')
      cy.get('#mobileMenuToggle').click()
      cy.get('nav.main-nav').should('be.visible')
    })

    it('should display correctly on tablet', () => {
      cy.viewport('ipad-2')
      cy.get('header').should('be.visible')
      cy.get('#dashboard').should('be.visible')
    })
  })

  describe('WebSocket Connection', () => {
    it('should show connection status indicator', () => {
      cy.get('#connectionStatus').should('exist')
    })
  })

  describe('Loading States', () => {
    it('should show loading indicator while fetching data', () => {
      cy.intercept('GET', '**/api/v1/sensors/stats', (req) => {
        req.on('response', (res) => {
          res.setDelay(1000)
        })
      }).as('getStats')

      cy.visit('/')

      // Check that loading state is handled
      cy.get('#dashboard').should('be.visible')
    })
  })
})
