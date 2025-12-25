/**
 * DataService Unit Tests
 */

// Mock CONFIG
const CONFIG = {
    API_BASE_URL: 'http://localhost:8080/api/v1',
    ENDPOINTS: {
        SENSORS: '/sensors',
        SENSOR_BY_ID: (id) => `/sensors/${id}`,
        SENSOR_STATS: '/sensors/stats',
        SENSORS_MAP: '/sensors/map',
        DATA: '/data',
        DATA_HISTORICAL: '/data/historical',
        DATA_AGGREGATE: '/data/aggregate',
        ALERTS: '/alerts',
        ALERT_BY_ID: (id) => `/alerts/${id}`,
        ALERT_ACKNOWLEDGE: (id) => `/alerts/${id}/acknowledge`,
        ALERT_RESOLVE: (id) => `/alerts/${id}/resolve`,
        ALERT_STATS: '/alerts/stats',
        ALERT_RULES: '/alerts/rules',
        ALERT_RULE_BY_ID: (id) => `/alerts/rules/${id}`,
        ALERT_RULE_TOGGLE: (id) => `/alerts/rules/${id}/toggle`,
        REPORTS: '/reports',
        REPORT_BY_ID: (id) => `/reports/${id}`,
        REPORT_DOWNLOAD: (id) => `/reports/${id}/download`,
        REPORT_STATS: '/reports/stats',
        LOCATIONS: '/locations'
    },
    STORAGE_KEYS: {
        AUTH_TOKEN: 'ems_auth_token'
    }
};

function getApiUrl(endpoint) {
    return `${CONFIG.API_BASE_URL}${endpoint}`;
}

function getAuthToken() {
    return localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);
}

// DataService class for testing
class DataService {
    constructor() {
        this.cache = new Map();
        this.cacheTimeout = 60000;
    }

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

        const response = await fetch(url, config);

        if (response.status === 401) {
            throw new Error('Authentication failed');
        }

        if (!response.ok) {
            const error = await response.json();
            throw new Error(error.message || 'Request failed');
        }

        return await response.json();
    }

    async get(endpoint, params = {}) {
        const queryString = new URLSearchParams(params).toString();
        const url = queryString ? `${endpoint}?${queryString}` : endpoint;

        const cacheKey = url;
        if (this.cache.has(cacheKey)) {
            const cached = this.cache.get(cacheKey);
            if (Date.now() - cached.timestamp < this.cacheTimeout) {
                return cached.data;
            }
        }

        const data = await this.request(url, { method: 'GET' });

        this.cache.set(cacheKey, {
            data,
            timestamp: Date.now()
        });

        return data;
    }

    async post(endpoint, data) {
        return this.request(endpoint, {
            method: 'POST',
            body: JSON.stringify(data)
        });
    }

    async put(endpoint, data) {
        return this.request(endpoint, {
            method: 'PUT',
            body: JSON.stringify(data)
        });
    }

    async delete(endpoint) {
        return this.request(endpoint, {
            method: 'DELETE'
        });
    }

    clearCache(key = null) {
        if (key) {
            this.cache.delete(key);
        } else {
            this.cache.clear();
        }
    }

    // Sensor methods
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

    // Alert methods
    async getAlerts(params = {}) {
        return this.get(CONFIG.ENDPOINTS.ALERTS, params);
    }

    async acknowledgeAlert(id) {
        return this.put(CONFIG.ENDPOINTS.ALERT_ACKNOWLEDGE(id), {});
    }

    async resolveAlert(id) {
        return this.put(CONFIG.ENDPOINTS.ALERT_RESOLVE(id), {});
    }

    getReportDownloadUrl(id) {
        return `${CONFIG.API_BASE_URL}${CONFIG.ENDPOINTS.REPORT_DOWNLOAD(id)}`;
    }
}

