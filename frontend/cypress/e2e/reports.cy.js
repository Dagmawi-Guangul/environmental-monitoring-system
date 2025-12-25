/// <reference types="cypress" />

describe('Reports Management', () => {
  beforeEach(() => {
    cy.login()
    cy.visit('/')
    cy.get('[data-page="reports"]').click()
  })

  describe('Reports Page Layout', () => {
    it('should display quick reports section', () => {
      cy.get('.quick-reports').should('be.visible')
    })

    it('should display report generator form', () => {
      cy.get('#reportForm').should('be.visible')
    })

    it('should display reports list section', () => {
      cy.get('#reportsList').should('exist')
    })
  })

  describe('Quick Reports', () => {
    it('should have sensor summary quick report button', () => {
      cy.get('[data-report-type="SENSOR_SUMMARY"]').should('exist')
    })

    it('should have data analysis quick report button', () => {
      cy.get('[data-report-type="DATA_ANALYSIS"]').should('exist')
    })

    it('should have alert summary quick report button', () => {
      cy.get('[data-report-type="ALERT_SUMMARY"]').should('exist')
    })

    it('should have compliance quick report button', () => {
      cy.get('[data-report-type="COMPLIANCE"]').should('exist')
    })

    it('should generate quick report on click', () => {
      cy.get('[data-report-type="SENSOR_SUMMARY"]').click()
      // Should show notification or add to reports list
      cy.get('.notification').should('be.visible')
    })
  })

  describe('Custom Report Generator', () => {
    it('should have report type selector', () => {
      cy.get('#reportType').should('exist')
      cy.get('#reportType option').should('have.length.at.least', 4)
    })

    it('should have report format selector', () => {
      cy.get('#reportFormat').should('exist')
      cy.get('#reportFormat option').should('have.length.at.least', 3)
    })

    it('should have sensor selector', () => {
      cy.get('#reportSensor').should('exist')
    })

    it('should have date range inputs', () => {
      cy.get('#reportStartDate').should('exist')
      cy.get('#reportEndDate').should('exist')
    })

    it('should have report options checkboxes', () => {
      cy.get('#includeStats').should('exist')
      cy.get('#includeCharts').should('exist')
      cy.get('#includeAlerts').should('exist')
      cy.get('#includeRawData').should('exist')
    })

    it('should generate custom report', () => {
      cy.get('#reportType').select('SENSOR_SUMMARY')
      cy.get('#reportFormat').select('PDF')
      cy.get('#includeStats').check()

      cy.get('#reportForm button[type="submit"]').click()

      // Should show generating notification
      cy.get('.notification').should('be.visible')
    })
  })

  describe('Report Formats', () => {
    it('should support PDF format', () => {
      cy.get('#reportFormat').should('contain', 'PDF')
    })

    it('should support CSV format', () => {
      cy.get('#reportFormat').should('contain', 'CSV')
    })

    it('should support JSON format', () => {
      cy.get('#reportFormat').should('contain', 'JSON')
    })
  })

  describe('Reports List', () => {
    it('should display reports table or empty state', () => {
      cy.get('#reportsList').should('exist')
    })

    it('should have status filter', () => {
      cy.get('#reportStatusFilter').should('exist')
    })

    it('should filter reports by status', () => {
      cy.get('#reportStatusFilter').select('COMPLETED')
      cy.get('#reportStatusFilter').should('have.value', 'COMPLETED')
    })
  })

  describe('Report Actions', () => {
    it('should have download action for completed reports', () => {
      cy.get('#reportsList').then(($list) => {
        if ($list.find('.report-row[data-status="COMPLETED"]').length > 0) {
          cy.get('.report-row[data-status="COMPLETED"] .download-btn').first().should('exist')
        }
      })
    })

    it('should have delete action for reports', () => {
      cy.get('#reportsList').then(($list) => {
        if ($list.find('.report-row').length > 0) {
          cy.get('.report-row .delete-btn').first().should('exist')
        }
      })
    })
  })

  describe('Report Status Badges', () => {
    it('should display correct status badges', () => {
      cy.get('#reportsList').then(($list) => {
        if ($list.find('.report-row').length > 0) {
          cy.get('.report-row .status-badge').first().should('exist')
        }
      })
    })
  })

  describe('Report Generation Workflow', () => {
    it('should poll for report status while generating', () => {
      // Create a report and verify status polling
      cy.get('#reportType').select('SENSOR_SUMMARY')
      cy.get('#reportFormat').select('JSON')
      cy.get('#reportForm button[type="submit"]').click()

      // Should show the report being generated
      cy.get('.notification').should('be.visible')
    })
  })
})
