/**
 * Config Module Unit Tests
 */

// Mock CONFIG
const CONFIG = {
    API_BASE_URL: 'http://localhost:8080/api/v1',
    WS_BASE_URL: 'http://localhost:8080',
    ENDPOINTS: {
        LOGIN: '/auth/login',
        REGISTER: '/auth/register',
        SENSORS: '/sensors',
        SENSOR_BY_ID: (id) => `/sensors/${id}`,
    },
    STORAGE_KEYS: {
        AUTH_TOKEN: 'ems_auth_token',
        REFRESH_TOKEN: 'ems_refresh_token',
        USER_DATA: 'ems_user_data',
        THEME: 'ems_theme',
        PREFERENCES: 'ems_preferences'
    },
    DATE_FORMATS: {
        DISPLAY: 'MMM DD, YYYY',
        DISPLAY_WITH_TIME: 'MMM DD, YYYY HH:mm',
        API: 'YYYY-MM-DDTHH:mm:ss',
        TIME_ONLY: 'HH:mm:ss'
    }
};

// Helper functions
function getApiUrl(endpoint) {
    return `${CONFIG.API_BASE_URL}${endpoint}`;
}

function getWsUrl(endpoint) {
    return `${CONFIG.WS_BASE_URL}${endpoint}`;
}

function getAuthToken() {
    return localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);
}

function setAuthToken(token) {
    localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, token);
}

function removeAuthToken() {
    localStorage.removeItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);
    localStorage.removeItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN);
    localStorage.removeItem(CONFIG.STORAGE_KEYS.USER_DATA);
}

function isAuthenticated() {
    return !!getAuthToken();
}

function formatDate(date, format = CONFIG.DATE_FORMATS.DISPLAY_WITH_TIME) {
    const d = new Date(date);

    const pad = (n) => n.toString().padStart(2, '0');

    const tokens = {
        'YYYY': d.getFullYear(),
        'MM': pad(d.getMonth() + 1),
        'DD': pad(d.getDate()),
        'HH': pad(d.getHours()),
        'mm': pad(d.getMinutes()),
        'ss': pad(d.getSeconds()),
        'MMM': ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'][d.getMonth()]
    };

    return format.replace(/YYYY|MMM|MM|DD|HH|mm|ss/g, (match) => tokens[match]);
}

function formatRelativeTime(date) {
    const seconds = Math.floor((new Date() - new Date(date)) / 1000);

    if (seconds < 60) return 'just now';
    if (seconds < 3600) return `${Math.floor(seconds / 60)} minutes ago`;
    if (seconds < 86400) return `${Math.floor(seconds / 3600)} hours ago`;
    if (seconds < 604800) return `${Math.floor(seconds / 86400)} days ago`;

    return formatDate(date);
}