describe('DataService', () => {
    let dataService;

    beforeEach(() => {
        dataService = new DataService();
        localStorage.clear();
        fetch.mockClear();
    });

    describe('request', () => {
        it('should make request with correct headers', async () => {
            fetch.mockResolvedValueOnce({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ data: 'test' })
            });

            await dataService.request('/test', { method: 'GET' });

            expect(fetch).toHaveBeenCalledWith(
                'http://localhost:8080/api/v1/test',
                expect.objectContaining({
                    headers: expect.objectContaining({
                        'Content-Type': 'application/json'
                    })
                })
            );
        });

        it('should include auth token when available', async () => {
            localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, 'test-token');

            fetch.mockResolvedValueOnce({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ data: 'test' })
            });

            await dataService.request('/test', { method: 'GET' });

            expect(fetch).toHaveBeenCalledWith(
                expect.any(String),
                expect.objectContaining({
                    headers: expect.objectContaining({
                        'Authorization': 'Bearer test-token'
                    })
                })
            );
        });

        it('should throw error on 401 response', async () => {
            fetch.mockResolvedValueOnce({
                ok: false,
                status: 401,
                json: () => Promise.resolve({ message: 'Unauthorized' })
            });

            await expect(dataService.request('/test'))
                .rejects.toThrow('Authentication failed');
        });

        it('should throw error on non-ok response', async () => {
            fetch.mockResolvedValueOnce({
                ok: false,
                status: 400,
                json: () => Promise.resolve({ message: 'Bad request' })
            });

            await expect(dataService.request('/test'))
                .rejects.toThrow('Bad request');
        });

        it('should return JSON data on success', async () => {
            const mockData = { id: 1, name: 'Test' };

            fetch.mockResolvedValueOnce({
                ok: true,
                status: 200,
                json: () => Promise.resolve(mockData)
            });

            const result = await dataService.request('/test', { method: 'GET' });

            expect(result).toEqual(mockData);
        });
    });

    describe('get', () => {
        it('should make GET request', async () => {
            fetch.mockResolvedValueOnce({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ data: 'test' })
            });

            await dataService.get('/sensors');

            expect(fetch).toHaveBeenCalledWith(
                'http://localhost:8080/api/v1/sensors',
                expect.objectContaining({ method: 'GET' })
            );
        });

        it('should append query params', async () => {
            fetch.mockResolvedValueOnce({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ data: 'test' })
            });

            await dataService.get('/sensors', { page: 1, size: 10 });

            expect(fetch).toHaveBeenCalledWith(
                'http://localhost:8080/api/v1/sensors?page=1&size=10',
                expect.any(Object)
            );
        });

        it('should cache results', async () => {
            const mockData = { id: 1 };

            fetch.mockResolvedValueOnce({
                ok: true,
                status: 200,
                json: () => Promise.resolve(mockData)
            });

            await dataService.get('/sensors');
            const result = await dataService.get('/sensors');

            expect(fetch).toHaveBeenCalledTimes(1);
            expect(result).toEqual(mockData);
        });

        it('should refetch when cache expires', async () => {
            const mockData = { id: 1 };

            fetch.mockResolvedValue({
                ok: true,
                status: 200,
                json: () => Promise.resolve(mockData)
            });

            await dataService.get('/sensors');

            // Manually expire cache
            const cached = dataService.cache.get('/sensors');
            cached.timestamp = Date.now() - 120000; // 2 minutes ago

            await dataService.get('/sensors');

            expect(fetch).toHaveBeenCalledTimes(2);
        });
    });

    describe('post', () => {
        it('should make POST request with body', async () => {
            const postData = { name: 'New Sensor', type: 'AIR_QUALITY' };

            fetch.mockResolvedValueOnce({
                ok: true,
                status: 201,
                json: () => Promise.resolve({ id: 1, ...postData })
            });

            await dataService.post('/sensors', postData);

            expect(fetch).toHaveBeenCalledWith(
                'http://localhost:8080/api/v1/sensors',
                expect.objectContaining({
                    method: 'POST',
                    body: JSON.stringify(postData)
                })
            );
        });
    });

    describe('put', () => {
        it('should make PUT request with body', async () => {
            const updateData = { name: 'Updated Sensor' };

            fetch.mockResolvedValueOnce({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ id: 1, ...updateData })
            });

            await dataService.put('/sensors/1', updateData);

            expect(fetch).toHaveBeenCalledWith(
                'http://localhost:8080/api/v1/sensors/1',
                expect.objectContaining({
                    method: 'PUT',
                    body: JSON.stringify(updateData)
                })
            );
        });
    });

    describe('delete', () => {
        it('should make DELETE request', async () => {
            fetch.mockResolvedValueOnce({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ success: true })
            });

            await dataService.delete('/sensors/1');

            expect(fetch).toHaveBeenCalledWith(
                'http://localhost:8080/api/v1/sensors/1',
                expect.objectContaining({ method: 'DELETE' })
            );
        });
    });

    describe('clearCache', () => {
        beforeEach(async () => {
            fetch.mockResolvedValue({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ data: 'test' })
            });

            await dataService.get('/sensors');
            await dataService.get('/alerts');
        });

        it('should clear specific cache entry', () => {
            expect(dataService.cache.size).toBe(2);

            dataService.clearCache('/sensors');

            expect(dataService.cache.size).toBe(1);
            expect(dataService.cache.has('/sensors')).toBe(false);
        });

        it('should clear all cache when no key provided', () => {
            expect(dataService.cache.size).toBe(2);

            dataService.clearCache();

            expect(dataService.cache.size).toBe(0);
        });
    });

    describe('Sensor API Methods', () => {
        beforeEach(() => {
            fetch.mockResolvedValue({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ data: [] })
            });
        });

        it('getSensors should call correct endpoint', async () => {
            await dataService.getSensors();

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/sensors'),
                expect.any(Object)
            );
        });

        it('getSensorById should call correct endpoint', async () => {
            await dataService.getSensorById(123);

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/sensors/123'),
                expect.any(Object)
            );
        });

        it('createSensor should POST to correct endpoint', async () => {
            const sensorData = { name: 'Test', type: 'AIR_QUALITY' };

            await dataService.createSensor(sensorData);

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/sensors'),
                expect.objectContaining({
                    method: 'POST',
                    body: JSON.stringify(sensorData)
                })
            );
        });

        it('updateSensor should PUT to correct endpoint', async () => {
            const sensorData = { name: 'Updated' };

            await dataService.updateSensor(123, sensorData);

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/sensors/123'),
                expect.objectContaining({
                    method: 'PUT',
                    body: JSON.stringify(sensorData)
                })
            );
        });

        it('deleteSensor should DELETE correct endpoint', async () => {
            await dataService.deleteSensor(123);

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/sensors/123'),
                expect.objectContaining({ method: 'DELETE' })
            );
        });

        it('getSensorStats should call correct endpoint', async () => {
            await dataService.getSensorStats();

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/sensors/stats'),
                expect.any(Object)
            );
        });
    });

    describe('Alert API Methods', () => {
        beforeEach(() => {
            fetch.mockResolvedValue({
                ok: true,
                status: 200,
                json: () => Promise.resolve({ data: [] })
            });
        });

        it('getAlerts should call correct endpoint', async () => {
            await dataService.getAlerts();

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/alerts'),
                expect.any(Object)
            );
        });

        it('getAlerts should pass query params', async () => {
            await dataService.getAlerts({ status: 'ACTIVE', severity: 'HIGH' });

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('status=ACTIVE'),
                expect.any(Object)
            );
        });

        it('acknowledgeAlert should PUT to correct endpoint', async () => {
            await dataService.acknowledgeAlert(456);

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/alerts/456/acknowledge'),
                expect.objectContaining({ method: 'PUT' })
            );
        });

        it('resolveAlert should PUT to correct endpoint', async () => {
            await dataService.resolveAlert(456);

            expect(fetch).toHaveBeenCalledWith(
                expect.stringContaining('/alerts/456/resolve'),
                expect.objectContaining({ method: 'PUT' })
            );
        });
    });

    describe('Report Methods', () => {
        it('getReportDownloadUrl should return correct URL', () => {
            const url = dataService.getReportDownloadUrl(789);

            expect(url).toBe('http://localhost:8080/api/v1/reports/789/download');
        });
    });

    describe('Error Handling', () => {
        it('should handle network errors', async () => {
            fetch.mockRejectedValueOnce(new Error('Network error'));

            await expect(dataService.get('/sensors'))
                .rejects.toThrow('Network error');
        });

        it('should handle JSON parse errors gracefully', async () => {
            fetch.mockResolvedValueOnce({
                ok: false,
                status: 500,
                json: () => Promise.reject(new Error('Invalid JSON'))
            });

            await expect(dataService.get('/sensors'))
                .rejects.toThrow();
        });
    });
});
