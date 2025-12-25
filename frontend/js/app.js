/**
 * Main Application Entry Point
 */

import DataService from './modules/DataService.js';
import WebSocketClient from './modules/WebSocketClient.js';
import ChartManager from './modules/ChartManager.js';
import MapController from './modules/MapController.js';
import NotificationSystem from './modules/NotificationSystem.js';
import StateManager from './modules/StateManager.js';
import AuthService from './modules/AuthService.js';
import { CONFIG, formatDate, formatRelativeTime } from './config.js';

class App {
    constructor() {
        this.currentPage = 'dashboard';
        this.refreshInterval = null;
        this.historyChart = null;
        this.historyData = [];
        this.historyPageInfo = {};
        this.editingSensorId = null;
        this.deletingSensorId = null;
        this.deletingSensorName = '';
        this.analyticsChart = null;
        this.editingAlertRuleId = null;
    }

    /**
     * Initialize application
     */
    async init() {
        console.log('Initializing Environmental Monitoring System...');

        // Register service worker for offline support
        this.registerServiceWorker();

        // Initialize modules
        NotificationSystem.init();

        // Check authentication status
        const isAuthenticated = AuthService.init();

        // Set up event listeners
        this.setupNavigation();
        this.setupThemeToggle();
        this.setupBrowserNotificationsToggle();
        this.setupEventListeners();
        this.setupLoginForm();
        this.setupUserMenu();

        // Listen for auth events
        window.addEventListener('auth:logout', () => {
            this.handleLogout();
        });

        if (isAuthenticated) {
            // User is logged in
            this.updateUserUI();
            await this.loadDashboard();
            this.setupWebSocket();
            this.startAutoRefresh();
        } else {
            // Show login modal
            this.showLoginModal();
        }

        // Hide loading screen
        this.hideLoadingScreen();

        console.log('Application initialized successfully');
    }

    /**
     * Hide loading screen
     */
    hideLoadingScreen() {
        const loadingScreen = document.getElementById('loading-screen');
        if (loadingScreen) {
            loadingScreen.classList.add('hidden');
            setTimeout(() => {
                loadingScreen.style.display = 'none';
            }, 300);
        }
    }

    /**
     * Register service worker for PWA offline support
     */
    registerServiceWorker() {
        if ('serviceWorker' in navigator) {
            window.addEventListener('load', async () => {
                try {
                    const registration = await navigator.serviceWorker.register('/sw.js', {
                        scope: '/'
                    });
                    console.log('Service Worker registered successfully:', registration.scope);

                    // Check for updates periodically
                    registration.addEventListener('updatefound', () => {
                        const newWorker = registration.installing;
                        console.log('Service Worker update found');

                        newWorker.addEventListener('statechange', () => {
                            if (newWorker.state === 'installed' && navigator.serviceWorker.controller) {
                                // New content available, show update notification
                                NotificationSystem.show('Update Available', 'A new version is available. Refresh to update.', 'info');
                            }
                        });
                    });

                    // Handle controller change (new service worker activated)
                    navigator.serviceWorker.addEventListener('controllerchange', () => {
                        console.log('Service Worker controller changed');
                    });

                } catch (error) {
                    console.error('Service Worker registration failed:', error);
                }
            });
        } else {
            console.log('Service Workers not supported in this browser');
        }
    }

    /**
     * Setup navigation
     */
    setupNavigation() {
        const navLinks = document.querySelectorAll('.nav-link');
        navLinks.forEach(link => {
            link.addEventListener('click', (e) => {
                e.preventDefault();
                const page = link.dataset.page;
                this.navigateTo(page);
            });
        });
    }

    /**
     * Navigate to page
     */
    async navigateTo(page) {
        // Update active nav link
        document.querySelectorAll('.nav-link').forEach(link => {
            link.classList.toggle('active', link.dataset.page === page);
        });

        // Update active page
        document.querySelectorAll('.page').forEach(pageEl => {
            pageEl.classList.toggle('active', pageEl.id === `page-${page}`);
        });

        this.currentPage = page;
        StateManager.set('currentPage', page);

        // Load page-specific data
        switch (page) {
            case 'dashboard':
                await this.loadDashboard();
                break;
            case 'sensors':
                await this.loadSensors();
                break;
            case 'map':
                await this.loadMap();
                break;
            case 'alerts':
                await this.loadAlerts();
                break;
            case 'reports':
                await this.loadReports();
                break;
            case 'history':
                await this.loadHistoryPage();
                break;
            case 'analytics':
                await this.loadAnalyticsPage();
                break;
        }
    }

    /**
     * Load dashboard data
     */
    async loadDashboard() {
        try {
            // Load sensors (handle paginated response)
            const sensorResponse = await DataService.getSensors();
            const sensors = sensorResponse.content || sensorResponse || [];
            StateManager.set('sensors', sensors);

            // Try to load sensor stats
            try {
                const stats = await DataService.getSensorStats();
                this.updateStatsFromApi(stats);
            } catch (e) {
                // Fallback to calculated stats
                this.updateStats(sensors);
            }

            // Initialize charts
            this.initializeCharts();

            // Load recent alerts (handle paginated response)
            try {
                const alertsResponse = await DataService.getAlerts({ limit: 5 });
                const alerts = alertsResponse.content || alertsResponse || [];
                StateManager.set('alerts', alerts);
                this.updateNotificationCount(alerts.length);
            } catch (e) {
                // Alerts API might not be implemented yet
                StateManager.set('alerts', []);
                this.updateNotificationCount(0);
            }

        } catch (error) {
            console.error('Error loading dashboard:', error);
            NotificationSystem.error('Failed to load dashboard data');
        }
    }

    /**
     * Update statistics cards from API stats
     */
    updateStatsFromApi(stats) {
        document.getElementById('stat-sensors').textContent = stats.total || 0;
        document.getElementById('stat-healthy').textContent = stats.active || 0;
        document.getElementById('stat-alerts').textContent = stats.failed || 0;
        document.getElementById('stat-datapoints').textContent = '--';
    }

    /**
     * Update statistics cards (fallback)
     */
    updateStats(sensors) {
        const activeSensors = sensors.filter(s => s.status === 'ACTIVE').length;
        const healthySensors = sensors.filter(s => s.status === 'ACTIVE').length;

        document.getElementById('stat-sensors').textContent = sensors.length;
        document.getElementById('stat-healthy').textContent = healthySensors;
        document.getElementById('stat-alerts').textContent = '--';
        document.getElementById('stat-datapoints').textContent = '--';
    }

    /**
     * Initialize charts
     */
    initializeCharts() {
        // Air Quality Chart
        ChartManager.createLineChart('chart-air-quality', {
            labels: [],
            datasets: [{
                label: 'PM2.5',
                data: [],
                borderColor: CONFIG.CHART_COLORS.primary,
                backgroundColor: 'rgba(52, 152, 219, 0.1)',
                tension: 0.4
            }]
        });

        // Weather Chart
        ChartManager.createLineChart('chart-weather', {
            labels: [],
            datasets: [
                {
                    label: 'Temperature (°C)',
                    data: [],
                    borderColor: CONFIG.CHART_COLORS.danger,
                    backgroundColor: 'rgba(231, 76, 60, 0.1)',
                    yAxisID: 'y',
                    tension: 0.4
                },
                {
                    label: 'Humidity (%)',
                    data: [],
                    borderColor: CONFIG.CHART_COLORS.primary,
                    backgroundColor: 'rgba(52, 152, 219, 0.1)',
                    yAxisID: 'y1',
                    tension: 0.4
                }
            ]
        }, {
            scales: {
                y: { type: 'linear', position: 'left' },
                y1: { type: 'linear', position: 'right', grid: { drawOnChartArea: false } }
            }
        });

        // Water Quality Chart
        ChartManager.createLineChart('chart-water', {
            labels: [],
            datasets: [{
                label: 'pH Level',
                data: [],
                borderColor: CONFIG.CHART_COLORS.teal,
                backgroundColor: 'rgba(26, 188, 156, 0.1)',
                tension: 0.4
            }]
        });
    }

    /**
     * Load sensors page
     */
    async loadSensors() {
        try {
            const sensorResponse = await DataService.getSensors();
            const sensors = sensorResponse.content || sensorResponse || [];
            this.renderSensors(sensors, sensorResponse);
        } catch (error) {
            console.error('Error loading sensors:', error);
            NotificationSystem.error('Failed to load sensors');
        }
    }

    /**
     * Render sensors list
     */
    renderSensors(sensors, pageInfo = {}) {
        const container = document.getElementById('sensors-container');
        if (!container) return;

        if (sensors.length === 0) {
            container.innerHTML = `
                <div class="empty-state">
                    <div class="empty-state-icon"><i class="fas fa-satellite-dish"></i></div>
                    <h3 class="empty-state-title">No Sensors Found</h3>
                    <p class="empty-state-description">Add your first sensor to start monitoring.</p>
                    <button class="btn btn-primary" id="add-sensor-empty">
                        <i class="fas fa-plus"></i> Add Sensor
                    </button>
                </div>
            `;
            return;
        }

        const sensorsHtml = sensors.map(sensor => `
            <div class="sensor-card status-${(sensor.status || 'inactive').toLowerCase()}">
                <div class="sensor-header">
                    <div class="sensor-title">
                        <h3>${sensor.name || 'Unknown Sensor'}</h3>
                        <p class="sensor-type">${(sensor.type || '').replace('_', ' ')}</p>
                    </div>
                    <span class="sensor-status status-${(sensor.status || 'inactive').toLowerCase()}">
                        <span class="sensor-status-indicator"></span>
                        ${sensor.status || 'UNKNOWN'}
                    </span>
                </div>
                <div class="sensor-details">
                    <div class="sensor-detail-item">
                        <span class="sensor-detail-label">Location</span>
                        <span class="sensor-detail-value">${sensor.locationLat || sensor.location_lat || '--'}, ${sensor.locationLng || sensor.location_lng || '--'}</span>
                    </div>
                    <div class="sensor-detail-item">
                        <span class="sensor-detail-label">Installed</span>
                        <span class="sensor-detail-value">${sensor.installationDate ? formatDate(sensor.installationDate, 'MMM DD, YYYY') : 'N/A'}</span>
                    </div>
                    <div class="sensor-detail-item">
                        <span class="sensor-detail-label">Last Reading</span>
                        <span class="sensor-detail-value">${sensor.lastReadingAt ? formatRelativeTime(sensor.lastReadingAt) : 'Never'}</span>
                    </div>
                </div>
                <div class="sensor-actions">
                    <button class="sensor-action-btn" data-action="view" data-id="${sensor.id}">
                        <i class="fas fa-eye"></i> View
                    </button>
                    <button class="sensor-action-btn" data-action="edit" data-id="${sensor.id}">
                        <i class="fas fa-edit"></i> Edit
                    </button>
                    <button class="sensor-action-btn sensor-action-delete" data-action="delete" data-id="${sensor.id}" data-name="${sensor.name || 'Unknown'}">
                        <i class="fas fa-trash"></i>
                    </button>
                </div>
            </div>
        `).join('');

        // Add pagination info
        const paginationHtml = pageInfo.totalPages > 1 ? `
            <div class="pagination-info">
                <p>Showing ${sensors.length} of ${pageInfo.totalElements || sensors.length} sensors</p>
                <div class="pagination">
                    ${!pageInfo.first ? '<button class="pagination-btn" data-page="prev"><i class="fas fa-chevron-left"></i></button>' : ''}
                    <span class="pagination-btn active">${(pageInfo.pageNumber || 0) + 1}</span>
                    ${!pageInfo.last ? '<button class="pagination-btn" data-page="next"><i class="fas fa-chevron-right"></i></button>' : ''}
                </div>
            </div>
        ` : '';

        container.innerHTML = `
            <div class="sensors-grid">
                ${sensorsHtml}
            </div>
            ${paginationHtml}
        `;

        // Add event listeners for sensor action buttons
        container.querySelectorAll('.sensor-action-btn').forEach(btn => {
            btn.addEventListener('click', (e) => {
                const action = e.currentTarget.dataset.action;
                const id = e.currentTarget.dataset.id;
                const name = e.currentTarget.dataset.name;

                if (action === 'view') {
                    this.viewSensorDetails(id);
                } else if (action === 'edit') {
                    this.openSensorModal(id);
                } else if (action === 'delete') {
                    this.openDeleteModal(id, name);
                }
            });
        });

        // Add sensor button in empty state
        document.getElementById('add-sensor-empty')?.addEventListener('click', () => {
            this.openSensorModal();
        });
    }

