/**
 * AuthService Module
 * Handles user authentication and token management
 */

import { CONFIG, getApiUrl, setAuthToken, removeAuthToken, getAuthToken } from '../config.js';

class AuthService {
    constructor() {
        this.user = null;
        this.tokenRefreshTimer = null;
    }

    /**
     * Login user
     */
    async login(usernameOrEmail, password) {
        try {
            const response = await fetch(getApiUrl(CONFIG.ENDPOINTS.LOGIN), {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({ usernameOrEmail, password })
            });

            if (!response.ok) {
                const error = await response.json();
                throw new Error(error.message || 'Login failed');
            }

            const data = await response.json();
            this.handleAuthSuccess(data);
            return data;
        } catch (error) {
            console.error('Login error:', error);
            throw error;
        }
    }

    /**
     * Register new user
     */
    async register(userData) {
        try {
            const response = await fetch(getApiUrl(CONFIG.ENDPOINTS.REGISTER), {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(userData)
            });

            if (!response.ok) {
                const error = await response.json();
                throw new Error(error.message || 'Registration failed');
            }

            const data = await response.json();
            this.handleAuthSuccess(data);
            return data;
        } catch (error) {
            console.error('Registration error:', error);
            throw error;
        }
    }

    /**
     * Refresh access token
     */
    async refreshToken() {
        const refreshToken = localStorage.getItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN);
        if (!refreshToken) {
            throw new Error('No refresh token available');
        }

        try {
            const response = await fetch(getApiUrl(CONFIG.ENDPOINTS.REFRESH_TOKEN), {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({ refreshToken })
            });

            if (!response.ok) {
                throw new Error('Token refresh failed');
            }

            const data = await response.json();
            this.handleAuthSuccess(data);
            return data;
        } catch (error) {
            console.error('Token refresh error:', error);
            this.logout();
            throw error;
        }
    }

    /**
     * Handle successful authentication
     */
    handleAuthSuccess(data) {
        // Store tokens
        setAuthToken(data.accessToken);
        localStorage.setItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN, data.refreshToken);
        localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA, JSON.stringify(data.user));

        // Set user
        this.user = data.user;

        // Schedule token refresh (5 minutes before expiration)
        this.scheduleTokenRefresh(data.expiresIn);
    }

    /**
     * Schedule token refresh
     */
    scheduleTokenRefresh(expiresIn) {
        if (this.tokenRefreshTimer) {
            clearTimeout(this.tokenRefreshTimer);
        }

        // Refresh 5 minutes before expiration
        const refreshTime = expiresIn - (5 * 60 * 1000);
        if (refreshTime > 0) {
            this.tokenRefreshTimer = setTimeout(() => {
                this.refreshToken().catch(console.error);
            }, refreshTime);
        }
    }

    /**
     * Logout user
     */
    logout() {
        removeAuthToken();
        this.user = null;

        if (this.tokenRefreshTimer) {
            clearTimeout(this.tokenRefreshTimer);
            this.tokenRefreshTimer = null;
        }

        // Dispatch logout event
        window.dispatchEvent(new CustomEvent('auth:logout'));
    }

    /**
     * Get current user
     */
    getCurrentUser() {
        if (this.user) {
            return this.user;
        }

        const userData = localStorage.getItem(CONFIG.STORAGE_KEYS.USER_DATA);
        if (userData) {
            this.user = JSON.parse(userData);
            return this.user;
        }

        return null;
    }

    /**
     * Check if user is authenticated
     */
    isAuthenticated() {
        return !!getAuthToken();
    }

    /**
     * Check if user has role
     */
    hasRole(role) {
        const user = this.getCurrentUser();
        return user && user.role === role;
    }

    /**
     * Check if user is admin
     */
    isAdmin() {
        return this.hasRole('ADMIN');
    }

    /**
     * Check if user is operator
     */
    isOperator() {
        return this.hasRole('OPERATOR') || this.isAdmin();
    }

    /**
     * Initialize auth state from storage
     */
    init() {
        const token = getAuthToken();
        if (token) {
            const user = this.getCurrentUser();
            if (user) {
                // Schedule token refresh
                const expiresIn = 86400000; // Default to 24 hours
                this.scheduleTokenRefresh(expiresIn);
                return true;
            }
        }
        return false;
    }
}

// Export singleton instance
export default new AuthService();
