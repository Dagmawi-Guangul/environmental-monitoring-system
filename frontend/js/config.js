/**
 * Application Configuration
 */

export const CONFIG = {
    // API Configuration
    API_BASE_URL: 'http://localhost:8080/api/v1',
    WS_BASE_URL: 'http://localhost:8080',

    // API Endpoints
    ENDPOINTS: {
        // Authentication
        LOGIN: '/auth/login',
        REGISTER: '/auth/register',
        REFRESH_TOKEN: '/auth/refresh',

        // Sensors
        SENSORS: '/sensors',
        SENSOR_BY_ID: (id) => `/sensors/${id}`,
        SENSOR_STATS: '/sensors/stats',
        SENSORS_MAP: '/sensors/map',

        // Sensor Data
        DATA: '/data',
        DATA_REALTIME: '/data/realtime',
        DATA_HISTORICAL: '/data/historical',
        DATA_AGGREGATE: '/data/aggregate',

        // Aggregations
        AGGREGATIONS: '/aggregations',
        AGGREGATIONS_SENSOR: (sensorId) => `/aggregations/sensor/${sensorId}`,
        AGGREGATIONS_LATEST: (sensorId) => `/aggregations/sensor/${sensorId}/latest`,
        AGGREGATIONS_SUMMARY: (sensorId) => `/aggregations/sensor/${sensorId}/summary`,
        AGGREGATIONS_RANGE: (sensorId) => `/aggregations/sensor/${sensorId}/range`,
        AGGREGATIONS_COMPARE: '/aggregations/compare',
        AGGREGATIONS_TRIGGER: '/aggregations/trigger',
        AGGREGATIONS_STATS: '/aggregations/stats',

        // Alerts
        ALERTS: '/alerts',
        ALERT_BY_ID: (id) => `/alerts/${id}`,
        ALERT_ACKNOWLEDGE: (id) => `/alerts/${id}/acknowledge`,
        ALERT_RESOLVE: (id) => `/alerts/${id}/resolve`,
        ALERT_STATS: '/alerts/stats',

        // Alert Rules
        ALERT_RULES: '/alerts/rules',
        ALERT_RULE_BY_ID: (id) => `/alerts/rules/${id}`,
        ALERT_RULE_TOGGLE: (id) => `/alerts/rules/${id}/toggle`,

        // Reports
        REPORTS: '/reports',
        REPORT_BY_ID: (id) => `/reports/${id}`,
        REPORT_DOWNLOAD: (id) => `/reports/${id}/download`,
        REPORT_STATS: '/reports/stats',
        REPORT_TYPES: '/reports/types',
        REPORT_FORMATS: '/reports/formats',
        REPORT_MY: '/reports/my',
        REPORT_QUICK: (type) => `/reports/quick/${type}`,

        // Locations
        LOCATIONS: '/locations'
    },

    // WebSocket Configuration
    WEBSOCKET: {
        RECONNECT_INTERVAL: 5000,
        MAX_RECONNECT_ATTEMPTS: 10,
        HEARTBEAT_INTERVAL: 30000
    },

    // Chart Configuration
    CHARTS: {
        DEFAULT_TIMEFRAME: '24h',
        REFRESH_INTERVAL: 30000, // 30 seconds
        ANIMATION_DURATION: 750,
        MAX_DATA_POINTS: 100
    },

    // Notification Configuration
    NOTIFICATIONS: {
        DURATION: 5000,
        MAX_VISIBLE: 3
    },

    // Pagination
    PAGINATION: {
        DEFAULT_PAGE_SIZE: 20,
        PAGE_SIZE_OPTIONS: [10, 20, 50, 100]
    },

    // Local Storage Keys
    STORAGE_KEYS: {
        AUTH_TOKEN: 'ems_auth_token',
        REFRESH_TOKEN: 'ems_refresh_token',
        USER_DATA: 'ems_user_data',
        THEME: 'ems_theme',
        PREFERENCES: 'ems_preferences'
    },

    // Theme
    THEME: {
        LIGHT: 'light',
        DARK: 'dark'
    },

    // Sensor Types
    SENSOR_TYPES: {
        AIR_QUALITY: 'AIR_QUALITY',
        WEATHER: 'WEATHER',
        WATER_QUALITY: 'WATER_QUALITY',
        SOIL: 'SOIL',
        NOISE: 'NOISE',
        UV_RADIATION: 'UV_RADIATION'
    },

    // Sensor Status
    SENSOR_STATUS: {
        ACTIVE: 'ACTIVE',
        INACTIVE: 'INACTIVE',
        MAINTENANCE: 'MAINTENANCE',
        FAILED: 'FAILED'
    },

    // Alert Severity
    ALERT_SEVERITY: {
        LOW: 'LOW',
        MEDIUM: 'MEDIUM',
        HIGH: 'HIGH',
        CRITICAL: 'CRITICAL'
    },

    // User Roles
    USER_ROLES: {
        ADMIN: 'ADMIN',
        OPERATOR: 'OPERATOR',
        VIEWER: 'VIEWER'
    },

    // Date/Time Formats
    DATE_FORMATS: {
        DISPLAY: 'MMM DD, YYYY',
        DISPLAY_WITH_TIME: 'MMM DD, YYYY HH:mm',
        API: 'YYYY-MM-DDTHH:mm:ss',
        TIME_ONLY: 'HH:mm:ss'
    },

    // Map Configuration
    MAP: {
        DEFAULT_CENTER: [37.7749, -122.4194], // San Francisco
        DEFAULT_ZOOM: 10,
        TILE_LAYER: 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',
        ATTRIBUTION: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
    },

    // Chart Colors
    CHART_COLORS: {
        primary: '#3498db',
        secondary: '#2ecc71',
        warning: '#f39c12',
        danger: '#e74c3c',
        info: '#3498db',
        purple: '#9b59b6',
        teal: '#1abc9c'
    }
};

// Helper function to get full API URL
export function getApiUrl(endpoint) {
    return `${CONFIG.API_BASE_URL}${endpoint}`;
}

// Helper function to get WebSocket URL
export function getWsUrl(endpoint) {
    return `${CONFIG.WS_BASE_URL}${endpoint}`;
}

// Helper function to get auth token
export function getAuthToken() {
    return localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);
}

// Helper function to set auth token
export function setAuthToken(token) {
    localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, token);
}

// Helper function to remove auth token
export function removeAuthToken() {
    localStorage.removeItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);
    localStorage.removeItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN);
    localStorage.removeItem(CONFIG.STORAGE_KEYS.USER_DATA);
}

// Helper function to check if user is authenticated
export function isAuthenticated() {
    return !!getAuthToken();
}

// Helper function to format date
export function formatDate(date, format = CONFIG.DATE_FORMATS.DISPLAY_WITH_TIME) {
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

// Helper function to format relative time
export function formatRelativeTime(date) {
    const seconds = Math.floor((new Date() - new Date(date)) / 1000);

    if (seconds < 60) return 'just now';
    if (seconds < 3600) return `${Math.floor(seconds / 60)} minutes ago`;
    if (seconds < 86400) return `${Math.floor(seconds / 3600)} hours ago`;
    if (seconds < 604800) return `${Math.floor(seconds / 86400)} days ago`;

    return formatDate(date);
}

export default CONFIG;