    /**
     * View sensor details
     */
    async viewSensorDetails(sensorId) {
        try {
            const sensor = await DataService.getSensorById(sensorId);
            // Navigate to history page with this sensor pre-selected
            await this.navigateTo('history');

            // Pre-select the sensor in the history filters
            setTimeout(() => {
                const sensorSelect = document.getElementById('history-sensor');
                if (sensorSelect) {
                    sensorSelect.value = sensorId;
                    // Trigger change to load metrics
                    sensorSelect.dispatchEvent(new Event('change'));
                }
            }, 100);

            NotificationSystem.info(`Viewing ${sensor.name} - select a date range and load data`);
        } catch (error) {
            console.error('Error viewing sensor:', error);
            NotificationSystem.error('Failed to load sensor details');
        }
    }

    /**
     * Load map page
     */
    async loadMap() {
        try {
            // Initialize map if not already done
            if (!MapController.map) {
                MapController.init('map-container');
            }

            // Load sensors with coordinates and add markers
            let sensors;
            try {
                sensors = await DataService.getSensorsForMap();
            } catch (e) {
                // Fallback to regular sensors endpoint
                const response = await DataService.getSensors();
                sensors = response.content || response || [];
            }

            // Store sensors for heat map data generation
            this.mapSensors = sensors;

            MapController.clearMarkers();
            sensors.forEach(sensor => {
                if (sensor.locationLat && sensor.locationLng) {
                    // Normalize sensor properties for MapController
                    MapController.addSensorMarker({
                        ...sensor,
                        location_lat: sensor.locationLat || sensor.location_lat,
                        location_lng: sensor.locationLng || sensor.location_lng
                    });
                }
            });

            MapController.fitToMarkers();

            // Setup heat map controls
            this.setupMapControls(sensors);
        } catch (error) {
            console.error('Error loading map:', error);
            NotificationSystem.error('Failed to load map');
        }
    }

    /**
     * Setup map controls including heat map toggle
     */
    setupMapControls(sensors) {
        const heatmapToggle = document.getElementById('heatmap-toggle');
        const metricSelect = document.getElementById('heatmap-metric');
        const markersToggle = document.getElementById('markers-toggle');
        const fitBoundsBtn = document.getElementById('map-fit-bounds');
        const legend = document.getElementById('heatmap-legend');
        const legendBar = document.getElementById('legend-bar');

        if (heatmapToggle && !heatmapToggle.dataset.initialized) {
            heatmapToggle.addEventListener('change', (e) => {
                const enabled = e.target.checked;
                metricSelect.disabled = !enabled;
                legend.style.display = enabled ? 'flex' : 'none';

                if (enabled) {
                    // Generate heat map data for the selected metric
                    const metric = metricSelect.value;
                    const normalizedSensors = sensors.map(s => ({
                        ...s,
                        location_lat: s.locationLat || s.location_lat,
                        location_lng: s.locationLng || s.location_lng
                    }));
                    const heatData = MapController.generateHeatmapDataFromSensors(normalizedSensors, metric);
                    MapController.setHeatmapData(heatData);
                    MapController.enableHeatmap();

                    // Update legend gradient
                    legendBar.className = 'legend-bar ' + metric;
                } else {
                    MapController.disableHeatmap();
                }
            });
            heatmapToggle.dataset.initialized = 'true';
        }

        if (metricSelect && !metricSelect.dataset.initialized) {
            metricSelect.addEventListener('change', (e) => {
                const metric = e.target.value;
                const normalizedSensors = sensors.map(s => ({
                    ...s,
                    location_lat: s.locationLat || s.location_lat,
                    location_lng: s.locationLng || s.location_lng
                }));
                const heatData = MapController.generateHeatmapDataFromSensors(normalizedSensors, metric);
                MapController.setHeatmapData(heatData);
                MapController.updateHeatmapForMetric(metric);

                // Update legend gradient
                legendBar.className = 'legend-bar ' + metric;
            });
            metricSelect.dataset.initialized = 'true';
        }

        if (markersToggle && !markersToggle.dataset.initialized) {
            markersToggle.addEventListener('change', (e) => {
                MapController.setMarkersVisible(e.target.checked);
            });
            markersToggle.dataset.initialized = 'true';
        }

        if (fitBoundsBtn && !fitBoundsBtn.dataset.initialized) {
            fitBoundsBtn.addEventListener('click', () => {
                MapController.fitToMarkers();
            });
            fitBoundsBtn.dataset.initialized = 'true';
        }

        const clusteringToggle = document.getElementById('clustering-toggle');
        if (clusteringToggle && !clusteringToggle.dataset.initialized) {
            clusteringToggle.addEventListener('change', (e) => {
                MapController.setClusteringEnabled(e.target.checked);
            });
            clusteringToggle.dataset.initialized = 'true';
        }
    }

    /**
     * Load alerts page
     */
    async loadAlerts() {
        // Setup event listeners
        this.setupAlertsEventListeners();

        // Populate sensor dropdown
        await this.populateAlertsSensorDropdown();

        // Load alerts stats
        await this.loadAlertsStats();

        // Load alerts list
        await this.loadAlertsList();

        // Load alert rules
        await this.loadAlertRules();
    }

    /**
     * Setup alerts page event listeners
     */
    setupAlertsEventListeners() {
        const refreshBtn = document.getElementById('alerts-refresh');
        const createRuleBtn = document.getElementById('create-alert-rule');
        const applyFilterBtn = document.getElementById('alerts-apply-filter');
        const clearFilterBtn = document.getElementById('alerts-clear-filter');
        const selectAllCheckbox = document.getElementById('alerts-select-all');
        const bulkAcknowledgeBtn = document.getElementById('bulk-acknowledge');
        const bulkResolveBtn = document.getElementById('bulk-resolve');

        // Tab navigation
        const tabs = document.querySelectorAll('.alerts-tab');
        tabs.forEach(tab => {
            if (!tab.dataset.initialized) {
                tab.addEventListener('click', () => {
                    tabs.forEach(t => t.classList.remove('active'));
                    tab.classList.add('active');

                    const tabId = tab.dataset.tab;
                    document.querySelectorAll('.alerts-tab-content').forEach(content => {
                        content.classList.toggle('active', content.id === tabId);
                    });
                });
                tab.dataset.initialized = 'true';
            }
        });

        if (refreshBtn && !refreshBtn.dataset.initialized) {
            refreshBtn.addEventListener('click', () => {
                this.loadAlertsStats();
                this.loadAlertsList();
                this.loadAlertRules();
                NotificationSystem.info('Alerts refreshed');
            });
            refreshBtn.dataset.initialized = 'true';
        }

        if (createRuleBtn && !createRuleBtn.dataset.initialized) {
            createRuleBtn.addEventListener('click', () => this.openAlertRuleModal());
            createRuleBtn.dataset.initialized = 'true';
        }

        if (applyFilterBtn && !applyFilterBtn.dataset.initialized) {
            applyFilterBtn.addEventListener('click', () => this.loadAlertsList());
            applyFilterBtn.dataset.initialized = 'true';
        }

        if (clearFilterBtn && !clearFilterBtn.dataset.initialized) {
            clearFilterBtn.addEventListener('click', () => this.clearAlertFilters());
            clearFilterBtn.dataset.initialized = 'true';
        }

        if (selectAllCheckbox && !selectAllCheckbox.dataset.initialized) {
            selectAllCheckbox.addEventListener('change', (e) => this.toggleAllAlerts(e.target.checked));
            selectAllCheckbox.dataset.initialized = 'true';
        }

        if (bulkAcknowledgeBtn && !bulkAcknowledgeBtn.dataset.initialized) {
            bulkAcknowledgeBtn.addEventListener('click', () => this.bulkAcknowledgeAlerts());
            bulkAcknowledgeBtn.dataset.initialized = 'true';
        }

        if (bulkResolveBtn && !bulkResolveBtn.dataset.initialized) {
            bulkResolveBtn.addEventListener('click', () => this.bulkResolveAlerts());
            bulkResolveBtn.dataset.initialized = 'true';
        }

        // Setup alert rule modal events
        this.setupAlertRuleModalEvents();
    }

    /**
     * Setup alert rule modal events
     */
    setupAlertRuleModalEvents() {
        const modal = document.getElementById('alert-rule-modal');
        const closeBtn = document.getElementById('alert-rule-modal-close');
        const cancelBtn = document.getElementById('alert-rule-cancel');
        const form = document.getElementById('alert-rule-form');
        const sensorSelect = document.getElementById('alert-rule-sensor');
        const metricSelect = document.getElementById('alert-rule-metric');

        if (closeBtn && !closeBtn.dataset.initialized) {
            closeBtn.addEventListener('click', () => this.closeAlertRuleModal());
            closeBtn.dataset.initialized = 'true';
        }

        if (cancelBtn && !cancelBtn.dataset.initialized) {
            cancelBtn.addEventListener('click', () => this.closeAlertRuleModal());
            cancelBtn.dataset.initialized = 'true';
        }

        if (modal?.querySelector('.modal-overlay') && !modal.querySelector('.modal-overlay').dataset.initialized) {
            modal.querySelector('.modal-overlay').addEventListener('click', () => this.closeAlertRuleModal());
            modal.querySelector('.modal-overlay').dataset.initialized = 'true';
        }

        if (form && !form.dataset.initialized) {
            form.addEventListener('submit', (e) => this.handleAlertRuleSubmit(e));
            form.dataset.initialized = 'true';
        }

        if (sensorSelect && !sensorSelect.dataset.initialized) {
            sensorSelect.addEventListener('change', async (e) => {
                const sensorId = e.target.value;
                if (sensorId) {
                    await this.populateAlertRuleMetricDropdown(sensorId);
                } else {
                    metricSelect.innerHTML = '<option value="">Select metric...</option>';
                }
            });
            sensorSelect.dataset.initialized = 'true';
        }
    }

    /**
     * Populate alerts sensor dropdown
     */
    async populateAlertsSensorDropdown() {
        const select = document.getElementById('alerts-sensor-filter');
        const ruleSelect = document.getElementById('alert-rule-sensor');
        if (!select && !ruleSelect) return;

        try {
            const response = await DataService.getSensors();
            const sensors = response.content || response || [];

            const options = '<option value="">All Sensors</option>' +
                sensors.map(sensor =>
                    `<option value="${sensor.id}">${sensor.name} (${(sensor.type || '').replace('_', ' ')})</option>`
                ).join('');

            if (select) select.innerHTML = options;
            if (ruleSelect) {
                ruleSelect.innerHTML = '<option value="">Select sensor...</option>' +
                    sensors.map(sensor =>
                        `<option value="${sensor.id}">${sensor.name}</option>`
                    ).join('');
            }
        } catch (error) {
            console.error('Error loading sensors:', error);
        }
    }

    /**
     * Load alerts statistics
     */
    async loadAlertsStats() {
        try {
            const stats = await DataService.getAlertStats();

            document.getElementById('alerts-stat-critical').textContent = stats.critical || 0;
            document.getElementById('alerts-stat-high').textContent = stats.high || 0;
            document.getElementById('alerts-stat-medium').textContent = stats.medium || 0;
            document.getElementById('alerts-stat-low').textContent = stats.low || 0;
        } catch (error) {
            console.error('Error loading alert stats:', error);
            // Set to 0 on error
            document.getElementById('alerts-stat-critical').textContent = '0';
            document.getElementById('alerts-stat-high').textContent = '0';
            document.getElementById('alerts-stat-medium').textContent = '0';
            document.getElementById('alerts-stat-low').textContent = '0';
        }
    }

