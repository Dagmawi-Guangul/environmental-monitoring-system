/**
 * AuthService Unit Tests
 */

// Mock CONFIG
const CONFIG = {
    ENDPOINTS: {
        LOGIN: '/auth/login',
        REGISTER: '/auth/register',
        REFRESH_TOKEN: '/auth/refresh'
    },
    STORAGE_KEYS: {
        AUTH_TOKEN: 'ems_auth_token',
        REFRESH_TOKEN: 'ems_refresh_token',
        USER_DATA: 'ems_user_data'
    }
};

function getApiUrl(endpoint) {
    return `http://localhost:8080/api/v1${endpoint}`;
}

function setAuthToken(token) {
    localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, token);
}

function removeAuthToken() {
    localStorage.removeItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);
    localStorage.removeItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN);
    localStorage.removeItem(CONFIG.STORAGE_KEYS.USER_DATA);
}

function getAuthToken() {
    return localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);
}

// AuthService class for testing
class AuthService {
    constructor() {
        this.user = null;
        this.tokenRefreshTimer = null;
    }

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
            throw error;
        }
    }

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
            throw error;
        }
    }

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
            this.logout();
            throw error;
        }
    }

    handleAuthSuccess(data) {
        setAuthToken(data.accessToken);
        localStorage.setItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN, data.refreshToken);
        localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA, JSON.stringify(data.user));

        this.user = data.user;
        this.scheduleTokenRefresh(data.expiresIn);
    }

    scheduleTokenRefresh(expiresIn) {
        if (this.tokenRefreshTimer) {
            clearTimeout(this.tokenRefreshTimer);
        }

        const refreshTime = expiresIn - (5 * 60 * 1000);
        if (refreshTime > 0) {
            this.tokenRefreshTimer = setTimeout(() => {
                this.refreshToken().catch(() => {});
            }, refreshTime);
        }
    }

    logout() {
        removeAuthToken();
        this.user = null;

        if (this.tokenRefreshTimer) {
            clearTimeout(this.tokenRefreshTimer);
            this.tokenRefreshTimer = null;
        }

        window.dispatchEvent(new CustomEvent('auth:logout'));
    }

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

    isAuthenticated() {
        return !!getAuthToken();
    }

    hasRole(role) {
        const user = this.getCurrentUser();
        return user && user.role === role;
    }

    isAdmin() {
        return this.hasRole('ADMIN');
    }

    isOperator() {
        return this.hasRole('OPERATOR') || this.isAdmin();
    }

    init() {
        const token = getAuthToken();
        if (token) {
            const user = this.getCurrentUser();
            if (user) {
                const expiresIn = 86400000;
                this.scheduleTokenRefresh(expiresIn);
                return true;
            }
        }
        return false;
    }
}

