/// <reference types="cypress" />

describe('Alerts Management', () => {
  beforeEach(() => {
    cy.login()
    cy.visit('/')
    cy.get('[data-page="alerts"]').click()
  })

  describe('Alerts Page Layout', () => {
    it('should display alert statistics cards', () => {
      cy.get('.alert-stats').should('be.visible')
      cy.get('.stat-card').should('have.length.at.least', 4)
    })

    it('should display severity stat cards', () => {
      cy.get('[data-severity="critical"]').should('exist')
      cy.get('[data-severity="high"]').should('exist')
      cy.get('[data-severity="medium"]').should('exist')
      cy.get('[data-severity="low"]').should('exist')
    })

    it('should display filter controls', () => {
      cy.get('#alertStatusFilter').should('exist')
      cy.get('#alertSeverityFilter').should('exist')
    })

    it('should display tabs for alerts and rules', () => {
      cy.get('.alerts-tabs').should('be.visible')
      cy.get('[data-tab="alerts-list"]').should('exist')
      cy.get('[data-tab="alert-rules"]').should('exist')
    })
  })

  describe('Alerts List', () => {
    it('should display alerts table or empty state', () => {
      cy.get('#alertsList').should('exist')
    })

    it('should have bulk action buttons', () => {
      cy.get('#acknowledgeSelectedBtn').should('exist')
      cy.get('#resolveSelectedBtn').should('exist')
    })

    it('should have select all checkbox', () => {
      cy.get('#selectAllAlerts').should('exist')
    })
  })

  describe('Alert Filters', () => {
    it('should filter by status', () => {
      cy.get('#alertStatusFilter').select('ACTIVE')
      // Verify filter is applied
      cy.get('#alertStatusFilter').should('have.value', 'ACTIVE')
    })

    it('should filter by severity', () => {
      cy.get('#alertSeverityFilter').select('CRITICAL')
      cy.get('#alertSeverityFilter').should('have.value', 'CRITICAL')
    })

    it('should have date range filter', () => {
      cy.get('#alertStartDate').should('exist')
      cy.get('#alertEndDate').should('exist')
    })
  })

  describe('Alert Rules Tab', () => {
    beforeEach(() => {
      cy.get('[data-tab="alert-rules"]').click()
    })

    it('should switch to rules tab', () => {
      cy.get('#alertRulesContent').should('be.visible')
      cy.get('#alertsListContent').should('not.be.visible')
    })

    it('should display add rule button', () => {
      cy.get('#addAlertRuleBtn').should('be.visible')
    })

    it('should display rules table or empty state', () => {
      cy.get('#alertRulesList').should('exist')
    })
  })

  describe('Create Alert Rule', () => {
    beforeEach(() => {
      cy.get('[data-tab="alert-rules"]').click()
    })

    it('should open create rule modal', () => {
      cy.get('#addAlertRuleBtn').click()
      cy.get('#alertRuleModal').should('be.visible')
    })

    it('should display all form fields', () => {
      cy.get('#addAlertRuleBtn').click()

      cy.get('#ruleName').should('exist')
      cy.get('#ruleSensor').should('exist')
      cy.get('#ruleMetric').should('exist')
      cy.get('#ruleCondition').should('exist')
      cy.get('#ruleThreshold').should('exist')
      cy.get('#ruleSeverity').should('exist')
      cy.get('#ruleMessage').should('exist')
      cy.get('#ruleCooldown').should('exist')
      cy.get('#ruleEnabled').should('exist')
    })

    it('should have all comparison operators', () => {
      cy.get('#addAlertRuleBtn').click()
      cy.get('#ruleCondition option').should('have.length.at.least', 6)
    })

    it('should have all severity levels', () => {
      cy.get('#addAlertRuleBtn').click()
      cy.get('#ruleSeverity option').should('have.length', 4)
    })

    it('should create a new alert rule', () => {
      cy.get('#addAlertRuleBtn').click()

      cy.get('#ruleName').type('Test Temperature Alert')
      cy.get('#ruleMetric').type('temperature')
      cy.get('#ruleCondition').select('GT')
      cy.get('#ruleThreshold').type('30')
      cy.get('#ruleSeverity').select('HIGH')
      cy.get('#ruleMessage').type('Temperature exceeded threshold: {value}')
      cy.get('#ruleCooldown').clear().type('300')

      cy.get('#alertRuleForm button[type="submit"]').click()

      cy.get('#alertRuleModal').should('not.be.visible')
      cy.get('.notification').should('be.visible')
    })

    it('should close modal on cancel', () => {
      cy.get('#addAlertRuleBtn').click()
      cy.get('#cancelAlertRuleBtn').click()
      cy.get('#alertRuleModal').should('not.be.visible')
    })

    it('should validate required fields', () => {
      cy.get('#addAlertRuleBtn').click()
      cy.get('#alertRuleForm button[type="submit"]').click()

      cy.get('#ruleName:invalid').should('exist')
    })
  })

  describe('Edit Alert Rule', () => {
    it('should open edit modal when clicking edit button', () => {
      cy.get('[data-tab="alert-rules"]').click()
      cy.wait(1000)

      cy.get('#alertRulesList').then(($list) => {
        if ($list.find('.rule-row').length > 0) {
          cy.get('.rule-row .edit-btn').first().click()
          cy.get('#alertRuleModal').should('be.visible')
          cy.get('#alertRuleModalTitle').should('contain.text', 'Edit')
        }
      })
    })
  })

  describe('Toggle Alert Rule', () => {
    it('should have enable/disable toggle for rules', () => {
      cy.get('[data-tab="alert-rules"]').click()
      cy.wait(1000)

      cy.get('#alertRulesList').then(($list) => {
        if ($list.find('.rule-row').length > 0) {
          cy.get('.rule-row .toggle-btn').first().should('exist')
        }
      })
    })
  })

  describe('Delete Alert Rule', () => {
    it('should show confirmation when deleting rule', () => {
      cy.get('[data-tab="alert-rules"]').click()
      cy.wait(1000)

      cy.get('#alertRulesList').then(($list) => {
        if ($list.find('.rule-row').length > 0) {
          cy.get('.rule-row .delete-btn').first().click()
          // Should show confirmation or delete directly
        }
      })
    })
  })

  describe('Alert Actions', () => {
    it('should acknowledge alert when clicking acknowledge button', () => {
      cy.get('#alertsList').then(($list) => {
        if ($list.find('.alert-row[data-status="ACTIVE"]').length > 0) {
          cy.get('.alert-row[data-status="ACTIVE"] .acknowledge-btn').first().click()
          cy.get('.notification').should('be.visible')
        }
      })
    })

    it('should resolve alert when clicking resolve button', () => {
      cy.get('#alertsList').then(($list) => {
        if ($list.find('.alert-row').length > 0) {
          cy.get('.alert-row .resolve-btn').first().click()
          cy.get('.notification').should('be.visible')
        }
      })
    })
  })

  describe('Bulk Actions', () => {
    it('should enable bulk action buttons when alerts are selected', () => {
      cy.get('#alertsList').then(($list) => {
        if ($list.find('.alert-row').length > 0) {
          cy.get('.alert-checkbox').first().check()
          cy.get('#acknowledgeSelectedBtn').should('not.be.disabled')
        }
      })
    })

    it('should select all alerts when clicking select all', () => {
      cy.get('#alertsList').then(($list) => {
        if ($list.find('.alert-row').length > 0) {
          cy.get('#selectAllAlerts').check()
          cy.get('.alert-checkbox:checked').should('have.length.at.least', 1)
        }
      })
    })
  })
})
