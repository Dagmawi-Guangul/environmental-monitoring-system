/**
 * DataService Module
 * Handles all API communication and data caching
 */

import { CONFIG, getApiUrl, getAuthToken } from '../config.js';

class DataService {
    constructor() {
        this.cache = new Map();
        this.cacheTimeout = 60000; // 1 minute
    }

    /**
     * Make API request with authentication
     */
    async request(endpoint, options = {}) {
        const url = getApiUrl(endpoint);
        const token = getAuthToken();

        const headers = {
            'Content-Type': 'application/json',
            ...options.headers
        };

        if (token) {
            headers['Authorization'] = `Bearer ${token}`;
        }

        const config = {
            ...options,
            headers
        };

        try {
            const response = await fetch(url, config);

            if (response.status === 401) {
                // Token expired, redirect to login
                console.error('Authentication failed');
                // TODO: Implement token refresh or redirect to login
                throw new Error('Authentication failed');
            }

            if (!response.ok) {
                const error = await response.json();
                throw new Error(error.message || 'Request failed');
            }

            return await response.json();
        } catch (error) {
            console.error('API Request Error:', error);
            throw error;
        }
    }

    /**
     * GET request
     */
    async get(endpoint, params = {}) {
        const queryString = new URLSearchParams(params).toString();
        const url = queryString ? `${endpoint}?${queryString}` : endpoint;

        // Check cache
        const cacheKey = url;
        if (this.cache.has(cacheKey)) {
            const cached = this.cache.get(cacheKey);
            if (Date.now() - cached.timestamp < this.cacheTimeout) {
                return cached.data;
            }
        }

        const data = await this.request(url, { method: 'GET' });

        // Store in cache
        this.cache.set(cacheKey, {
            data,
            timestamp: Date.now()
        });

        return data;
    }

    /**
     * POST request
     */
    async post(endpoint, data) {
        return this.request(endpoint, {
            method: 'POST',
            body: JSON.stringify(data)
        });
    }

    /**
     * PUT request
     */
    async put(endpoint, data) {
        return this.request(endpoint, {
            method: 'PUT',
            body: JSON.stringify(data)
        });
    }

    /**
     * DELETE request
     */
    async delete(endpoint) {
        return this.request(endpoint, {
            method: 'DELETE'
        });
    }

    /**
     * Clear cache
     */
    clearCache(key = null) {
        if (key) {
            this.cache.delete(key);
        } else {
            this.cache.clear();
        }
    }

    // ========================================
    // Sensor API Methods
    // ========================================

    async getSensors(params = {}) {
        return this.get(CONFIG.ENDPOINTS.SENSORS, params);
    }

    async getSensorById(id) {
        return this.get(CONFIG.ENDPOINTS.SENSOR_BY_ID(id));
    }

    async createSensor(sensorData) {
        return this.post(CONFIG.ENDPOINTS.SENSORS, sensorData);
    }

    async updateSensor(id, sensorData) {
        return this.put(CONFIG.ENDPOINTS.SENSOR_BY_ID(id), sensorData);
    }

    async deleteSensor(id) {
        return this.delete(CONFIG.ENDPOINTS.SENSOR_BY_ID(id));
    }

    async getSensorStats() {
        return this.get(CONFIG.ENDPOINTS.SENSOR_STATS);
    }

    async getSensorsForMap() {
        return this.get(CONFIG.ENDPOINTS.SENSORS_MAP);
    }

    // ========================================
    // Sensor Data API Methods
    // ========================================

    async submitSensorData(data) {
        return this.post(CONFIG.ENDPOINTS.DATA, data);
    }

    async getHistoricalData(params = {}) {
        return this.get(CONFIG.ENDPOINTS.DATA_HISTORICAL, params);
    }

    async getAggregatedData(params = {}) {
        return this.get(CONFIG.ENDPOINTS.DATA_AGGREGATE, params);
    }

    async getSensorMetrics(sensorId) {
        return this.get(`/data/sensor/${sensorId}/metrics`);
    }

    async getSensorDataStats(sensorId, metric, startTime, endTime) {
        return this.get(`/data/sensor/${sensorId}/stats`, {
            metric,
            startTime: new Date(startTime).toISOString(),
            endTime: new Date(endTime).toISOString()
        });
    }

    async getLatestReading(sensorId) {
        return this.get(`/data/sensor/${sensorId}/latest`);
    }

    // ========================================
    // Alert API Methods
    // ========================================

    async getAlerts(params = {}) {
        return this.get(CONFIG.ENDPOINTS.ALERTS, params);
    }

    async getAlertById(id) {
        return this.get(CONFIG.ENDPOINTS.ALERT_BY_ID(id));
    }

    async createAlertRule(ruleData) {
        return this.post(CONFIG.ENDPOINTS.ALERT_RULES, ruleData);
    }

    async acknowledgeAlert(id) {
        return this.put(CONFIG.ENDPOINTS.ALERT_ACKNOWLEDGE(id), {});
    }

