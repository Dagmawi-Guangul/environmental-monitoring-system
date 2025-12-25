/// <reference types="cypress" />

describe('Sensor Management', () => {
  beforeEach(() => {
    cy.login()
    cy.visit('/')
  })

  describe('Sensors Page Navigation', () => {
    it('should navigate to sensors page', () => {
      cy.get('[data-page="sensors"]').click()
      cy.get('#sensors').should('be.visible')
    })

    it('should display sensors list container', () => {
      cy.get('[data-page="sensors"]').click()
      cy.get('#sensorsList').should('exist')
    })

    it('should display add sensor button', () => {
      cy.get('[data-page="sensors"]').click()
      cy.get('#addSensorBtn').should('be.visible')
    })
  })

  describe('Create Sensor', () => {
    beforeEach(() => {
      cy.get('[data-page="sensors"]').click()
    })

    it('should open create sensor modal', () => {
      cy.get('#addSensorBtn').click()
      cy.get('#sensorModal').should('be.visible')
      cy.get('#sensorModalTitle').should('contain.text', 'Add New Sensor')
    })

    it('should create a new sensor', () => {
      cy.fixture('sensors').then((sensors) => {
        cy.get('#addSensorBtn').click()

        cy.get('#sensorName').type(sensors.airQuality.name + ' Test')
        cy.get('#sensorType').select(sensors.airQuality.sensorType)
        cy.get('#sensorStatus').select(sensors.airQuality.status)
        cy.get('#sensorLatitude').type(sensors.airQuality.latitude.toString())
        cy.get('#sensorLongitude').type(sensors.airQuality.longitude.toString())
        cy.get('#sensorDescription').type(sensors.airQuality.description)

        cy.get('#sensorForm button[type="submit"]').click()

        cy.get('#sensorModal').should('not.be.visible')
        // Should show success notification
        cy.get('.notification').should('be.visible')
      })
    })

    it('should close modal when clicking cancel', () => {
      cy.get('#addSensorBtn').click()
      cy.get('#sensorModal').should('be.visible')
      cy.get('#cancelSensorBtn').click()
      cy.get('#sensorModal').should('not.be.visible')
    })

    it('should validate required fields', () => {
      cy.get('#addSensorBtn').click()
      cy.get('#sensorForm button[type="submit"]').click()

      // HTML5 validation should prevent submission
      cy.get('#sensorName:invalid').should('exist')
    })

    it('should validate latitude range', () => {
      cy.get('#addSensorBtn').click()
      cy.get('#sensorName').type('Test Sensor')
      cy.get('#sensorType').select('AIR_QUALITY')
      cy.get('#sensorLatitude').type('100') // Invalid: > 90

      cy.get('#sensorLatitude').then(($input) => {
        expect($input[0].validity.rangeOverflow).to.be.true
      })
    })

    it('should validate longitude range', () => {
      cy.get('#addSensorBtn').click()
      cy.get('#sensorName').type('Test Sensor')
      cy.get('#sensorType').select('AIR_QUALITY')
      cy.get('#sensorLongitude').type('200') // Invalid: > 180

      cy.get('#sensorLongitude').then(($input) => {
        expect($input[0].validity.rangeOverflow).to.be.true
      })
    })
  })

  describe('View Sensor List', () => {
    beforeEach(() => {
      cy.get('[data-page="sensors"]').click()
    })

    it('should display sensor cards or empty state', () => {
      cy.get('#sensorsList').should('exist')
    })

    it('should show sensor statistics on dashboard', () => {
      cy.get('[data-page="dashboard"]').click()
      cy.get('.stat-card').should('have.length.at.least', 1)
    })
  })

  describe('Edit Sensor', () => {
    let testSensorId

    before(() => {
      cy.login()
      cy.createSensor({
        name: 'Edit Test Sensor',
        sensorType: 'WEATHER',
        status: 'ACTIVE'
      }).then((sensor) => {
        testSensorId = sensor.id
      })
    })

    after(() => {
      if (testSensorId) {
        cy.login()
        cy.deleteSensor(testSensorId)
      }
    })

    it('should open edit modal when clicking edit button', () => {
      cy.get('[data-page="sensors"]').click()
      cy.wait(1000) // Wait for sensors to load
      cy.get('.sensor-card .edit-btn').first().click()
      cy.get('#sensorModal').should('be.visible')
      cy.get('#sensorModalTitle').should('contain.text', 'Edit Sensor')
    })

    it('should populate form with existing sensor data', () => {
      cy.get('[data-page="sensors"]').click()
      cy.wait(1000)
      cy.get('.sensor-card .edit-btn').first().click()

      cy.get('#sensorName').should('not.have.value', '')
      cy.get('#sensorType').should('not.have.value', '')
    })
  })

  describe('Delete Sensor', () => {
    let testSensorId

    beforeEach(() => {
      cy.login()
      cy.createSensor({
        name: 'Delete Test Sensor ' + Date.now(),
        sensorType: 'NOISE',
        status: 'ACTIVE'
      }).then((sensor) => {
        testSensorId = sensor.id
        cy.visit('/')
      })
    })

    it('should show delete confirmation modal', () => {
      cy.get('[data-page="sensors"]').click()
      cy.wait(1000)
      cy.get('.sensor-card .delete-btn').first().click()
      cy.get('#deleteConfirmModal').should('be.visible')
    })

    it('should cancel deletion when clicking cancel', () => {
      cy.get('[data-page="sensors"]').click()
      cy.wait(1000)
      cy.get('.sensor-card .delete-btn').first().click()
      cy.get('#cancelDeleteBtn').click()
      cy.get('#deleteConfirmModal').should('not.be.visible')
    })

    it('should delete sensor when confirming', () => {
      cy.get('[data-page="sensors"]').click()
      cy.wait(1000)

      // Count sensors before delete
      cy.get('.sensor-card').then(($cards) => {
        const initialCount = $cards.length

        cy.get('.sensor-card .delete-btn').first().click()
        cy.get('#confirmDeleteBtn').click()

        cy.get('#deleteConfirmModal').should('not.be.visible')
        cy.get('.notification').should('be.visible')
      })
    })
  })

  describe('Sensor Status Updates', () => {
    it('should display status badges correctly', () => {
      cy.get('[data-page="sensors"]').click()
      cy.wait(1000)

      cy.get('.sensor-card').first().within(() => {
        cy.get('.status-badge').should('exist')
      })
    })
  })

  describe('Sensor Type Filtering', () => {
    it('should have sensor type filter dropdown', () => {
      cy.get('[data-page="sensors"]').click()
      cy.get('#sensorTypeFilter').should('exist')
    })
  })
})