    /**
     * Load alerts list
     */
    async loadAlertsList() {
        const tbody = document.getElementById('alerts-table-body');
        if (!tbody) return;

        const status = document.getElementById('alerts-status-filter')?.value || '';
        const severity = document.getElementById('alerts-severity-filter')?.value || '';
        const sensorId = document.getElementById('alerts-sensor-filter')?.value || '';
        const dateRange = document.getElementById('alerts-date-filter')?.value || 'all';

        try {
            const params = { size: 50 };
            if (status) params.status = status;
            if (severity) params.severity = severity;
            if (sensorId) params.sensorId = sensorId;

            // Calculate date range
            if (dateRange !== 'all') {
                const now = new Date();
                let start = new Date();
                switch (dateRange) {
                    case '24h':
                        start.setDate(now.getDate() - 1);
                        break;
                    case '7d':
                        start.setDate(now.getDate() - 7);
                        break;
                    case '30d':
                        start.setDate(now.getDate() - 30);
                        break;
                }
                params.startTime = start.toISOString();
                params.endTime = now.toISOString();
            }

            const response = await DataService.getAlerts(params);
            const alerts = response.content || response || [];

            if (alerts.length === 0) {
                tbody.innerHTML = `
                    <tr class="empty-row">
                        <td colspan="8">No alerts found matching the current filters.</td>
                    </tr>
                `;
                return;
            }

            tbody.innerHTML = alerts.map(alert => this.renderAlertRow(alert)).join('');

            // Setup row event listeners
            this.setupAlertRowListeners();

        } catch (error) {
            console.error('Error loading alerts:', error);
            tbody.innerHTML = `
                <tr class="empty-row">
                    <td colspan="8">Error loading alerts. Please try again.</td>
                </tr>
            `;
        }
    }

    /**
     * Render alert table row
     */
    renderAlertRow(alert) {
        const severityClass = (alert.severity || 'low').toLowerCase();
        const statusClass = (alert.status || 'active').toLowerCase();
        const canAcknowledge = alert.status === 'ACTIVE';
        const canResolve = alert.status === 'ACTIVE' || alert.status === 'ACKNOWLEDGED';

        return `
            <tr data-alert-id="${alert.id}">
                <td class="checkbox-col">
                    <input type="checkbox" class="alert-checkbox" data-id="${alert.id}">
                </td>
                <td>
                    <span class="severity-badge ${severityClass}">
                        ${alert.severity}
                    </span>
                </td>
                <td>
                    <strong>${alert.message || 'Alert triggered'}</strong>
                    ${alert.description ? `<br><small class="text-muted">${alert.description}</small>` : ''}
                </td>
                <td>${alert.sensorName || alert.sensor?.name || '--'}</td>
                <td>
                    ${alert.actualValue != null ? alert.actualValue.toFixed(2) : '--'}
                    ${alert.thresholdValue ? `<br><small class="text-muted">Threshold: ${alert.thresholdValue}</small>` : ''}
                </td>
                <td>
                    <span class="alert-status-badge ${statusClass}">
                        ${alert.status}
                    </span>
                </td>
                <td>${formatRelativeTime(alert.triggeredAt || alert.createdAt)}</td>
                <td>
                    <div class="alert-actions">
                        ${canAcknowledge ? `
                            <button class="alert-action-btn acknowledge" data-action="acknowledge" data-id="${alert.id}" title="Acknowledge">
                                <i class="fas fa-check"></i>
                            </button>
                        ` : ''}
                        ${canResolve ? `
                            <button class="alert-action-btn resolve" data-action="resolve" data-id="${alert.id}" title="Resolve">
                                <i class="fas fa-check-double"></i>
                            </button>
                        ` : ''}
                        <button class="alert-action-btn view" data-action="view" data-id="${alert.id}" title="View Details">
                            <i class="fas fa-eye"></i>
                        </button>
                    </div>
                </td>
            </tr>
        `;
    }

    /**
     * Setup alert row event listeners
     */
    setupAlertRowListeners() {
        const actionBtns = document.querySelectorAll('.alert-action-btn');
        const checkboxes = document.querySelectorAll('.alert-checkbox');

        actionBtns.forEach(btn => {
            btn.addEventListener('click', async () => {
                const action = btn.dataset.action;
                const alertId = btn.dataset.id;

                switch (action) {
                    case 'acknowledge':
                        await this.acknowledgeAlert(alertId);
                        break;
                    case 'resolve':
                        await this.resolveAlert(alertId);
                        break;
                    case 'view':
                        this.viewAlertDetails(alertId);
                        break;
                }
            });
        });

        checkboxes.forEach(checkbox => {
            checkbox.addEventListener('change', () => this.updateBulkActionsVisibility());
        });
    }

    /**
     * Acknowledge alert
     */
    async acknowledgeAlert(alertId) {
        try {
            await DataService.acknowledgeAlert(alertId);
            NotificationSystem.success('Alert acknowledged');
            await this.loadAlertsList();
            await this.loadAlertsStats();
        } catch (error) {
            console.error('Error acknowledging alert:', error);
            NotificationSystem.error('Failed to acknowledge alert');
        }
    }

    /**
     * Resolve alert
     */
    async resolveAlert(alertId) {
        try {
            await DataService.resolveAlert(alertId);
            NotificationSystem.success('Alert resolved');
            await this.loadAlertsList();
            await this.loadAlertsStats();
        } catch (error) {
            console.error('Error resolving alert:', error);
            NotificationSystem.error('Failed to resolve alert');
        }
    }

    /**
     * View alert details
     */
    viewAlertDetails(alertId) {
        // For now, just show a notification with the ID
        NotificationSystem.info(`Viewing alert ${alertId}`);
        // TODO: Implement alert details modal
    }

    /**
     * Toggle all alerts selection
     */
    toggleAllAlerts(checked) {
        const checkboxes = document.querySelectorAll('.alert-checkbox');
        checkboxes.forEach(checkbox => checkbox.checked = checked);
        this.updateBulkActionsVisibility();
    }

    /**
     * Update bulk actions visibility
     */
    updateBulkActionsVisibility() {
        const checkboxes = document.querySelectorAll('.alert-checkbox:checked');
        const bulkActions = document.getElementById('alerts-bulk-actions');
        if (bulkActions) {
            bulkActions.style.display = checkboxes.length > 0 ? 'flex' : 'none';
        }
    }

    /**
     * Bulk acknowledge alerts
     */
    async bulkAcknowledgeAlerts() {
        const checkboxes = document.querySelectorAll('.alert-checkbox:checked');
        const ids = Array.from(checkboxes).map(cb => cb.dataset.id);

        if (ids.length === 0) return;

        try {
            NotificationSystem.info(`Acknowledging ${ids.length} alerts...`);

            for (const id of ids) {
                await DataService.acknowledgeAlert(id);
            }

            NotificationSystem.success(`${ids.length} alerts acknowledged`);
            document.getElementById('alerts-select-all').checked = false;
            await this.loadAlertsList();
            await this.loadAlertsStats();
        } catch (error) {
            console.error('Error bulk acknowledging alerts:', error);
            NotificationSystem.error('Failed to acknowledge some alerts');
        }
    }

    /**
     * Bulk resolve alerts
     */
    async bulkResolveAlerts() {
        const checkboxes = document.querySelectorAll('.alert-checkbox:checked');
        const ids = Array.from(checkboxes).map(cb => cb.dataset.id);

        if (ids.length === 0) return;

        try {
            NotificationSystem.info(`Resolving ${ids.length} alerts...`);

            for (const id of ids) {
                await DataService.resolveAlert(id);
            }

            NotificationSystem.success(`${ids.length} alerts resolved`);
            document.getElementById('alerts-select-all').checked = false;
            await this.loadAlertsList();
            await this.loadAlertsStats();
        } catch (error) {
            console.error('Error bulk resolving alerts:', error);
            NotificationSystem.error('Failed to resolve some alerts');
        }
    }

    /**
     * Clear alert filters
     */
    clearAlertFilters() {
        document.getElementById('alerts-status-filter').value = '';
        document.getElementById('alerts-severity-filter').value = '';
        document.getElementById('alerts-sensor-filter').value = '';
        document.getElementById('alerts-date-filter').value = 'all';
        this.loadAlertsList();
    }

    // ==========================================
    // Alert Rules Methods
    // ==========================================

    /**
     * Load alert rules
     */
    async loadAlertRules() {
        const tbody = document.getElementById('alert-rules-table-body');
        if (!tbody) return;

        try {
            const response = await DataService.getAlertRules();
            const rules = response.content || response || [];

            if (rules.length === 0) {
                tbody.innerHTML = `
                    <tr class="empty-row">
                        <td colspan="8">No alert rules configured. Create a new rule to get started.</td>
                    </tr>
                `;
                return;
            }

            tbody.innerHTML = rules.map(rule => this.renderAlertRuleRow(rule)).join('');

            // Setup rule row event listeners
            this.setupAlertRuleRowListeners();

        } catch (error) {
            console.error('Error loading alert rules:', error);
            tbody.innerHTML = `
                <tr class="empty-row">
                    <td colspan="8">Error loading alert rules. Please try again.</td>
                </tr>
            `;
        }
    }

    /**
     * Render alert rule table row
     */
    renderAlertRuleRow(rule) {
        const conditionMap = {
            'GREATER_THAN': '>',
            'LESS_THAN': '<',
            'GREATER_THAN_OR_EQUAL': '>=',
            'LESS_THAN_OR_EQUAL': '<=',
            'EQUALS': '=',
            'NOT_EQUALS': '!='
        };

        const severityClass = (rule.severity || 'medium').toLowerCase();
        const statusClass = rule.enabled ? 'enabled' : 'disabled';

        return `
            <tr data-rule-id="${rule.id}">
                <td><strong>${rule.name}</strong></td>
                <td>${rule.sensorName || rule.sensor?.name || '--'}</td>
                <td>${rule.metricType || rule.metric || '--'}</td>
                <td class="condition-display">${conditionMap[rule.comparisonOperator] || rule.comparisonOperator}</td>
                <td class="threshold-display">${rule.thresholdValue != null ? rule.thresholdValue : '--'}</td>
                <td>
                    <span class="severity-badge ${severityClass}">
                        ${rule.severity}
                    </span>
                </td>
                <td>
                    <span class="rule-status ${statusClass}">
                        ${rule.enabled ? 'Enabled' : 'Disabled'}
                    </span>
                </td>
                <td>
                    <div class="alert-actions">
                        <button class="rule-action-btn edit" data-action="edit" data-id="${rule.id}" title="Edit">
                            <i class="fas fa-edit"></i>
                        </button>
                        <button class="rule-action-btn toggle" data-action="toggle" data-id="${rule.id}" title="${rule.enabled ? 'Disable' : 'Enable'}">
                            <i class="fas fa-${rule.enabled ? 'pause' : 'play'}"></i>
                        </button>
                        <button class="rule-action-btn delete" data-action="delete" data-id="${rule.id}" title="Delete">
                            <i class="fas fa-trash"></i>
                        </button>
                    </div>
                </td>
            </tr>
        `;
    }

    /**
     * Setup alert rule row event listeners
     */
    setupAlertRuleRowListeners() {
        const actionBtns = document.querySelectorAll('.rule-action-btn');

        actionBtns.forEach(btn => {
            btn.addEventListener('click', async () => {
                const action = btn.dataset.action;
                const ruleId = btn.dataset.id;

                switch (action) {
                    case 'edit':
                        await this.openAlertRuleModal(ruleId);
                        break;
                    case 'toggle':
                        await this.toggleAlertRule(ruleId);
                        break;
                    case 'delete':
                        await this.deleteAlertRule(ruleId);
                        break;
                }
            });
        });
    }

    /**
     * Open alert rule modal
     */
    async openAlertRuleModal(ruleId = null) {
        this.editingAlertRuleId = ruleId;
        const modal = document.getElementById('alert-rule-modal');
        const title = document.getElementById('alert-rule-modal-title');
        const form = document.getElementById('alert-rule-form');

        if (!modal || !form) return;

        // Reset form
        form.reset();
        document.getElementById('alert-rule-form-error')?.classList.add('hidden');

        // Populate sensor dropdown for the modal
        await this.populateAlertsSensorDropdown();

        if (ruleId) {
            // Edit mode
            title.textContent = 'Edit Alert Rule';
            await this.loadAlertRuleForEdit(ruleId);
        } else {
            // Create mode
            title.textContent = 'Create Alert Rule';
            document.getElementById('alert-rule-id').value = '';
        }

        modal.classList.add('active');
    }

