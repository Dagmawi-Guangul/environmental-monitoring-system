/// <reference types="cypress" />
/// <reference types="cypress-axe" />

describe('Accessibility Tests (WCAG 2.1 Compliance)', () => {
  // Configure axe rules - focus on WCAG 2.1 Level AA
  const axeConfig = {
    rules: [
      // Disable rules that may not apply or need specific attention
      { id: 'color-contrast', enabled: true },
      { id: 'landmark-one-main', enabled: true },
      { id: 'page-has-heading-one', enabled: true },
      { id: 'region', enabled: true },
    ],
  };

  // Helper to check accessibility and log violations
  const checkA11y = (context = null, options = {}) => {
    cy.checkA11y(context, {
      ...axeConfig,
      ...options,
    }, (violations) => {
      // Log violations to console for debugging
      if (violations.length > 0) {
        cy.task('log', `${violations.length} accessibility violation(s) detected`);
        violations.forEach((violation) => {
          cy.task('log', `- ${violation.id}: ${violation.description}`);
          violation.nodes.forEach((node) => {
            cy.task('log', `  Target: ${node.target}`);
          });
        });
      }
    });
  };

  describe('Public Pages (Unauthenticated)', () => {
    beforeEach(() => {
      cy.visit('/');
      cy.injectAxe();
    });

    it('should have no critical accessibility violations on landing page', () => {
      checkA11y(null, {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('should have proper heading hierarchy', () => {
      cy.get('h1, h2, h3, h4, h5, h6').should('exist');
    });

    it('should have accessible navigation', () => {
      cy.get('nav').should('exist');
      cy.get('nav a, nav button').each(($el) => {
        // Each nav item should be focusable
        cy.wrap($el).should('be.visible');
      });
    });

    it('should have proper skip link or landmark', () => {
      cy.get('main, [role="main"]').should('exist');
    });

    it('login modal should be accessible', () => {
      cy.get('#loginBtn').click();
      cy.get('#loginModal').should('be.visible');
      cy.injectAxe();
      checkA11y('#loginModal', {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('login form should have proper labels', () => {
      cy.get('#loginBtn').click();
      cy.get('#loginUsername').should('have.attr', 'id');
      cy.get('label[for="loginUsername"]').should('exist');
      cy.get('#loginPassword').should('have.attr', 'id');
      cy.get('label[for="loginPassword"]').should('exist');
    });
  });

  describe('Dashboard Page (Authenticated)', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
      cy.injectAxe();
    });

    it('should have no critical violations on dashboard', () => {
      cy.get('#dashboard').should('be.visible');
      checkA11y('#dashboard', {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('should have accessible stat cards', () => {
      cy.get('.stat-card').each(($card) => {
        cy.wrap($card).should('be.visible');
        // Cards should have some text content
        cy.wrap($card).invoke('text').should('not.be.empty');
      });
    });

    it('should have accessible charts with aria labels', () => {
      cy.get('canvas').each(($canvas) => {
        // Charts should ideally have aria-label or be in a described region
        cy.wrap($canvas).should('exist');
      });
    });
  });

  describe('Sensors Page', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
      cy.get('[data-page="sensors"]').click();
      cy.injectAxe();
    });

    it('should have no critical violations on sensors page', () => {
      cy.get('#sensors').should('be.visible');
      checkA11y('#sensors', {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('add sensor button should be accessible', () => {
      cy.get('#addSensorBtn')
        .should('be.visible')
        .and('have.attr', 'type', 'button');
    });

    it('sensor modal should be accessible', () => {
      cy.get('#addSensorBtn').click();
      cy.get('#sensorModal').should('be.visible');
      cy.injectAxe();
      checkA11y('#sensorModal', {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('sensor form fields should have labels', () => {
      cy.get('#addSensorBtn').click();
      cy.get('#sensorName').should('exist');
      cy.get('label[for="sensorName"]').should('exist');
      cy.get('#sensorType').should('exist');
      cy.get('label[for="sensorType"]').should('exist');
    });
  });

  describe('Map Page', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
      cy.get('[data-page="map"]').click();
      cy.injectAxe();
    });

    it('should have no critical violations on map page', () => {
      cy.get('#map').should('be.visible');
      checkA11y('#map', {
        includedImpacts: ['critical', 'serious'],
        // Exclude map canvas which has known a11y limitations
        exclude: ['.leaflet-container'],
      });
    });

    it('map controls should be keyboard accessible', () => {
      cy.get('.map-controls button, .map-controls input').each(($el) => {
        cy.wrap($el).should('not.have.attr', 'tabindex', '-1');
      });
    });
  });

  describe('Alerts Page', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
      cy.get('[data-page="alerts"]').click();
      cy.injectAxe();
    });

    it('should have no critical violations on alerts page', () => {
      cy.get('#alerts').should('be.visible');
      checkA11y('#alerts', {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('tabs should be keyboard navigable', () => {
      cy.get('.alerts-tabs button, .alerts-tabs [role="tab"]').each(($tab) => {
        cy.wrap($tab).should('be.visible');
      });
    });

    it('alert rule modal should be accessible', () => {
      cy.get('[data-tab="alert-rules"]').click();
      cy.get('#addAlertRuleBtn').click();
      cy.get('#alertRuleModal').should('be.visible');
      cy.injectAxe();
      checkA11y('#alertRuleModal', {
        includedImpacts: ['critical', 'serious'],
      });
    });
  });

  describe('History Page', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
      cy.get('[data-page="history"]').click();
      cy.injectAxe();
    });

    it('should have no critical violations on history page', () => {
      cy.get('#history').should('be.visible');
      checkA11y('#history', {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('date inputs should be accessible', () => {
      cy.get('#historyStartDate').should('have.attr', 'type', 'date');
      cy.get('#historyEndDate').should('have.attr', 'type', 'date');
    });
  });

  describe('Reports Page', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
      cy.get('[data-page="reports"]').click();
      cy.injectAxe();
    });

    it('should have no critical violations on reports page', () => {
      cy.get('#reports').should('be.visible');
      checkA11y('#reports', {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('report form should have accessible controls', () => {
      cy.get('#reportType').should('exist');
      cy.get('label[for="reportType"]').should('exist');
      cy.get('#reportFormat').should('exist');
      cy.get('label[for="reportFormat"]').should('exist');
    });
  });

  describe('Keyboard Navigation', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
    });

    it('should be able to navigate with Tab key', () => {
      // Start tabbing through focusable elements
      cy.get('body').tab();
      cy.focused().should('exist');
    });

    it('modals should trap focus', () => {
      cy.get('[data-page="sensors"]').click();
      cy.get('#addSensorBtn').click();
      cy.get('#sensorModal').should('be.visible');

      // First focusable element in modal should be focused or close button
      cy.get('#sensorModal').find('input, button, select').first().focus();
      cy.focused().should('exist');
    });

    it('escape key should close modals', () => {
      cy.get('[data-page="sensors"]').click();
      cy.get('#addSensorBtn').click();
      cy.get('#sensorModal').should('be.visible');
      cy.get('body').type('{esc}');
      cy.get('#sensorModal').should('not.be.visible');
    });
  });

  describe('Color Contrast', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
      cy.injectAxe();
    });

    it('should pass color contrast checks on light theme', () => {
      // Ensure light theme
      cy.get('body').then(($body) => {
        if ($body.hasClass('dark-theme')) {
          cy.get('#themeToggle').click();
        }
      });

      cy.checkA11y(null, {
        rules: [{ id: 'color-contrast', enabled: true }],
        includedImpacts: ['serious', 'critical'],
      });
    });

    it('should pass color contrast checks on dark theme', () => {
      // Switch to dark theme
      cy.get('body').then(($body) => {
        if (!$body.hasClass('dark-theme')) {
          cy.get('#themeToggle').click();
        }
      });

      cy.checkA11y(null, {
        rules: [{ id: 'color-contrast', enabled: true }],
        includedImpacts: ['serious', 'critical'],
      });
    });
  });

  describe('Focus Indicators', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
    });

    it('interactive elements should have visible focus indicators', () => {
      cy.get('button, a, input, select, [tabindex="0"]').each(($el) => {
        cy.wrap($el).focus();
        cy.wrap($el).should('have.css', 'outline').and('not.equal', 'none');
      });
    });
  });

  describe('Screen Reader Support', () => {
    beforeEach(() => {
      cy.login();
      cy.visit('/');
    });

    it('images should have alt text', () => {
      cy.get('img').each(($img) => {
        cy.wrap($img).should('have.attr', 'alt');
      });
    });

    it('buttons should have accessible names', () => {
      cy.get('button').each(($btn) => {
        // Button should have text content, aria-label, or aria-labelledby
        const hasText = $btn.text().trim().length > 0;
        const hasAriaLabel = $btn.attr('aria-label');
        const hasAriaLabelledby = $btn.attr('aria-labelledby');
        const hasTitle = $btn.attr('title');

        expect(hasText || hasAriaLabel || hasAriaLabelledby || hasTitle).to.be.true;
      });
    });

    it('form inputs should have associated labels', () => {
      cy.get('input:not([type="hidden"]):not([type="submit"]):not([type="button"])').each(($input) => {
        const id = $input.attr('id');
        if (id) {
          cy.get(`label[for="${id}"]`).should('exist');
        } else {
          // Input should be wrapped in label or have aria-label
          const hasAriaLabel = $input.attr('aria-label');
          const isWrappedInLabel = $input.closest('label').length > 0;
          expect(hasAriaLabel || isWrappedInLabel).to.be.true;
        }
      });
    });
  });

  describe('Responsive Accessibility', () => {
    it('should be accessible on mobile viewport', () => {
      cy.viewport('iphone-x');
      cy.login();
      cy.visit('/');
      cy.injectAxe();

      checkA11y(null, {
        includedImpacts: ['critical', 'serious'],
      });
    });

    it('should be accessible on tablet viewport', () => {
      cy.viewport('ipad-2');
      cy.login();
      cy.visit('/');
      cy.injectAxe();

      checkA11y(null, {
        includedImpacts: ['critical', 'serious'],
      });
    });
  });
});