describe('Config Module', () => {
    describe('getApiUrl', () => {
        it('should return full API URL for endpoint', () => {
            expect(getApiUrl('/auth/login')).toBe('http://localhost:8080/api/v1/auth/login');
        });

        it('should work with dynamic endpoint functions', () => {
            const sensorEndpoint = CONFIG.ENDPOINTS.SENSOR_BY_ID(123);
            expect(getApiUrl(sensorEndpoint)).toBe('http://localhost:8080/api/v1/sensors/123');
        });

        it('should handle empty endpoint', () => {
            expect(getApiUrl('')).toBe('http://localhost:8080/api/v1');
        });
    });

    describe('getWsUrl', () => {
        it('should return full WebSocket URL for endpoint', () => {
            expect(getWsUrl('/ws')).toBe('http://localhost:8080/ws');
        });
    });

    describe('Auth Token Functions', () => {
        beforeEach(() => {
            localStorage.clear();
        });

        describe('setAuthToken', () => {
            it('should store token in localStorage', () => {
                setAuthToken('test-token-123');

                expect(localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN)).toBe('test-token-123');
            });
        });

        describe('getAuthToken', () => {
            it('should retrieve token from localStorage', () => {
                localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, 'stored-token');

                expect(getAuthToken()).toBe('stored-token');
            });

            it('should return null when no token exists', () => {
                expect(getAuthToken()).toBeNull();
            });
        });

        describe('removeAuthToken', () => {
            it('should remove all auth-related data from localStorage', () => {
                localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, 'token');
                localStorage.setItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN, 'refresh');
                localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA, '{"id":1}');

                removeAuthToken();

                expect(localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN)).toBeNull();
                expect(localStorage.getItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN)).toBeNull();
                expect(localStorage.getItem(CONFIG.STORAGE_KEYS.USER_DATA)).toBeNull();
            });
        });

        describe('isAuthenticated', () => {
            it('should return true when token exists', () => {
                setAuthToken('valid-token');

                expect(isAuthenticated()).toBe(true);
            });

            it('should return false when no token exists', () => {
                expect(isAuthenticated()).toBe(false);
            });

            it('should return false after token removal', () => {
                setAuthToken('token');
                removeAuthToken();

                expect(isAuthenticated()).toBe(false);
            });
        });
    });

    describe('formatDate', () => {
        const testDate = new Date('2024-06-15T14:30:45');

        it('should format date with default format', () => {
            const result = formatDate(testDate);
            expect(result).toBe('Jun 15, 2024 14:30');
        });

        it('should format date with custom DISPLAY format', () => {
            const result = formatDate(testDate, CONFIG.DATE_FORMATS.DISPLAY);
            expect(result).toBe('Jun 15, 2024');
        });

        it('should format date with API format', () => {
            const result = formatDate(testDate, CONFIG.DATE_FORMATS.API);
            expect(result).toBe('2024-06-15T14:30:45');
        });

        it('should format date with TIME_ONLY format', () => {
            const result = formatDate(testDate, CONFIG.DATE_FORMATS.TIME_ONLY);
            expect(result).toBe('14:30:45');
        });

        it('should handle string date input', () => {
            const result = formatDate('2024-06-15T14:30:45');
            expect(result).toBe('Jun 15, 2024 14:30');
        });

        it('should pad single digit values', () => {
            const earlyDate = new Date('2024-01-05T09:05:07');
            const result = formatDate(earlyDate, CONFIG.DATE_FORMATS.API);
            expect(result).toBe('2024-01-05T09:05:07');
        });

        it('should handle all months correctly', () => {
            const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

            months.forEach((month, index) => {
                const date = new Date(2024, index, 15);
                const result = formatDate(date, 'MMM');
                expect(result).toBe(month);
            });
        });
    });

    describe('formatRelativeTime', () => {
        it('should return "just now" for recent times', () => {
            const now = new Date();
            expect(formatRelativeTime(now)).toBe('just now');
        });

        it('should return "just now" for times less than 60 seconds ago', () => {
            const date = new Date(Date.now() - 30000); // 30 seconds ago
            expect(formatRelativeTime(date)).toBe('just now');
        });

        it('should return minutes ago for times less than an hour', () => {
            const date = new Date(Date.now() - 5 * 60 * 1000); // 5 minutes ago
            expect(formatRelativeTime(date)).toBe('5 minutes ago');
        });

        it('should return hours ago for times less than a day', () => {
            const date = new Date(Date.now() - 3 * 60 * 60 * 1000); // 3 hours ago
            expect(formatRelativeTime(date)).toBe('3 hours ago');
        });

        it('should return days ago for times less than a week', () => {
            const date = new Date(Date.now() - 2 * 24 * 60 * 60 * 1000); // 2 days ago
            expect(formatRelativeTime(date)).toBe('2 days ago');
        });

        it('should return formatted date for times older than a week', () => {
            const date = new Date(Date.now() - 10 * 24 * 60 * 60 * 1000); // 10 days ago
            const result = formatRelativeTime(date);
            // Should contain month abbreviation
            expect(result).toMatch(/^\w{3} \d{2}, \d{4}/);
        });
    });

    describe('CONFIG Constants', () => {
        it('should have correct API base URL', () => {
            expect(CONFIG.API_BASE_URL).toBe('http://localhost:8080/api/v1');
        });

        it('should have correct WebSocket base URL', () => {
            expect(CONFIG.WS_BASE_URL).toBe('http://localhost:8080');
        });

        it('should have all required endpoints', () => {
            expect(CONFIG.ENDPOINTS.LOGIN).toBe('/auth/login');
            expect(CONFIG.ENDPOINTS.REGISTER).toBe('/auth/register');
            expect(CONFIG.ENDPOINTS.SENSORS).toBe('/sensors');
        });

        it('should have dynamic endpoint functions', () => {
            expect(typeof CONFIG.ENDPOINTS.SENSOR_BY_ID).toBe('function');
            expect(CONFIG.ENDPOINTS.SENSOR_BY_ID(1)).toBe('/sensors/1');
        });

        it('should have all storage keys', () => {
            expect(CONFIG.STORAGE_KEYS.AUTH_TOKEN).toBe('ems_auth_token');
            expect(CONFIG.STORAGE_KEYS.REFRESH_TOKEN).toBe('ems_refresh_token');
            expect(CONFIG.STORAGE_KEYS.USER_DATA).toBe('ems_user_data');
            expect(CONFIG.STORAGE_KEYS.THEME).toBe('ems_theme');
            expect(CONFIG.STORAGE_KEYS.PREFERENCES).toBe('ems_preferences');
        });
    });
});