    /**
     * Close alert rule modal
     */
    closeAlertRuleModal() {
        const modal = document.getElementById('alert-rule-modal');
        if (modal) {
            modal.classList.remove('active');
            this.editingAlertRuleId = null;
        }
    }

    /**
     * Load alert rule for editing
     */
    async loadAlertRuleForEdit(ruleId) {
        try {
            const rule = await DataService.getAlertRuleById(ruleId);

            document.getElementById('alert-rule-id').value = rule.id;
            document.getElementById('alert-rule-name').value = rule.name || '';
            document.getElementById('alert-rule-sensor').value = rule.sensorId || rule.sensor?.id || '';
            document.getElementById('alert-rule-condition').value = rule.comparisonOperator || 'GREATER_THAN';
            document.getElementById('alert-rule-threshold').value = rule.thresholdValue || '';
            document.getElementById('alert-rule-severity').value = rule.severity || 'MEDIUM';
            document.getElementById('alert-rule-message').value = rule.messageTemplate || '';
            document.getElementById('alert-rule-cooldown').value = rule.cooldownMinutes || 15;
            document.getElementById('alert-rule-status').value = rule.enabled ? 'true' : 'false';
            document.getElementById('alert-rule-description').value = rule.description || '';

            // Load metric dropdown after sensor is set
            if (rule.sensorId || rule.sensor?.id) {
                await this.populateAlertRuleMetricDropdown(rule.sensorId || rule.sensor?.id);
                document.getElementById('alert-rule-metric').value = rule.metricType || rule.metric || '';
            }
        } catch (error) {
            console.error('Error loading alert rule:', error);
            NotificationSystem.error('Failed to load alert rule');
            this.closeAlertRuleModal();
        }
    }

    /**
     * Populate alert rule metric dropdown
     */
    async populateAlertRuleMetricDropdown(sensorId) {
        const select = document.getElementById('alert-rule-metric');
        if (!select) return;

        select.innerHTML = '<option value="">Loading metrics...</option>';

        try {
            const metrics = await DataService.getSensorMetrics(sensorId);

            select.innerHTML = '<option value="">Select metric...</option>';
            metrics.forEach(metric => {
                const option = document.createElement('option');
                option.value = metric;
                option.textContent = metric;
                select.appendChild(option);
            });
        } catch (error) {
            console.error('Error loading metrics:', error);
            select.innerHTML = '<option value="">No metrics available</option>';
        }
    }

    /**
     * Handle alert rule form submission
     */
    async handleAlertRuleSubmit(e) {
        e.preventDefault();

        const submitBtn = document.getElementById('alert-rule-submit');
        const errorDiv = document.getElementById('alert-rule-form-error');

        submitBtn.disabled = true;
        submitBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Saving...';
        errorDiv?.classList.add('hidden');

        const ruleData = {
            name: document.getElementById('alert-rule-name').value.trim(),
            sensorId: parseInt(document.getElementById('alert-rule-sensor').value),
            metricType: document.getElementById('alert-rule-metric').value,
            comparisonOperator: document.getElementById('alert-rule-condition').value,
            thresholdValue: parseFloat(document.getElementById('alert-rule-threshold').value),
            severity: document.getElementById('alert-rule-severity').value,
            messageTemplate: document.getElementById('alert-rule-message').value.trim() || null,
            cooldownMinutes: parseInt(document.getElementById('alert-rule-cooldown').value) || 15,
            enabled: document.getElementById('alert-rule-status').value === 'true',
            description: document.getElementById('alert-rule-description').value.trim() || null
        };

        try {
            if (this.editingAlertRuleId) {
                await DataService.updateAlertRule(this.editingAlertRuleId, ruleData);
                NotificationSystem.success('Alert rule updated successfully');
            } else {
                await DataService.createAlertRule(ruleData);
                NotificationSystem.success('Alert rule created successfully');
            }

            this.closeAlertRuleModal();
            await this.loadAlertRules();

        } catch (error) {
            console.error('Error saving alert rule:', error);
            errorDiv.textContent = error.message || 'Failed to save alert rule. Please try again.';
            errorDiv?.classList.remove('hidden');
        } finally {
            submitBtn.disabled = false;
            submitBtn.innerHTML = '<i class="fas fa-save"></i> Save Rule';
        }
    }

    /**
     * Toggle alert rule enabled/disabled
     */
    async toggleAlertRule(ruleId) {
        try {
            await DataService.toggleAlertRule(ruleId);
            NotificationSystem.success('Alert rule status updated');
            await this.loadAlertRules();
        } catch (error) {
            console.error('Error toggling alert rule:', error);
            NotificationSystem.error('Failed to update alert rule status');
        }
    }

    /**
     * Delete alert rule
     */
    async deleteAlertRule(ruleId) {
        if (!confirm('Are you sure you want to delete this alert rule?')) {
            return;
        }

        try {
            await DataService.deleteAlertRule(ruleId);
            NotificationSystem.success('Alert rule deleted');
            await this.loadAlertRules();
        } catch (error) {
            console.error('Error deleting alert rule:', error);
            NotificationSystem.error('Failed to delete alert rule');
        }
    }

    /**
     * Load reports page
     */
    async loadReports() {
        // Setup event listeners
        this.setupReportsEventListeners();

        // Populate sensor dropdown in form
        await this.populateReportsSensorDropdown();

        // Load reports list
        await this.loadReportsList();
    }

    /**
     * Setup reports page event listeners
     */
    setupReportsEventListeners() {
        const generateBtn = document.getElementById('generate-report');
        const refreshBtn = document.getElementById('reports-refresh');
        const closeBtn = document.getElementById('close-report-generator');
        const cancelBtn = document.getElementById('cancel-report');
        const reportForm = document.getElementById('report-form');
        const statusFilter = document.getElementById('reports-status-filter');
        const quickReportBtns = document.querySelectorAll('.quick-report-btn');

        if (generateBtn && !generateBtn.dataset.initialized) {
            generateBtn.addEventListener('click', () => this.showReportGenerator());
            generateBtn.dataset.initialized = 'true';
        }

        if (refreshBtn && !refreshBtn.dataset.initialized) {
            refreshBtn.addEventListener('click', () => this.loadReportsList());
            refreshBtn.dataset.initialized = 'true';
        }

        if (closeBtn && !closeBtn.dataset.initialized) {
            closeBtn.addEventListener('click', () => this.hideReportGenerator());
            closeBtn.dataset.initialized = 'true';
        }

        if (cancelBtn && !cancelBtn.dataset.initialized) {
            cancelBtn.addEventListener('click', () => this.hideReportGenerator());
            cancelBtn.dataset.initialized = 'true';
        }

        if (reportForm && !reportForm.dataset.initialized) {
            reportForm.addEventListener('submit', (e) => this.handleReportSubmit(e));
            reportForm.dataset.initialized = 'true';
        }

        if (statusFilter && !statusFilter.dataset.initialized) {
            statusFilter.addEventListener('change', () => this.loadReportsList());
            statusFilter.dataset.initialized = 'true';
        }

        quickReportBtns.forEach(btn => {
            if (!btn.dataset.initialized) {
                btn.addEventListener('click', () => {
                    const type = btn.dataset.type;
                    const format = btn.dataset.format;
                    this.createQuickReport(type, format);
                });
                btn.dataset.initialized = 'true';
            }
        });
    }

    /**
     * Populate reports sensor dropdown
     */
    async populateReportsSensorDropdown() {
        const select = document.getElementById('report-sensor');
        if (!select) return;

        try {
            const response = await DataService.getSensors();
            const sensors = response.content || response || [];

            select.innerHTML = '<option value="">All Sensors</option>';
            sensors.forEach(sensor => {
                const option = document.createElement('option');
                option.value = sensor.id;
                option.textContent = `${sensor.name} (${(sensor.type || '').replace('_', ' ')})`;
                select.appendChild(option);
            });
        } catch (error) {
            console.error('Error loading sensors:', error);
        }
    }

    /**
     * Show report generator form
     */
    showReportGenerator() {
        const generator = document.getElementById('report-generator');
        if (generator) {
            generator.style.display = 'block';
            generator.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }
    }

    /**
     * Hide report generator form
     */
    hideReportGenerator() {
        const generator = document.getElementById('report-generator');
        const form = document.getElementById('report-form');
        if (generator) generator.style.display = 'none';
        if (form) form.reset();
    }

    /**
     * Handle report form submission
     */
    async handleReportSubmit(e) {
        e.preventDefault();

        const name = document.getElementById('report-name')?.value;
        const reportType = document.getElementById('report-type')?.value;
        const format = document.getElementById('report-format')?.value;
        const sensorId = document.getElementById('report-sensor')?.value || null;
        const periodStart = document.getElementById('report-start')?.value;
        const periodEnd = document.getElementById('report-end')?.value;
        const description = document.getElementById('report-description')?.value;
        const includeStatistics = document.getElementById('report-include-stats')?.checked;
        const includeCharts = document.getElementById('report-include-charts')?.checked;
        const includeAlerts = document.getElementById('report-include-alerts')?.checked;
        const includeRawData = document.getElementById('report-include-raw')?.checked;

        if (!name || !reportType || !format) {
            NotificationSystem.warning('Please fill in all required fields');
            return;
        }

        try {
            const reportData = {
                name,
                reportType,
                format,
                description: description || null,
                sensorId: sensorId || null,
                periodStart: periodStart ? new Date(periodStart).toISOString() : null,
                periodEnd: periodEnd ? new Date(periodEnd).toISOString() : null,
                includeStatistics,
                includeCharts,
                includeAlerts,
                includeRawData
            };

            NotificationSystem.info('Generating report...');
            await DataService.createReport(reportData);

            NotificationSystem.success('Report generation started');
            this.hideReportGenerator();

            // Refresh list after a short delay
            setTimeout(() => this.loadReportsList(), 1000);

        } catch (error) {
            console.error('Error creating report:', error);
            NotificationSystem.error('Failed to create report');
        }
    }

    /**
     * Create quick report
     */
    async createQuickReport(type, format) {
        try {
            NotificationSystem.info(`Generating ${type.replace('_', ' ')} report...`);
            await DataService.createQuickReport(type, format);
            NotificationSystem.success('Report generation started');

            // Refresh list after a short delay
            setTimeout(() => this.loadReportsList(), 1000);
        } catch (error) {
            console.error('Error creating quick report:', error);
            NotificationSystem.error('Failed to create report');
        }
    }

    /**
     * Load reports list
     */
    async loadReportsList() {
        const tbody = document.getElementById('reports-table-body');
        if (!tbody) return;

        const statusFilter = document.getElementById('reports-status-filter')?.value || '';

        try {
            const params = { size: 20 };
            if (statusFilter) params.status = statusFilter;

            const response = await DataService.getReports(params);
            const reports = response.content || response || [];

            if (reports.length === 0) {
                tbody.innerHTML = `
                    <tr class="empty-row">
                        <td colspan="7">No reports found. Create a new report to get started.</td>
                    </tr>
                `;
                return;
            }

            tbody.innerHTML = reports.map(report => this.renderReportRow(report)).join('');

            // Add event listeners to action buttons
            this.setupReportActionListeners();

        } catch (error) {
            console.error('Error loading reports:', error);
            tbody.innerHTML = `
                <tr class="empty-row">
                    <td colspan="7">Error loading reports. Please try again.</td>
                </tr>
            `;
        }
    }

    /**
     * Render report table row
     */
    renderReportRow(report) {
        const statusClass = (report.status || 'pending').toLowerCase();
        const statusIcon = this.getReportStatusIcon(report.status);
        const isDownloadable = report.downloadable && report.status === 'COMPLETED';

        return `
            <tr data-report-id="${report.id}">
                <td>
                    <strong>${report.name}</strong>
                    ${report.sensorName ? `<br><small class="text-muted">${report.sensorName}</small>` : ''}
                </td>
                <td>${report.reportTypeDisplay || report.reportType}</td>
                <td>${report.formatDisplay || report.format}</td>
                <td>
                    <span class="report-status ${statusClass}">
                        ${statusIcon}
                        ${report.statusDisplay || report.status}
                    </span>
                </td>
                <td>${report.fileSizeFormatted || '--'}</td>
                <td>${formatDate(report.createdAt, 'MMM DD HH:mm')}</td>
                <td>
                    <div class="report-actions">
                        <button class="btn-icon download"
                                data-action="download"
                                data-id="${report.id}"
                                ${!isDownloadable ? 'disabled' : ''}
                                title="Download">
                            <i class="fas fa-download"></i>
                        </button>
                        <button class="btn-icon delete"
                                data-action="delete"
                                data-id="${report.id}"
                                title="Delete">
                            <i class="fas fa-trash"></i>
                        </button>
                    </div>
                </td>
            </tr>
        `;
    }

