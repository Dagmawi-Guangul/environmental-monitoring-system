/// <reference types="cypress" />

describe('Authentication', () => {
  beforeEach(() => {
    cy.visit('/')
  })

  describe('Login Modal', () => {
    it('should display login button when not authenticated', () => {
      cy.get('#loginBtn').should('be.visible')
      cy.get('#userMenu').should('not.exist')
    })

    it('should open login modal when clicking login button', () => {
      cy.get('#loginBtn').click()
      cy.get('#loginModal').should('be.visible')
      cy.get('#loginUsername').should('be.visible')
      cy.get('#loginPassword').should('be.visible')
    })

    it('should close login modal when clicking close button', () => {
      cy.get('#loginBtn').click()
      cy.get('#loginModal').should('be.visible')
      cy.get('#loginModal .close-modal').click()
      cy.get('#loginModal').should('not.be.visible')
    })

    it('should close login modal when clicking outside', () => {
      cy.get('#loginBtn').click()
      cy.get('#loginModal').should('be.visible')
      cy.get('#loginModal').click('topLeft')
      cy.get('#loginModal').should('not.be.visible')
    })
  })

  describe('Login Flow', () => {
    it('should login successfully with valid admin credentials', () => {
      cy.fixture('users').then((users) => {
        cy.get('#loginBtn').click()
        cy.get('#loginUsername').type(users.admin.username)
        cy.get('#loginPassword').type(users.admin.password)
        cy.get('#loginForm button[type="submit"]').click()

        cy.get('#loginModal').should('not.be.visible')
        cy.get('#userMenu').should('be.visible')
        cy.get('#userMenu').should('contain.text', 'admin')
      })
    })

    it('should login successfully with operator credentials', () => {
      cy.fixture('users').then((users) => {
        cy.get('#loginBtn').click()
        cy.get('#loginUsername').type(users.operator.username)
        cy.get('#loginPassword').type(users.operator.password)
        cy.get('#loginForm button[type="submit"]').click()

        cy.get('#loginModal').should('not.be.visible')
        cy.get('#userMenu').should('contain.text', 'operator')
      })
    })

    it('should login successfully with viewer credentials', () => {
      cy.fixture('users').then((users) => {
        cy.get('#loginBtn').click()
        cy.get('#loginUsername').type(users.viewer.username)
        cy.get('#loginPassword').type(users.viewer.password)
        cy.get('#loginForm button[type="submit"]').click()

        cy.get('#loginModal').should('not.be.visible')
        cy.get('#userMenu').should('contain.text', 'viewer')
      })
    })

    it('should show error message with invalid credentials', () => {
      cy.fixture('users').then((users) => {
        cy.get('#loginBtn').click()
        cy.get('#loginUsername').type(users.invalid.username)
        cy.get('#loginPassword').type(users.invalid.password)
        cy.get('#loginForm button[type="submit"]').click()

        cy.get('#loginError').should('be.visible')
        cy.get('#loginModal').should('be.visible')
      })
    })

    it('should show error with empty username', () => {
      cy.get('#loginBtn').click()
      cy.get('#loginPassword').type('somepassword')
      cy.get('#loginForm button[type="submit"]').click()

      // HTML5 validation should prevent form submission
      cy.get('#loginUsername:invalid').should('exist')
    })

    it('should show error with empty password', () => {
      cy.get('#loginBtn').click()
      cy.get('#loginUsername').type('someuser')
      cy.get('#loginForm button[type="submit"]').click()

      // HTML5 validation should prevent form submission
      cy.get('#loginPassword:invalid').should('exist')
    })
  })

  describe('Logout Flow', () => {
    beforeEach(() => {
      cy.login()
      cy.visit('/')
    })

    it('should show user menu when logged in', () => {
      cy.get('#userMenu').should('be.visible')
      cy.get('#loginBtn').should('not.exist')
    })

    it('should show user dropdown on click', () => {
      cy.get('#userMenu').click()
      cy.get('.user-dropdown').should('be.visible')
    })

    it('should logout successfully', () => {
      cy.get('#userMenu').click()
      cy.get('#logoutBtn').click()

      cy.get('#userMenu').should('not.exist')
      cy.get('#loginBtn').should('be.visible')
    })

    it('should clear localStorage on logout', () => {
      cy.get('#userMenu').click()
      cy.get('#logoutBtn').click()

      cy.window().then((win) => {
        expect(win.localStorage.getItem('token')).to.be.null
        expect(win.localStorage.getItem('refreshToken')).to.be.null
        expect(win.localStorage.getItem('user')).to.be.null
      })
    })
  })

  describe('Token Persistence', () => {
    it('should persist login across page reload', () => {
      cy.login()
      cy.visit('/')

      cy.get('#userMenu').should('be.visible')

      cy.reload()

      cy.get('#userMenu').should('be.visible')
    })

    it('should restore user from localStorage', () => {
      cy.login()
      cy.visit('/')

      cy.window().then((win) => {
        const user = JSON.parse(win.localStorage.getItem('user'))
        expect(user).to.have.property('username', 'admin')
      })
    })
  })

  describe('Role-Based Access', () => {
    it('admin user should have ADMIN role', () => {
      cy.login(Cypress.env('adminUser'), Cypress.env('adminPassword'))
      cy.visit('/')

      cy.window().then((win) => {
        const user = JSON.parse(win.localStorage.getItem('user'))
        expect(user.role).to.eq('ADMIN')
      })
    })

    it('operator user should have OPERATOR role', () => {
      cy.login(Cypress.env('operatorUser'), Cypress.env('operatorPassword'))
      cy.visit('/')

      cy.window().then((win) => {
        const user = JSON.parse(win.localStorage.getItem('user'))
        expect(user.role).to.eq('OPERATOR')
      })
    })

    it('viewer user should have VIEWER role', () => {
      cy.login(Cypress.env('viewerUser'), Cypress.env('viewerPassword'))
      cy.visit('/')

      cy.window().then((win) => {
        const user = JSON.parse(win.localStorage.getItem('user'))
        expect(user.role).to.eq('VIEWER')
      })
    })
  })
})