    async resolveAlert(id) {
        return this.put(CONFIG.ENDPOINTS.ALERT_RESOLVE(id), {});
    }

    async getAlertStats() {
        return this.get(CONFIG.ENDPOINTS.ALERT_STATS);
    }

    // ========================================
    // Alert Rules API Methods
    // ========================================

    async getAlertRules(params = {}) {
        return this.get(CONFIG.ENDPOINTS.ALERT_RULES, params);
    }

    async getAlertRuleById(id) {
        return this.get(CONFIG.ENDPOINTS.ALERT_RULE_BY_ID(id));
    }

    async createAlertRule(ruleData) {
        return this.post(CONFIG.ENDPOINTS.ALERT_RULES, ruleData);
    }

    async updateAlertRule(id, ruleData) {
        return this.put(CONFIG.ENDPOINTS.ALERT_RULE_BY_ID(id), ruleData);
    }

    async deleteAlertRule(id) {
        return this.delete(CONFIG.ENDPOINTS.ALERT_RULE_BY_ID(id));
    }

    async toggleAlertRule(id) {
        return this.put(CONFIG.ENDPOINTS.ALERT_RULE_TOGGLE(id), {});
    }

    // ========================================
    // Report API Methods
    // ========================================

    async generateReport(params = {}) {
        return this.get(CONFIG.ENDPOINTS.REPORTS, params);
    }

    // ========================================
    // Location API Methods
    // ========================================

    async getLocations(params = {}) {
        return this.get(CONFIG.ENDPOINTS.LOCATIONS, params);
    }

    // ========================================
    // Aggregation API Methods
    // ========================================

    async getAggregations(sensorId, params = {}) {
        return this.get(CONFIG.ENDPOINTS.AGGREGATIONS_SENSOR(sensorId), params);
    }

    async getLatestAggregations(sensorId, periodType = 'HOURLY') {
        return this.get(CONFIG.ENDPOINTS.AGGREGATIONS_LATEST(sensorId), { periodType });
    }

    async getAggregationSummary(sensorId, metric) {
        return this.get(CONFIG.ENDPOINTS.AGGREGATIONS_SUMMARY(sensorId), { metric });
    }

    async getAggregationsByRange(sensorId, metric, periodType, startTime, endTime) {
        return this.get(CONFIG.ENDPOINTS.AGGREGATIONS_RANGE(sensorId), {
            metric,
            periodType,
            startTime: new Date(startTime).toISOString(),
            endTime: new Date(endTime).toISOString()
        });
    }

    async compareAggregations(sensorIds, metric, periodType, startTime, endTime) {
        return this.get(CONFIG.ENDPOINTS.AGGREGATIONS_COMPARE, {
            sensorIds: sensorIds.join(','),
            metric,
            periodType,
            startTime: new Date(startTime).toISOString(),
            endTime: new Date(endTime).toISOString()
        });
    }

    async triggerAggregation(sensorId, periodType, metric = null, startTime = null, endTime = null) {
        const data = {
            sensorId,
            periodType
        };
        if (metric) data.metric = metric;
        if (startTime) data.startTime = new Date(startTime).toISOString();
        if (endTime) data.endTime = new Date(endTime).toISOString();

        return this.post(CONFIG.ENDPOINTS.AGGREGATIONS_TRIGGER, data);
    }

    async getAggregationStats() {
        return this.get(CONFIG.ENDPOINTS.AGGREGATIONS_STATS);
    }

    // ========================================
    // Report API Methods
    // ========================================

    async getReports(params = {}) {
        return this.get(CONFIG.ENDPOINTS.REPORTS, params);
    }

    async getReportById(id) {
        return this.get(CONFIG.ENDPOINTS.REPORT_BY_ID(id));
    }

    async createReport(reportData) {
        return this.post(CONFIG.ENDPOINTS.REPORTS, reportData);
    }

    async createQuickReport(type, format = 'PDF', sensorId = null) {
        const params = { format };
        if (sensorId) params.sensorId = sensorId;
        return this.post(`${CONFIG.ENDPOINTS.REPORT_QUICK(type)}?${new URLSearchParams(params)}`, {});
    }

    async getMyReports(params = {}) {
        return this.get(CONFIG.ENDPOINTS.REPORT_MY, params);
    }

    async deleteReport(id) {
        return this.delete(CONFIG.ENDPOINTS.REPORT_BY_ID(id));
    }

    async getReportStats() {
        return this.get(CONFIG.ENDPOINTS.REPORT_STATS);
    }

    async getReportTypes() {
        return this.get(CONFIG.ENDPOINTS.REPORT_TYPES);
    }

    async getReportFormats() {
        return this.get(CONFIG.ENDPOINTS.REPORT_FORMATS);
    }

    getReportDownloadUrl(id) {
        return `${CONFIG.API_BASE_URL}${CONFIG.ENDPOINTS.REPORT_DOWNLOAD(id)}`;
    }
}

// Export singleton instance
export default new DataService();