    /**
     * Get status icon for report
     */
    getReportStatusIcon(status) {
        switch (status) {
            case 'PENDING':
                return '<i class="fas fa-clock"></i>';
            case 'GENERATING':
                return '<i class="fas fa-spinner fa-spin"></i>';
            case 'COMPLETED':
                return '<i class="fas fa-check"></i>';
            case 'FAILED':
                return '<i class="fas fa-times"></i>';
            case 'EXPIRED':
                return '<i class="fas fa-hourglass-end"></i>';
            default:
                return '';
        }
    }

    /**
     * Setup report action button listeners
     */
    setupReportActionListeners() {
        const downloadBtns = document.querySelectorAll('[data-action="download"]');
        const deleteBtns = document.querySelectorAll('[data-action="delete"]');

        downloadBtns.forEach(btn => {
            btn.addEventListener('click', () => {
                const reportId = btn.dataset.id;
                this.downloadReport(reportId);
            });
        });

        deleteBtns.forEach(btn => {
            btn.addEventListener('click', () => {
                const reportId = btn.dataset.id;
                this.deleteReport(reportId);
            });
        });
    }

    /**
     * Download report
     */
    downloadReport(reportId) {
        const downloadUrl = DataService.getReportDownloadUrl(reportId);
        const token = localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);