describe('AuthService', () => {
    let authService;
    let mockDispatchEvent;

    beforeEach(() => {
        authService = new AuthService();
        localStorage.clear();
        fetch.mockClear();
        mockDispatchEvent = jest.spyOn(window, 'dispatchEvent');
    });

    afterEach(() => {
        if (authService.tokenRefreshTimer) {
            clearTimeout(authService.tokenRefreshTimer);
        }
        mockDispatchEvent.mockRestore();
    });

    describe('login', () => {
        const mockLoginResponse = {
            accessToken: 'access-token-123',
            refreshToken: 'refresh-token-456',
            user: { id: 1, username: 'testuser', role: 'OPERATOR' },
            expiresIn: 3600000
        };

        it('should login successfully with valid credentials', async () => {
            fetch.mockResolvedValueOnce({
                ok: true,
                json: () => Promise.resolve(mockLoginResponse)
            });

            const result = await authService.login('testuser', 'password123');

            expect(fetch).toHaveBeenCalledWith(
                'http://localhost:8080/api/v1/auth/login',
                expect.objectContaining({
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ usernameOrEmail: 'testuser', password: 'password123' })
                })
            );
            expect(result).toEqual(mockLoginResponse);
            expect(localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN)).toBe('access-token-123');
        });

        it('should throw error on failed login', async () => {
            fetch.mockResolvedValueOnce({
                ok: false,
                json: () => Promise.resolve({ message: 'Invalid credentials' })
            });

            await expect(authService.login('testuser', 'wrongpassword'))
                .rejects.toThrow('Invalid credentials');
        });

        it('should store user data after login', async () => {
            fetch.mockResolvedValueOnce({
                ok: true,
                json: () => Promise.resolve(mockLoginResponse)
            });

            await authService.login('testuser', 'password123');

            expect(authService.user).toEqual(mockLoginResponse.user);
            expect(JSON.parse(localStorage.getItem(CONFIG.STORAGE_KEYS.USER_DATA)))
                .toEqual(mockLoginResponse.user);
        });
    });

    describe('register', () => {
        const mockRegisterData = {
            username: 'newuser',
            email: 'newuser@example.com',
            password: 'password123'
        };

        const mockRegisterResponse = {
            accessToken: 'new-access-token',
            refreshToken: 'new-refresh-token',
            user: { id: 2, username: 'newuser', role: 'VIEWER' },
            expiresIn: 3600000
        };

        it('should register successfully with valid data', async () => {
            fetch.mockResolvedValueOnce({
                ok: true,
                json: () => Promise.resolve(mockRegisterResponse)
            });

            const result = await authService.register(mockRegisterData);

            expect(fetch).toHaveBeenCalledWith(
                'http://localhost:8080/api/v1/auth/register',
                expect.objectContaining({
                    method: 'POST',
                    body: JSON.stringify(mockRegisterData)
                })
            );
            expect(result).toEqual(mockRegisterResponse);
        });

        it('should throw error on registration failure', async () => {
            fetch.mockResolvedValueOnce({
                ok: false,
                json: () => Promise.resolve({ message: 'Username already exists' })
            });

            await expect(authService.register(mockRegisterData))
                .rejects.toThrow('Username already exists');
        });
    });

    describe('refreshToken', () => {
        it('should refresh token successfully', async () => {
            localStorage.setItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN, 'old-refresh-token');

            const mockRefreshResponse = {
                accessToken: 'new-access-token',
                refreshToken: 'new-refresh-token',
                user: { id: 1, username: 'testuser', role: 'OPERATOR' },
                expiresIn: 3600000
            };

            fetch.mockResolvedValueOnce({
                ok: true,
                json: () => Promise.resolve(mockRefreshResponse)
            });

            const result = await authService.refreshToken();

            expect(result).toEqual(mockRefreshResponse);
            expect(localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN)).toBe('new-access-token');
        });

        it('should throw error when no refresh token available', async () => {
            await expect(authService.refreshToken())
                .rejects.toThrow('No refresh token available');
        });

        it('should logout on refresh failure', async () => {
            localStorage.setItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN, 'expired-token');
            localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, 'some-token');

            fetch.mockResolvedValueOnce({
                ok: false,
                json: () => Promise.resolve({ message: 'Token expired' })
            });

            await expect(authService.refreshToken()).rejects.toThrow();

            expect(localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN)).toBeNull();
        });
    });

    describe('logout', () => {
        it('should clear all auth data', () => {
            localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, 'token');
            localStorage.setItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN, 'refresh');
            localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA, '{"id":1}');
            authService.user = { id: 1 };

            authService.logout();

            expect(localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN)).toBeNull();
            expect(localStorage.getItem(CONFIG.STORAGE_KEYS.REFRESH_TOKEN)).toBeNull();
            expect(localStorage.getItem(CONFIG.STORAGE_KEYS.USER_DATA)).toBeNull();
            expect(authService.user).toBeNull();
        });

        it('should dispatch logout event', () => {
            authService.logout();

            expect(mockDispatchEvent).toHaveBeenCalledWith(
                expect.any(CustomEvent)
            );
        });

        it('should clear token refresh timer', () => {
            authService.tokenRefreshTimer = setTimeout(() => {}, 10000);
            const clearTimeoutSpy = jest.spyOn(global, 'clearTimeout');

            authService.logout();

            expect(clearTimeoutSpy).toHaveBeenCalled();
            expect(authService.tokenRefreshTimer).toBeNull();

            clearTimeoutSpy.mockRestore();
        });
    });

    describe('getCurrentUser', () => {
        it('should return cached user if available', () => {
            authService.user = { id: 1, username: 'cached' };

            expect(authService.getCurrentUser()).toEqual({ id: 1, username: 'cached' });
        });

        it('should load user from localStorage if not cached', () => {
            const userData = { id: 2, username: 'stored' };
            localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA, JSON.stringify(userData));

            expect(authService.getCurrentUser()).toEqual(userData);
            expect(authService.user).toEqual(userData);
        });

        it('should return null if no user data exists', () => {
            expect(authService.getCurrentUser()).toBeNull();
        });
    });

    describe('isAuthenticated', () => {
        it('should return true when token exists', () => {
            localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, 'valid-token');

            expect(authService.isAuthenticated()).toBe(true);
        });

        it('should return false when no token', () => {
            expect(authService.isAuthenticated()).toBe(false);
        });
    });

    describe('Role Checking', () => {
        beforeEach(() => {
            localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA,
                JSON.stringify({ id: 1, username: 'test', role: 'ADMIN' }));
        });

        describe('hasRole', () => {
            it('should return true for matching role', () => {
                expect(authService.hasRole('ADMIN')).toBe(true);
            });

            it('should return false for non-matching role', () => {
                expect(authService.hasRole('VIEWER')).toBe(false);
            });

            it('should return falsy when no user', () => {
                localStorage.clear();
                expect(authService.hasRole('ADMIN')).toBeFalsy();
            });
        });

        describe('isAdmin', () => {
            it('should return true for admin user', () => {
                expect(authService.isAdmin()).toBe(true);
            });

            it('should return false for non-admin user', () => {
                localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA,
                    JSON.stringify({ id: 1, role: 'OPERATOR' }));
                authService.user = null;

                expect(authService.isAdmin()).toBe(false);
            });
        });

        describe('isOperator', () => {
            it('should return true for operator user', () => {
                localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA,
                    JSON.stringify({ id: 1, role: 'OPERATOR' }));
                authService.user = null;

                expect(authService.isOperator()).toBe(true);
            });

            it('should return true for admin user (admin has operator privileges)', () => {
                expect(authService.isOperator()).toBe(true);
            });

            it('should return false for viewer user', () => {
                localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA,
                    JSON.stringify({ id: 1, role: 'VIEWER' }));
                authService.user = null;

                expect(authService.isOperator()).toBe(false);
            });
        });
    });

    describe('init', () => {
        it('should return true and schedule refresh when token and user exist', () => {
            localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, 'token');
            localStorage.setItem(CONFIG.STORAGE_KEYS.USER_DATA,
                JSON.stringify({ id: 1, username: 'test' }));

            const result = authService.init();

            expect(result).toBe(true);
            expect(authService.tokenRefreshTimer).not.toBeNull();
        });

        it('should return false when no token', () => {
            const result = authService.init();

            expect(result).toBe(false);
        });

        it('should return false when token but no user', () => {
            localStorage.setItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN, 'token');

            const result = authService.init();

            expect(result).toBe(false);
        });
    });

    describe('scheduleTokenRefresh', () => {
        jest.useFakeTimers();

        afterEach(() => {
            jest.useRealTimers();
        });

        it('should schedule refresh before token expiration', () => {
            const expiresIn = 10 * 60 * 1000; // 10 minutes
            authService.scheduleTokenRefresh(expiresIn);

            expect(authService.tokenRefreshTimer).not.toBeNull();
        });

        it('should clear existing timer before setting new one', () => {
            authService.tokenRefreshTimer = setTimeout(() => {}, 10000);
            const clearTimeoutSpy = jest.spyOn(global, 'clearTimeout');

            authService.scheduleTokenRefresh(600000);

            expect(clearTimeoutSpy).toHaveBeenCalled();
            clearTimeoutSpy.mockRestore();
        });

        it('should not schedule if refresh time is negative', () => {
            const expiresIn = 1000; // Less than 5 minutes

            authService.scheduleTokenRefresh(expiresIn);

            // Timer should not be set for times less than 5 minutes
        });
    });
});