        // Create a temporary link to download with auth
        const link = document.createElement('a');
        link.href = `${downloadUrl}?token=${encodeURIComponent(token)}`;
        link.target = '_blank';
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);

        NotificationSystem.info('Downloading report...');
    }

    /**
     * Delete report
     */
    async deleteReport(reportId) {
        if (!confirm('Are you sure you want to delete this report?')) {
            return;
        }

        try {
            await DataService.deleteReport(reportId);
            NotificationSystem.success('Report deleted');
            await this.loadReportsList();
        } catch (error) {
            console.error('Error deleting report:', error);
            NotificationSystem.error('Failed to delete report');
        }
    }

    /**
     * Load history page
     */
    async loadHistoryPage() {
        // Populate sensor dropdown
        await this.populateSensorDropdown();

        // Setup event listeners if not already done
        this.setupHistoryEventListeners();

        // Set default date range (last 24 hours)
        this.setDefaultDateRange('24h');
    }

    /**
     * Setup history page event listeners
     */
    setupHistoryEventListeners() {
        const sensorSelect = document.getElementById('history-sensor');
        const metricSelect = document.getElementById('history-metric');
        const loadBtn = document.getElementById('history-load');
        const resetBtn = document.getElementById('history-reset');
        const exportBtn = document.getElementById('history-export-csv');

        // Remove existing listeners by cloning and replacing
        if (sensorSelect && !sensorSelect.dataset.initialized) {
            sensorSelect.addEventListener('change', async (e) => {
                const sensorId = e.target.value;
                if (sensorId) {
                    await this.populateMetricDropdown(sensorId);
                } else {
                    metricSelect.innerHTML = '<option value="">Select a metric...</option>';
                    metricSelect.disabled = true;
                }
            });
            sensorSelect.dataset.initialized = 'true';
        }

        if (loadBtn && !loadBtn.dataset.initialized) {
            loadBtn.addEventListener('click', () => this.loadHistoricalData());
            loadBtn.dataset.initialized = 'true';
        }

        if (resetBtn && !resetBtn.dataset.initialized) {
            resetBtn.addEventListener('click', () => this.resetHistoryFilters());
            resetBtn.dataset.initialized = 'true';
        }

        if (exportBtn && !exportBtn.dataset.initialized) {
            exportBtn.addEventListener('click', () => this.exportHistoryCSV());
            exportBtn.dataset.initialized = 'true';
        }

        // Quick range buttons
        document.querySelectorAll('.quick-range-btn').forEach(btn => {
            if (!btn.dataset.initialized) {
                btn.addEventListener('click', (e) => {
                    document.querySelectorAll('.quick-range-btn').forEach(b => b.classList.remove('active'));
                    e.target.classList.add('active');
                    this.setDefaultDateRange(e.target.dataset.range);
                });
                btn.dataset.initialized = 'true';
            }
        });

        // Zoom controls
        const zoomInBtn = document.getElementById('history-zoom-in');
        const zoomOutBtn = document.getElementById('history-zoom-out');
        const resetZoomBtn = document.getElementById('history-reset-zoom');

        if (zoomInBtn && !zoomInBtn.dataset.initialized) {
            zoomInBtn.addEventListener('click', () => this.zoomHistoryChart('in'));
            zoomInBtn.dataset.initialized = 'true';
        }

        if (zoomOutBtn && !zoomOutBtn.dataset.initialized) {
            zoomOutBtn.addEventListener('click', () => this.zoomHistoryChart('out'));
            zoomOutBtn.dataset.initialized = 'true';
        }

        if (resetZoomBtn && !resetZoomBtn.dataset.initialized) {
            resetZoomBtn.addEventListener('click', () => this.resetHistoryChartZoom());
            resetZoomBtn.dataset.initialized = 'true';
        }
    }

    /**
     * Populate sensor dropdown
     */
    async populateSensorDropdown() {
        const select = document.getElementById('history-sensor');
        if (!select) return;

        try {
            const response = await DataService.getSensors();
            const sensors = response.content || response || [];

            select.innerHTML = '<option value="">Select a sensor...</option>';
            sensors.forEach(sensor => {
                const option = document.createElement('option');
                option.value = sensor.id;
                option.textContent = `${sensor.name} (${(sensor.type || '').replace('_', ' ')})`;
                select.appendChild(option);
            });
        } catch (error) {
            console.error('Error loading sensors:', error);
            NotificationSystem.error('Failed to load sensors');
        }
    }

    /**
     * Populate metric dropdown based on sensor
     */
    async populateMetricDropdown(sensorId) {
        const select = document.getElementById('history-metric');
        if (!select) return;

        select.innerHTML = '<option value="">Loading metrics...</option>';
        select.disabled = true;

        try {
            const metrics = await DataService.getSensorMetrics(sensorId);

            select.innerHTML = '<option value="">All metrics</option>';
            metrics.forEach(metric => {
                const option = document.createElement('option');
                option.value = metric;
                option.textContent = metric;
                select.appendChild(option);
            });
            select.disabled = false;
        } catch (error) {
            console.error('Error loading metrics:', error);
            select.innerHTML = '<option value="">All metrics</option>';
            select.disabled = false;
        }
    }

    /**
     * Set default date range
     */
    setDefaultDateRange(range) {
        const startInput = document.getElementById('history-start');
        const endInput = document.getElementById('history-end');

        if (!startInput || !endInput) return;

        const now = new Date();
        let start = new Date();

        switch (range) {
            case '1h':
                start.setHours(now.getHours() - 1);
                break;
            case '6h':
                start.setHours(now.getHours() - 6);
                break;
            case '24h':
                start.setDate(now.getDate() - 1);
                break;
            case '7d':
                start.setDate(now.getDate() - 7);
                break;
            case '30d':
                start.setDate(now.getDate() - 30);
                break;
            default:
                start.setDate(now.getDate() - 1);
        }

        // Format for datetime-local input
        const formatForInput = (date) => {
            const year = date.getFullYear();
            const month = String(date.getMonth() + 1).padStart(2, '0');
            const day = String(date.getDate()).padStart(2, '0');
            const hours = String(date.getHours()).padStart(2, '0');
            const minutes = String(date.getMinutes()).padStart(2, '0');
            return `${year}-${month}-${day}T${hours}:${minutes}`;
        };

        startInput.value = formatForInput(start);
        endInput.value = formatForInput(now);
    }

    /**
     * Load historical data
     */
    async loadHistoricalData(page = 0) {
        const sensorId = document.getElementById('history-sensor')?.value;
        const metric = document.getElementById('history-metric')?.value;
        const startTime = document.getElementById('history-start')?.value;
        const endTime = document.getElementById('history-end')?.value;

        if (!sensorId) {
            NotificationSystem.warning('Please select a sensor');
            return;
        }

        // Show loading state
        this.showHistoryLoading();

        try {
            const params = {
                sensorId: sensorId,
                page: page,
                size: 100
            };

            if (metric) params.metric = metric;
            if (startTime) params.startTime = new Date(startTime).toISOString();
            if (endTime) params.endTime = new Date(endTime).toISOString();

            const response = await DataService.getHistoricalData(params);
            const data = response.content || [];
            this.historyData = data;
            this.historyPageInfo = response;

            // Update chart
            this.updateHistoryChart(data, metric);

            // Update table
            this.updateHistoryTable(data);

            // Update pagination
            this.updateHistoryPagination(response);

            // Load and display statistics
            if (metric && startTime && endTime) {
                await this.loadHistoryStats(sensorId, metric, startTime, endTime);
            } else {
                // Calculate stats from loaded data
                this.calculateAndDisplayStats(data);
            }

            // Update chart title
            const sensorSelect = document.getElementById('history-sensor');
            const sensorName = sensorSelect.options[sensorSelect.selectedIndex]?.text || 'Sensor';
            document.getElementById('history-chart-title').textContent =
                `${sensorName} - ${metric || 'All Metrics'}`;

            if (data.length === 0) {
                NotificationSystem.info('No data found for the selected criteria');
            }

        } catch (error) {
            console.error('Error loading historical data:', error);
            NotificationSystem.error('Failed to load historical data');
            this.hideHistoryLoading();
        }
    }

    /**
     * Load statistics from API
     */
    async loadHistoryStats(sensorId, metric, startTime, endTime) {
        try {
            const stats = await DataService.getSensorDataStats(sensorId, metric, startTime, endTime);
            this.displayHistoryStats(stats);
        } catch (error) {
            // Calculate from local data
            this.calculateAndDisplayStats(this.historyData);
        }
    }

    /**
     * Calculate and display statistics from local data
     */
    calculateAndDisplayStats(data) {
        if (!data || data.length === 0) {
            document.getElementById('history-stats').style.display = 'none';
            return;
        }

        const values = data.map(d => d.sensorValue || d.value || 0).filter(v => !isNaN(v));

        if (values.length === 0) {
            document.getElementById('history-stats').style.display = 'none';
            return;
        }

        const sum = values.reduce((a, b) => a + b, 0);
        const avg = sum / values.length;
        const min = Math.min(...values);
        const max = Math.max(...values);

        // Standard deviation
        const squareDiffs = values.map(v => Math.pow(v - avg, 2));
        const avgSquareDiff = squareDiffs.reduce((a, b) => a + b, 0) / values.length;
        const stdDev = Math.sqrt(avgSquareDiff);

        this.displayHistoryStats({
            count: values.length,
            min: min,
            max: max,
            avg: avg,
            stdDev: stdDev
        });
    }

    /**
     * Display history statistics
     */
    displayHistoryStats(stats) {
        const statsContainer = document.getElementById('history-stats');
        if (!statsContainer) return;

        document.getElementById('stat-count').textContent = stats.count || 0;
        document.getElementById('stat-min').textContent = (stats.min || 0).toFixed(2);
        document.getElementById('stat-max').textContent = (stats.max || 0).toFixed(2);
        document.getElementById('stat-avg').textContent = (stats.avg || 0).toFixed(2);
        document.getElementById('stat-stddev').textContent = (stats.stdDev || 0).toFixed(2);

        statsContainer.style.display = 'block';
    }

    /**
     * Update history chart
     */
    updateHistoryChart(data, metric) {
        const ctx = document.getElementById('history-chart');
        if (!ctx) return;

        // Sort data by timestamp
        const sortedData = [...data].sort((a, b) =>
            new Date(a.recordedAt || a.timestamp) - new Date(b.recordedAt || b.timestamp)
        );

        const labels = sortedData.map(d => {
            const date = new Date(d.recordedAt || d.timestamp);
            return formatDate(date, 'MMM DD HH:mm');
        });

        const values = sortedData.map(d => d.sensorValue || d.value || 0);

        // Destroy existing chart if any
        if (this.historyChart) {
            this.historyChart.destroy();
        }

        this.historyChart = new Chart(ctx, {
            type: 'line',
            data: {
                labels: labels,
                datasets: [{
                    label: metric || 'Value',
                    data: values,
                    borderColor: CONFIG.CHART_COLORS.primary,
                    backgroundColor: 'rgba(52, 152, 219, 0.1)',
                    fill: true,
                    tension: 0.2,
                    pointRadius: data.length > 100 ? 0 : 3,
                    pointHoverRadius: 5
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                interaction: {
                    intersect: false,
                    mode: 'index'
                },
                plugins: {
                    legend: {
                        display: true,
                        position: 'top'
                    },
                    tooltip: {
                        enabled: true,
                        callbacks: {
                            label: (context) => {
                                const idx = context.dataIndex;
                                const dataPoint = sortedData[idx];
                                return `${context.dataset.label}: ${context.parsed.y.toFixed(2)} ${dataPoint?.unit || ''}`;
                            }
                        }
                    }
                },
                scales: {
                    x: {
                        display: true,
                        title: {
                            display: true,
                            text: 'Time'
                        },
                        ticks: {
                            maxTicksLimit: 10
                        }
                    },
                    y: {
                        display: true,
                        title: {
                            display: true,
                            text: metric || 'Value'
                        }
                    }
                }
            }
        });
    }

    /**
     * Update history table
     */
    updateHistoryTable(data) {
        const tbody = document.getElementById('history-table-body');
        if (!tbody) return;

        if (data.length === 0) {
            tbody.innerHTML = `
                <tr class="empty-row">
                    <td colspan="4">No data found for the selected criteria.</td>
                </tr>
            `;
            return;
        }

        tbody.innerHTML = data.map(d => {
            const qualityClass = this.getQualityClass(d.qualityScore || d.quality_score || 100);
            const timestamp = d.recordedAt || d.timestamp;
            return `
                <tr>
                    <td>${formatDate(timestamp, 'MMM DD, YYYY HH:mm:ss')}</td>
                    <td>${(d.sensorValue || d.value || 0).toFixed(4)}</td>
                    <td>${d.unit || '--'}</td>
                    <td>
                        <span class="quality-score ${qualityClass}">
                            ${(d.qualityScore || d.quality_score || 100).toFixed(0)}%
                        </span>
                    </td>
                </tr>
            `;
        }).join('');
    }

    /**
     * Get quality score CSS class
     */
    getQualityClass(score) {
        if (score >= 90) return 'excellent';
        if (score >= 70) return 'good';
        if (score >= 50) return 'fair';
        return 'poor';
    }

    /**
     * Update history pagination
     */
    updateHistoryPagination(pageInfo) {
        const container = document.getElementById('history-pagination');
        if (!container) return;

        const totalPages = pageInfo.totalPages || 1;
        const currentPage = pageInfo.pageNumber || pageInfo.number || 0;

        if (totalPages <= 1) {
            container.innerHTML = '';
            return;
        }

        let html = '';

        // Previous button
        if (currentPage > 0) {
            html += `<button class="pagination-btn" data-page="${currentPage - 1}"><i class="fas fa-chevron-left"></i></button>`;
        }

        // Page numbers
        for (let i = 0; i < totalPages; i++) {
            if (totalPages > 7 && i > 1 && i < totalPages - 2 && Math.abs(i - currentPage) > 1) {
                if (i === 2 || i === totalPages - 3) {
                    html += '<span class="pagination-ellipsis">...</span>';
                }
                continue;
            }
            html += `<button class="pagination-btn ${i === currentPage ? 'active' : ''}" data-page="${i}">${i + 1}</button>`;
        }

        // Next button
        if (currentPage < totalPages - 1) {
            html += `<button class="pagination-btn" data-page="${currentPage + 1}"><i class="fas fa-chevron-right"></i></button>`;
        }

        container.innerHTML = html;

        // Add event listeners
        container.querySelectorAll('.pagination-btn[data-page]').forEach(btn => {
            btn.addEventListener('click', (e) => {
                const page = parseInt(e.currentTarget.dataset.page);
                this.loadHistoricalData(page);
            });
        });
    }

    /**
     * Reset history filters
     */
    resetHistoryFilters() {
        document.getElementById('history-sensor').value = '';
        document.getElementById('history-metric').innerHTML = '<option value="">Select a metric...</option>';
        document.getElementById('history-metric').disabled = true;

        // Reset to 24h
        document.querySelectorAll('.quick-range-btn').forEach(btn => {
            btn.classList.toggle('active', btn.dataset.range === '24h');
        });
        this.setDefaultDateRange('24h');

        // Clear chart
        if (this.historyChart) {
            this.historyChart.destroy();
            this.historyChart = null;
        }

        // Clear table
        const tbody = document.getElementById('history-table-body');
        if (tbody) {
            tbody.innerHTML = `
                <tr class="empty-row">
                    <td colspan="4">Select a sensor and load data to view historical readings.</td>
                </tr>
            `;
        }

        // Hide stats
        document.getElementById('history-stats').style.display = 'none';

        // Clear pagination
        document.getElementById('history-pagination').innerHTML = '';

        // Reset chart title
        document.getElementById('history-chart-title').textContent = 'Historical Data';
    }

    /**
     * Show loading state for history
     */
    showHistoryLoading() {
        const tbody = document.getElementById('history-table-body');
        if (tbody) {
            tbody.innerHTML = `
                <tr class="empty-row">
                    <td colspan="4">
                        <div class="loading-data">
                            <div class="spinner"></div>
                            <span>Loading data...</span>
                        </div>
                    </td>
                </tr>
            `;
        }
    }

    /**
     * Hide loading state for history
     */
    hideHistoryLoading() {
        const tbody = document.getElementById('history-table-body');
        if (tbody && tbody.querySelector('.loading-data')) {
            tbody.innerHTML = `
                <tr class="empty-row">
                    <td colspan="4">Select a sensor and load data to view historical readings.</td>
                </tr>
            `;
        }
    }

    /**
     * Zoom history chart
     */
    zoomHistoryChart(direction) {
        if (!this.historyChart) return;

        const chart = this.historyChart;
        const xScale = chart.scales.x;
        const yScale = chart.scales.y;

        const zoomFactor = direction === 'in' ? 0.8 : 1.25;

        const xCenter = (xScale.min + xScale.max) / 2;
        const xRange = (xScale.max - xScale.min) * zoomFactor / 2;

        const yCenter = (yScale.min + yScale.max) / 2;
        const yRange = (yScale.max - yScale.min) * zoomFactor / 2;

        chart.options.scales.x.min = xCenter - xRange;
        chart.options.scales.x.max = xCenter + xRange;
        chart.options.scales.y.min = yCenter - yRange;
        chart.options.scales.y.max = yCenter + yRange;

        chart.update();
    }

    /**
     * Reset history chart zoom
     */
    resetHistoryChartZoom() {
        if (!this.historyChart) return;

        this.historyChart.options.scales.x.min = undefined;
        this.historyChart.options.scales.x.max = undefined;
        this.historyChart.options.scales.y.min = undefined;
        this.historyChart.options.scales.y.max = undefined;

        this.historyChart.update();
    }

    /**
     * Export history data to CSV
     */
    exportHistoryCSV() {
        if (!this.historyData || this.historyData.length === 0) {
            NotificationSystem.warning('No data to export. Please load data first.');
            return;
        }

        const headers = ['Timestamp', 'Metric', 'Value', 'Unit', 'Quality Score'];
        const rows = this.historyData.map(d => [
            d.recordedAt || d.timestamp,
            d.metricType || d.metric || '--',
            d.sensorValue || d.value || 0,
            d.unit || '--',
            d.qualityScore || d.quality_score || 100
        ]);

        let csv = headers.join(',') + '\n';
        rows.forEach(row => {
            csv += row.map(v => `"${v}"`).join(',') + '\n';
        });

        // Create download
        const blob = new Blob([csv], { type: 'text/csv' });
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `sensor_data_${new Date().toISOString().split('T')[0]}.csv`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(url);

        NotificationSystem.success('Data exported successfully');
    }

    // ==========================================
    // Analytics Page Methods
    // ==========================================

    /**
     * Load analytics page
     */
    async loadAnalyticsPage() {
        // Populate sensor dropdown
        await this.populateAnalyticsSensorDropdown();

        // Setup event listeners
        this.setupAnalyticsEventListeners();
    }

    /**
     * Setup analytics event listeners
     */
    setupAnalyticsEventListeners() {
        const sensorSelect = document.getElementById('analytics-sensor');
        const metricSelect = document.getElementById('analytics-metric');
        const loadBtn = document.getElementById('analytics-load');
        const refreshBtn = document.getElementById('analytics-refresh');
        const triggerBtn = document.getElementById('analytics-trigger');

        if (sensorSelect && !sensorSelect.dataset.initialized) {
            sensorSelect.addEventListener('change', async (e) => {
                const sensorId = e.target.value;
                if (sensorId) {
                    await this.populateAnalyticsMetricDropdown(sensorId);
                } else {
                    metricSelect.innerHTML = '<option value="">Select a metric...</option>';
                    metricSelect.disabled = true;
                }
            });
            sensorSelect.dataset.initialized = 'true';
        }

        if (loadBtn && !loadBtn.dataset.initialized) {
            loadBtn.addEventListener('click', () => this.loadAnalyticsData());
            loadBtn.dataset.initialized = 'true';
        }

        if (refreshBtn && !refreshBtn.dataset.initialized) {
            refreshBtn.addEventListener('click', () => this.loadAnalyticsData());
            refreshBtn.dataset.initialized = 'true';
        }

        if (triggerBtn && !triggerBtn.dataset.initialized) {
            triggerBtn.addEventListener('click', () => this.triggerAggregation());
            triggerBtn.dataset.initialized = 'true';
        }
    }

    /**
     * Populate analytics sensor dropdown
     */
    async populateAnalyticsSensorDropdown() {
        const select = document.getElementById('analytics-sensor');
        if (!select) return;

        try {
            const response = await DataService.getSensors();
            const sensors = response.content || response || [];

            select.innerHTML = '<option value="">Select a sensor...</option>';
            sensors.forEach(sensor => {
                const option = document.createElement('option');
                option.value = sensor.id;
                option.textContent = `${sensor.name} (${(sensor.type || '').replace('_', ' ')})`;
                select.appendChild(option);
            });
        } catch (error) {
            console.error('Error loading sensors:', error);
            NotificationSystem.error('Failed to load sensors');
        }
    }

    /**
     * Populate analytics metric dropdown
     */
    async populateAnalyticsMetricDropdown(sensorId) {
        const select = document.getElementById('analytics-metric');
        if (!select) return;

        select.innerHTML = '<option value="">Loading metrics...</option>';
        select.disabled = true;

        try {
            const metrics = await DataService.getSensorMetrics(sensorId);

            select.innerHTML = '<option value="">Select a metric...</option>';
            metrics.forEach(metric => {
                const option = document.createElement('option');
                option.value = metric;
                option.textContent = metric;
                select.appendChild(option);
            });
            select.disabled = false;
        } catch (error) {
            console.error('Error loading metrics:', error);
            select.innerHTML = '<option value="">No metrics available</option>';
            select.disabled = true;
        }
    }

    /**
     * Load analytics data
     */
    async loadAnalyticsData() {
        const sensorId = document.getElementById('analytics-sensor')?.value;
        const metric = document.getElementById('analytics-metric')?.value;
        const periodType = document.getElementById('analytics-period')?.value || 'DAILY';

        if (!sensorId) {
            NotificationSystem.warning('Please select a sensor');
            return;
        }

        if (!metric) {
            NotificationSystem.warning('Please select a metric');
            return;
        }

        try {
            // Load aggregation summary
            const summary = await DataService.getAggregationSummary(sensorId, metric);
            this.displayAnalyticsSummary(summary, periodType);

            // Load aggregation list
            const aggregations = await DataService.getAggregations(sensorId, {
                metric: metric,
                periodType: periodType,
                size: 50
            });
            this.displayAggregationsTable(aggregations.content || aggregations || []);

            // Update chart
            this.updateAnalyticsChart(aggregations.content || aggregations || [], metric);

            // Show sections
            document.getElementById('analytics-summary').style.display = 'block';
            document.getElementById('moving-averages').style.display = 'block';

            // Update chart title
            const sensorSelect = document.getElementById('analytics-sensor');
            const sensorName = sensorSelect.options[sensorSelect.selectedIndex]?.text || 'Sensor';
            document.getElementById('analytics-chart-title').textContent =
                `${sensorName} - ${metric} (${periodType})`;

        } catch (error) {
            console.error('Error loading analytics:', error);
            NotificationSystem.error('Failed to load analytics data. Aggregations may not exist yet.');

            // Hide sections on error
            document.getElementById('analytics-summary').style.display = 'none';
            document.getElementById('moving-averages').style.display = 'none';
        }
    }

    /**
     * Display analytics summary
     */
    displayAnalyticsSummary(summary, periodType) {
        const latestByPeriod = summary.latestByPeriod || {};
        const latest = latestByPeriod[periodType] || Object.values(latestByPeriod)[0] || {};
        const unit = summary.unit || latest.unit || '';

        // Main stats
        document.getElementById('analytics-avg').textContent =
            latest.avgValue != null ? latest.avgValue.toFixed(2) : '--';
        document.getElementById('analytics-avg-unit').textContent = unit;

        document.getElementById('analytics-min').textContent =
            latest.minValue != null ? latest.minValue.toFixed(2) : '--';
        document.getElementById('analytics-min-unit').textContent = unit;

        document.getElementById('analytics-max').textContent =
            latest.maxValue != null ? latest.maxValue.toFixed(2) : '--';
        document.getElementById('analytics-max-unit').textContent = unit;

        document.getElementById('analytics-std').textContent =
            latest.stdDeviation != null ? latest.stdDeviation.toFixed(2) : '--';
        document.getElementById('analytics-std-unit').textContent = unit;

        // Trend
        const trendEl = document.getElementById('analytics-trend');
        const trendLabelEl = document.getElementById('analytics-trend-label');
        const trend = latest.trendDirection || 'STABLE';
        const trendSlope = latest.trendSlope;

        trendEl.textContent = trendSlope != null ? trendSlope.toFixed(4) : '--';
        trendEl.className = 'analytics-value';

        if (trend === 'INCREASING') {
            trendLabelEl.innerHTML = '<span class="trend-indicator increasing"><i class="fas fa-arrow-up"></i> Increasing</span>';
        } else if (trend === 'DECREASING') {
            trendLabelEl.innerHTML = '<span class="trend-indicator decreasing"><i class="fas fa-arrow-down"></i> Decreasing</span>';
        } else {
            trendLabelEl.innerHTML = '<span class="trend-indicator stable"><i class="fas fa-minus"></i> Stable</span>';
        }

        // Percentiles
        document.getElementById('analytics-p25').textContent =
            latest.percentile25 != null ? latest.percentile25.toFixed(2) : '--';
        document.getElementById('analytics-p50').textContent =
            latest.percentile50 != null ? latest.percentile50.toFixed(2) : '--';
        document.getElementById('analytics-p75').textContent =
            latest.percentile75 != null ? latest.percentile75.toFixed(2) : '--';

        // Sample count
        document.getElementById('analytics-samples').textContent = latest.sampleCount || '--';

        // Moving averages
        const ma = summary.movingAverages || {};
        document.getElementById('ma-sma5').textContent =
            ma.sma5 != null ? ma.sma5.toFixed(2) : '--';
        document.getElementById('ma-sma10').textContent =
            ma.sma10 != null ? ma.sma10.toFixed(2) : '--';
        document.getElementById('ma-sma20').textContent =
            ma.sma20 != null ? ma.sma20.toFixed(2) : '--';
        document.getElementById('ma-ema5').textContent =
            ma.ema5 != null ? ma.ema5.toFixed(2) : '--';
        document.getElementById('ma-ema10').textContent =
            ma.ema10 != null ? ma.ema10.toFixed(2) : '--';
    }

    /**
     * Update analytics chart
     */
    updateAnalyticsChart(aggregations, metric) {
        const ctx = document.getElementById('analytics-chart');
        if (!ctx) return;

        // Sort by period start (oldest first)
        const sortedData = [...aggregations].sort((a, b) =>
            new Date(a.periodStart) - new Date(b.periodStart)
        );

        const labels = sortedData.map(d => {
            const date = new Date(d.periodStart);
            return formatDate(date, 'MMM DD HH:mm');
        });

        const avgValues = sortedData.map(d => d.avgValue);
        const minValues = sortedData.map(d => d.minValue);
        const maxValues = sortedData.map(d => d.maxValue);

        // Destroy existing chart
        if (this.analyticsChart) {
            this.analyticsChart.destroy();
        }

        this.analyticsChart = new Chart(ctx, {
            type: 'line',
            data: {
                labels: labels,
                datasets: [
                    {
                        label: 'Average',
                        data: avgValues,
                        borderColor: CONFIG.CHART_COLORS.primary,
                        backgroundColor: 'rgba(52, 152, 219, 0.1)',
                        fill: false,
                        tension: 0.2
                    },
                    {
                        label: 'Minimum',
                        data: minValues,
                        borderColor: CONFIG.CHART_COLORS.secondary,
                        backgroundColor: 'rgba(46, 204, 113, 0.1)',
                        fill: false,
                        tension: 0.2,
                        borderDash: [5, 5]
                    },
                    {
                        label: 'Maximum',
                        data: maxValues,
                        borderColor: CONFIG.CHART_COLORS.danger,
                        backgroundColor: 'rgba(231, 76, 60, 0.1)',
                        fill: false,
                        tension: 0.2,
                        borderDash: [5, 5]
                    }
                ]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                interaction: {
                    intersect: false,
                    mode: 'index'
                },
                plugins: {
                    legend: {
                        display: true,
                        position: 'top'
                    }
                },
                scales: {
                    x: {
                        display: true,
                        title: {
                            display: true,
                            text: 'Period'
                        },
                        ticks: {
                            maxTicksLimit: 10
                        }
                    },
                    y: {
                        display: true,
                        title: {
                            display: true,
                            text: metric || 'Value'
                        }
                    }
                }
            }
        });
    }

    /**
     * Display aggregations table
     */
    displayAggregationsTable(aggregations) {
        const tbody = document.getElementById('analytics-table-body');
        if (!tbody) return;

        if (aggregations.length === 0) {
            tbody.innerHTML = `
                <tr class="empty-row">
                    <td colspan="9">No aggregation data found. Try running an aggregation first.</td>
                </tr>
            `;
            return;
        }

        tbody.innerHTML = aggregations.map(agg => {
            const trend = agg.trendDirection || 'STABLE';
            let trendHtml = '';
            if (trend === 'INCREASING') {
                trendHtml = '<span class="trend-indicator increasing"><i class="fas fa-arrow-up"></i></span>';
            } else if (trend === 'DECREASING') {
                trendHtml = '<span class="trend-indicator decreasing"><i class="fas fa-arrow-down"></i></span>';
            } else {
                trendHtml = '<span class="trend-indicator stable"><i class="fas fa-minus"></i></span>';
            }

            return `
                <tr>
                    <td>${formatDate(agg.periodStart, 'MMM DD HH:mm')}</td>
                    <td>${formatDate(agg.periodEnd, 'MMM DD HH:mm')}</td>
                    <td>${agg.metric}</td>
                    <td>${agg.avgValue != null ? agg.avgValue.toFixed(2) : '--'}</td>
                    <td>${agg.minValue != null ? agg.minValue.toFixed(2) : '--'}</td>
                    <td>${agg.maxValue != null ? agg.maxValue.toFixed(2) : '--'}</td>
                    <td>${agg.stdDeviation != null ? agg.stdDeviation.toFixed(2) : '--'}</td>
                    <td>${agg.sampleCount || 0}</td>
                    <td>${trendHtml}</td>
                </tr>
            `;
        }).join('');
    }

    /**
     * Trigger manual aggregation
     */
    async triggerAggregation() {
        const sensorId = document.getElementById('analytics-sensor')?.value;
        const metric = document.getElementById('analytics-metric')?.value;
        const periodType = document.getElementById('analytics-period')?.value || 'DAILY';

        if (!sensorId) {
            NotificationSystem.warning('Please select a sensor');
            return;
        }

        try {
            NotificationSystem.info('Running aggregation...');

            await DataService.triggerAggregation(sensorId, periodType, metric || null);

            NotificationSystem.success('Aggregation completed successfully');

            // Reload data if metric is selected
            if (metric) {
                await this.loadAnalyticsData();
            }
        } catch (error) {
            console.error('Error triggering aggregation:', error);
            NotificationSystem.error('Failed to run aggregation. Make sure there is sensor data available.');
        }
    }

    /**
     * Setup WebSocket connection
     */
    setupWebSocket() {
        WebSocketClient.connect();

        WebSocketClient.on('sensorData', (data) => {
            console.log('Real-time sensor data:', data);
            // Update charts with real-time data
            // TODO: Implement real-time chart updates
        });

        WebSocketClient.on('alert', (alert) => {
            // Show toast notification
            const severityMessages = {
                CRITICAL: 'Critical Alert',
                HIGH: 'High Priority Alert',
                MEDIUM: 'Alert',
                LOW: 'Low Priority Alert'
            };
            NotificationSystem.warning(`${severityMessages[alert.severity] || 'Alert'}: ${alert.message}`);

            // Show browser notification for critical/high alerts
            if (alert.severity === 'CRITICAL' || alert.severity === 'HIGH') {
                NotificationSystem.showAlertBrowserNotification(alert);
            }

            // Update notification count
            const currentAlerts = StateManager.get('alerts') || [];
            this.updateNotificationCount(currentAlerts.length + 1);

            // Refresh alerts page if currently viewing it
            if (this.currentPage === 'alerts') {
                this.loadAlertsList();
                this.loadAlertsStats();
            }
        });
    }

    /**
     * Setup browser notifications toggle
     */
    setupBrowserNotificationsToggle() {
        const notificationsToggle = document.getElementById('notifications-toggle');
        if (!notificationsToggle) return;

        // Update icon based on current status
        this.updateNotificationToggleIcon();

        notificationsToggle.addEventListener('click', async (e) => {
            e.stopPropagation();
            await NotificationSystem.toggleBrowserNotifications();
            this.updateNotificationToggleIcon();
        });
    }

    /**
     * Update notification toggle icon
     */
    updateNotificationToggleIcon() {
        const notificationsToggle = document.getElementById('notifications-toggle');
        if (!notificationsToggle) return;

        const status = NotificationSystem.getBrowserNotificationStatus();
        const icon = notificationsToggle.querySelector('i');

        if (status.enabled) {
            icon.className = 'fas fa-bell';
            notificationsToggle.title = 'Browser notifications enabled - Click to disable';
        } else {
            icon.className = 'fas fa-bell-slash';
            notificationsToggle.title = 'Browser notifications disabled - Click to enable';
        }
    }

    /**
     * Setup theme toggle
     */
    setupThemeToggle() {
        const themeToggle = document.getElementById('theme-toggle');
        const currentTheme = localStorage.getItem('theme') || 'light';

        document.documentElement.setAttribute('data-theme', currentTheme);
        StateManager.set('theme', currentTheme);

        themeToggle.addEventListener('click', () => {
            const newTheme = StateManager.get('theme') === 'light' ? 'dark' : 'light';
            document.documentElement.setAttribute('data-theme', newTheme);
            localStorage.setItem('theme', newTheme);
            StateManager.set('theme', newTheme);

            const icon = themeToggle.querySelector('i');
            icon.className = newTheme === 'light' ? 'fas fa-moon' : 'fas fa-sun';
        });
    }

    /**
     * Setup event listeners
     */
    setupEventListeners() {
        // Refresh button
        document.getElementById('refresh-data')?.addEventListener('click', () => {
            this.loadDashboard();
            NotificationSystem.info('Dashboard refreshed');
        });

        // Add sensor button
        document.getElementById('add-sensor')?.addEventListener('click', () => {
            this.openSensorModal();
        });

        // Setup sensor modal events
        this.setupSensorModalEvents();
    }

    /**
     * Setup sensor modal events
     */
    setupSensorModalEvents() {
        const sensorModal = document.getElementById('sensor-modal');
        const deleteModal = document.getElementById('delete-modal');

        // Close sensor modal
        document.getElementById('sensor-modal-close')?.addEventListener('click', () => this.closeSensorModal());
        document.getElementById('sensor-cancel')?.addEventListener('click', () => this.closeSensorModal());

        // Close delete modal
        document.getElementById('delete-modal-close')?.addEventListener('click', () => this.closeDeleteModal());
        document.getElementById('delete-cancel')?.addEventListener('click', () => this.closeDeleteModal());
        document.getElementById('delete-confirm')?.addEventListener('click', () => this.confirmDeleteSensor());

        // Close on overlay click
        sensorModal?.querySelector('.modal-overlay')?.addEventListener('click', () => this.closeSensorModal());
        deleteModal?.querySelector('.modal-overlay')?.addEventListener('click', () => this.closeDeleteModal());

        // Sensor form submission
        document.getElementById('sensor-form')?.addEventListener('submit', (e) => {
            e.preventDefault();
            this.saveSensor();
        });
    }

    /**
     * Open sensor modal for create
     */
    openSensorModal(sensorId = null) {
        this.editingSensorId = sensorId;
        const modal = document.getElementById('sensor-modal');
        const title = document.getElementById('sensor-modal-title');
        const form = document.getElementById('sensor-form');

        if (!modal || !form) return;

        // Reset form
        form.reset();
        document.getElementById('sensor-form-error')?.classList.add('hidden');

        if (sensorId) {
            // Edit mode - load sensor data
            title.textContent = 'Edit Sensor';
            this.loadSensorForEdit(sensorId);
        } else {
            // Create mode
            title.textContent = 'Add New Sensor';
            document.getElementById('sensor-id').value = '';
            // Set default installation date to today
            document.getElementById('sensor-install-date').value = new Date().toISOString().split('T')[0];
        }

        modal.classList.add('active');
    }

    /**
     * Close sensor modal
     */
    closeSensorModal() {
        const modal = document.getElementById('sensor-modal');
        if (modal) {
            modal.classList.remove('active');
            this.editingSensorId = null;
        }
    }

    /**
     * Load sensor data for editing
     */
    async loadSensorForEdit(sensorId) {
        try {
            const sensor = await DataService.getSensorById(sensorId);

            document.getElementById('sensor-id').value = sensor.id;
            document.getElementById('sensor-name').value = sensor.name || '';
            document.getElementById('sensor-uuid').value = sensor.uuid || '';
            document.getElementById('sensor-type').value = sensor.type || '';
            document.getElementById('sensor-status').value = sensor.status || 'ACTIVE';
            document.getElementById('sensor-description').value = sensor.description || '';
            document.getElementById('sensor-lat').value = sensor.locationLat || '';
            document.getElementById('sensor-lng').value = sensor.locationLng || '';
            document.getElementById('sensor-manufacturer').value = sensor.manufacturer || '';
            document.getElementById('sensor-model').value = sensor.model || '';
            document.getElementById('sensor-firmware').value = sensor.firmwareVersion || '';

            if (sensor.installationDate) {
                document.getElementById('sensor-install-date').value = sensor.installationDate.split('T')[0];
            }
        } catch (error) {
            console.error('Error loading sensor:', error);
            NotificationSystem.error('Failed to load sensor data');
            this.closeSensorModal();
        }
    }

    /**
     * Save sensor (create or update)
     */
    async saveSensor() {
        const form = document.getElementById('sensor-form');
        const submitBtn = document.getElementById('sensor-submit');
        const errorDiv = document.getElementById('sensor-form-error');

        if (!form) return;

        // Disable submit button
        submitBtn.disabled = true;
        submitBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Saving...';
        errorDiv?.classList.add('hidden');

        // Gather form data
        const sensorData = {
            name: document.getElementById('sensor-name').value.trim(),
            type: document.getElementById('sensor-type').value,
            status: document.getElementById('sensor-status').value,
            description: document.getElementById('sensor-description').value.trim(),
            locationLat: parseFloat(document.getElementById('sensor-lat').value),
            locationLng: parseFloat(document.getElementById('sensor-lng').value),
            manufacturer: document.getElementById('sensor-manufacturer').value.trim() || null,
            model: document.getElementById('sensor-model').value.trim() || null,
            firmwareVersion: document.getElementById('sensor-firmware').value.trim() || null,
            installationDate: document.getElementById('sensor-install-date').value || null
        };

        const uuid = document.getElementById('sensor-uuid').value.trim();
        if (uuid) {
            sensorData.uuid = uuid;
        }

        try {
            if (this.editingSensorId) {
                // Update existing sensor
                await DataService.updateSensor(this.editingSensorId, sensorData);
                NotificationSystem.success('Sensor updated successfully');
            } else {
                // Create new sensor
                await DataService.createSensor(sensorData);
                NotificationSystem.success('Sensor created successfully');
            }

            // Close modal and refresh list
            this.closeSensorModal();
            await this.loadSensors();

        } catch (error) {
            console.error('Error saving sensor:', error);
            errorDiv.textContent = error.message || 'Failed to save sensor. Please try again.';
            errorDiv?.classList.remove('hidden');
        } finally {
            submitBtn.disabled = false;
            submitBtn.innerHTML = '<i class="fas fa-save"></i> Save Sensor';
        }
    }

    /**
     * Open delete confirmation modal
     */
    openDeleteModal(sensorId, sensorName) {
        this.deletingSensorId = sensorId;
        this.deletingSensorName = sensorName;

        const modal = document.getElementById('delete-modal');
        const nameEl = document.getElementById('delete-sensor-name');

        if (nameEl) {
            nameEl.textContent = sensorName;
        }

        if (modal) {
            modal.classList.add('active');
        }
    }

    /**
     * Close delete confirmation modal
     */
    closeDeleteModal() {
        const modal = document.getElementById('delete-modal');
        if (modal) {
            modal.classList.remove('active');
            this.deletingSensorId = null;
            this.deletingSensorName = '';
        }
    }

    /**
     * Confirm and execute sensor deletion
     */
    async confirmDeleteSensor() {
        if (!this.deletingSensorId) return;

        const confirmBtn = document.getElementById('delete-confirm');

        try {
            confirmBtn.disabled = true;
            confirmBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Deleting...';

            await DataService.deleteSensor(this.deletingSensorId);

            NotificationSystem.success(`Sensor "${this.deletingSensorName}" deleted successfully`);
            this.closeDeleteModal();
            await this.loadSensors();

        } catch (error) {
            console.error('Error deleting sensor:', error);
            NotificationSystem.error(error.message || 'Failed to delete sensor');
        } finally {
            confirmBtn.disabled = false;
            confirmBtn.innerHTML = '<i class="fas fa-trash"></i> Delete Sensor';
        }
    }

    /**
     * Setup login form
     */
    setupLoginForm() {
        const loginForm = document.getElementById('login-form');
        const loginError = document.getElementById('login-error');

        loginForm?.addEventListener('submit', async (e) => {
            e.preventDefault();

            const usernameOrEmail = document.getElementById('login-username').value;
            const password = document.getElementById('login-password').value;
            const loginBtn = document.getElementById('login-btn');

            // Hide previous errors
            loginError.classList.add('hidden');
            loginError.textContent = '';

            // Disable button and show loading
            loginBtn.disabled = true;
            loginBtn.innerHTML = '<i class="fas fa-spinner fa-spin"></i> Signing in...';

            try {
                await AuthService.login(usernameOrEmail, password);

                // Hide login modal
                this.hideLoginModal();

                // Update UI
                this.updateUserUI();

                // Load dashboard
                await this.loadDashboard();

                // Connect WebSocket
                this.setupWebSocket();

                // Start auto-refresh
                this.startAutoRefresh();

                NotificationSystem.success('Welcome back!');
            } catch (error) {
                loginError.textContent = error.message || 'Invalid credentials. Please try again.';
                loginError.classList.remove('hidden');
            } finally {
                loginBtn.disabled = false;
                loginBtn.innerHTML = '<i class="fas fa-sign-in-alt"></i> Sign In';
            }
        });
    }

    /**
     * Setup user menu
     */
    setupUserMenu() {
        const userButton = document.querySelector('.user-button');
        const userMenu = document.querySelector('.user-menu');

        userButton?.addEventListener('click', (e) => {
            e.stopPropagation();
            userMenu.classList.toggle('active');
        });

        // Close menu when clicking outside
        document.addEventListener('click', () => {
            userMenu?.classList.remove('active');
        });
    }

    /**
     * Show login modal
     */
    showLoginModal() {
        const modal = document.getElementById('login-modal');
        if (modal) {
            modal.classList.add('active');
        }
    }

    /**
     * Hide login modal
     */
    hideLoginModal() {
        const modal = document.getElementById('login-modal');
        if (modal) {
            modal.classList.remove('active');
            // Clear form
            document.getElementById('login-form')?.reset();
            document.getElementById('login-error')?.classList.add('hidden');
        }
    }

    /**
     * Update user UI after login
     */
    updateUserUI() {
        const user = AuthService.getCurrentUser();
        if (user) {
            // Update username display
            const usernameEl = document.getElementById('username');
            if (usernameEl) {
                usernameEl.textContent = user.username;
            }

            // Update user menu
            const userMenu = document.querySelector('.user-menu');
            if (userMenu) {
                // Add dropdown if not exists
                let dropdown = userMenu.querySelector('.user-menu-dropdown');
                if (!dropdown) {
                    dropdown = document.createElement('div');
                    dropdown.className = 'user-menu-dropdown';
                    dropdown.innerHTML = `
                        <div class="user-menu-item">
                            <i class="fas fa-user"></i>
                            <span>${user.firstName} ${user.lastName}</span>
                        </div>
                        <div class="user-menu-item">
                            <i class="fas fa-envelope"></i>
                            <span>${user.email}</span>
                        </div>
                        <div class="user-menu-item">
                            <i class="fas fa-shield-alt"></i>
                            <span>Role: ${user.role}</span>
                        </div>
                        <div class="user-menu-divider"></div>
                        <div class="user-menu-item danger" id="logout-btn">
                            <i class="fas fa-sign-out-alt"></i>
                            <span>Sign Out</span>
                        </div>
                    `;
                    userMenu.appendChild(dropdown);

                    // Add logout handler
                    dropdown.querySelector('#logout-btn')?.addEventListener('click', () => {
                        AuthService.logout();
                    });
                }
            }
        }
    }

    /**
     * Handle logout
     */
    handleLogout() {
        // Stop auto-refresh
        this.stopAutoRefresh();

        // Disconnect WebSocket
        WebSocketClient.disconnect();

        // Reset UI
        const usernameEl = document.getElementById('username');
        if (usernameEl) {
            usernameEl.textContent = 'Guest';
        }

        // Remove user menu dropdown
        const dropdown = document.querySelector('.user-menu-dropdown');
        if (dropdown) {
            dropdown.remove();
        }

        // Clear state
        StateManager.clear();

        // Show login modal
        this.showLoginModal();

        NotificationSystem.info('You have been signed out');
    }

    /**
     * Update notification count
     */
    updateNotificationCount(count) {
        const badge = document.getElementById('notification-count');
        if (badge) {
            badge.textContent = count;
            badge.style.display = count > 0 ? 'block' : 'none';
        }
    }

    /**
     * Start auto-refresh
     */
    startAutoRefresh() {
        this.refreshInterval = setInterval(() => {
            if (this.currentPage === 'dashboard') {
                this.loadDashboard();
            }
        }, CONFIG.CHARTS.REFRESH_INTERVAL);
    }

    /**
     * Stop auto-refresh
     */
    stopAutoRefresh() {
        if (this.refreshInterval) {
            clearInterval(this.refreshInterval);
            this.refreshInterval = null;
        }
    }
}

// Initialize app when DOM is ready
document.addEventListener('DOMContentLoaded', () => {
    const app = new App();
    app.init();

    // Make app globally available for debugging
    window.app = app;
});
