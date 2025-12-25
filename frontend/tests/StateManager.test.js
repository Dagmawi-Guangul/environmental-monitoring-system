/**
 * StateManager Unit Tests
 */

// Mock the module system for testing
class StateManager {
    constructor() {
        this.state = {
            sensors: [],
            alerts: [],
            currentPage: 'dashboard',
            theme: 'light',
            user: null,
            isLoading: false
        };
        this.listeners = new Map();
    }

    getState() {
        return { ...this.state };
    }

    setState(updates) {
        const oldState = { ...this.state };
        this.state = { ...this.state, ...updates };
        this.notifyListeners(oldState, this.state);
    }

    subscribe(key, callback) {
        if (!this.listeners.has(key)) {
            this.listeners.set(key, []);
        }
        this.listeners.get(key).push(callback);

        return () => {
            const callbacks = this.listeners.get(key);
            const index = callbacks.indexOf(callback);
            if (index > -1) {
                callbacks.splice(index, 1);
            }
        };
    }

    notifyListeners(oldState, newState) {
        if (this.listeners.has('*')) {
            this.listeners.get('*').forEach(callback => {
                callback(newState, oldState);
            });
        }

        Object.keys(newState).forEach(key => {
            if (oldState[key] !== newState[key] && this.listeners.has(key)) {
                this.listeners.get(key).forEach(callback => {
                    callback(newState[key], oldState[key]);
                });
            }
        });
    }

    get(key) {
        return this.state[key];
    }

    set(key, value) {
        this.setState({ [key]: value });
    }

    clear() {
        const oldState = { ...this.state };
        this.state = {
            sensors: [],
            alerts: [],
            currentPage: 'dashboard',
            theme: this.state.theme,
            user: null,
            isLoading: false
        };
        this.notifyListeners(oldState, this.state);
    }
}

describe('StateManager', () => {
    let stateManager;

    beforeEach(() => {
        stateManager = new StateManager();
    });

    describe('Initial State', () => {
        it('should have correct initial state', () => {
            const state = stateManager.getState();

            expect(state.sensors).toEqual([]);
            expect(state.alerts).toEqual([]);
            expect(state.currentPage).toBe('dashboard');
            expect(state.theme).toBe('light');
            expect(state.user).toBeNull();
            expect(state.isLoading).toBe(false);
        });

        it('should return a copy of state, not the original', () => {
            const state1 = stateManager.getState();
            const state2 = stateManager.getState();

            expect(state1).not.toBe(state2);
            expect(state1).toEqual(state2);
        });
    });

    describe('setState', () => {
        it('should update state with new values', () => {
            stateManager.setState({ isLoading: true });

            expect(stateManager.getState().isLoading).toBe(true);
        });

        it('should merge state updates', () => {
            stateManager.setState({ isLoading: true });
            stateManager.setState({ currentPage: 'sensors' });

            const state = stateManager.getState();
            expect(state.isLoading).toBe(true);
            expect(state.currentPage).toBe('sensors');
        });

        it('should update multiple values at once', () => {
            stateManager.setState({
                isLoading: true,
                currentPage: 'alerts',
                theme: 'dark'
            });

            const state = stateManager.getState();
            expect(state.isLoading).toBe(true);
            expect(state.currentPage).toBe('alerts');
            expect(state.theme).toBe('dark');
        });

        it('should handle array updates', () => {
            const sensors = [
                { id: 1, name: 'Sensor 1' },
                { id: 2, name: 'Sensor 2' }
            ];

            stateManager.setState({ sensors });

            expect(stateManager.getState().sensors).toEqual(sensors);
        });

        it('should handle object updates', () => {
            const user = { id: 1, name: 'John', role: 'ADMIN' };

            stateManager.setState({ user });

            expect(stateManager.getState().user).toEqual(user);
        });
    });

    describe('get', () => {
        it('should return specific state value', () => {
            expect(stateManager.get('currentPage')).toBe('dashboard');
            expect(stateManager.get('theme')).toBe('light');
        });

        it('should return undefined for non-existent keys', () => {
            expect(stateManager.get('nonExistent')).toBeUndefined();
        });
    });

    describe('set', () => {
        it('should set specific state value', () => {
            stateManager.set('currentPage', 'sensors');

            expect(stateManager.get('currentPage')).toBe('sensors');
        });

        it('should trigger listeners', () => {
            const callback = jest.fn();
            stateManager.subscribe('currentPage', callback);

            stateManager.set('currentPage', 'alerts');

            expect(callback).toHaveBeenCalledWith('alerts', 'dashboard');
        });
    });

    describe('subscribe', () => {
        it('should call listener when specific key changes', () => {
            const callback = jest.fn();
            stateManager.subscribe('currentPage', callback);

            stateManager.setState({ currentPage: 'sensors' });

            expect(callback).toHaveBeenCalledTimes(1);
            expect(callback).toHaveBeenCalledWith('sensors', 'dashboard');
        });

        it('should not call listener when different key changes', () => {
            const callback = jest.fn();
            stateManager.subscribe('currentPage', callback);

            stateManager.setState({ isLoading: true });

            expect(callback).not.toHaveBeenCalled();
        });

        it('should call global listener on any change', () => {
            const callback = jest.fn();
            stateManager.subscribe('*', callback);

            stateManager.setState({ isLoading: true });

            expect(callback).toHaveBeenCalledTimes(1);
        });

        it('should return unsubscribe function', () => {
            const callback = jest.fn();
            const unsubscribe = stateManager.subscribe('currentPage', callback);

            stateManager.setState({ currentPage: 'sensors' });
            expect(callback).toHaveBeenCalledTimes(1);

            unsubscribe();

            stateManager.setState({ currentPage: 'alerts' });
            expect(callback).toHaveBeenCalledTimes(1); // Still 1, not 2
        });

        it('should support multiple listeners for same key', () => {
            const callback1 = jest.fn();
            const callback2 = jest.fn();

            stateManager.subscribe('currentPage', callback1);
            stateManager.subscribe('currentPage', callback2);

            stateManager.setState({ currentPage: 'sensors' });

            expect(callback1).toHaveBeenCalledTimes(1);
            expect(callback2).toHaveBeenCalledTimes(1);
        });

        it('should not call listener when value is the same', () => {
            const callback = jest.fn();
            stateManager.subscribe('currentPage', callback);

            stateManager.setState({ currentPage: 'dashboard' }); // Same value

            expect(callback).not.toHaveBeenCalled();
        });
    });

    describe('clear', () => {
        it('should reset state to initial values', () => {
            stateManager.setState({
                sensors: [{ id: 1 }],
                alerts: [{ id: 1 }],
                currentPage: 'sensors',
                user: { name: 'John' },
                isLoading: true
            });

            stateManager.clear();

            const state = stateManager.getState();
            expect(state.sensors).toEqual([]);
            expect(state.alerts).toEqual([]);
            expect(state.currentPage).toBe('dashboard');
            expect(state.user).toBeNull();
            expect(state.isLoading).toBe(false);
        });

        it('should preserve theme preference', () => {
            stateManager.setState({ theme: 'dark' });

            stateManager.clear();

            expect(stateManager.get('theme')).toBe('dark');
        });

        it('should notify listeners on clear', () => {
            const callback = jest.fn();
            stateManager.subscribe('*', callback);

            stateManager.setState({ sensors: [{ id: 1 }] });
            callback.mockClear();

            stateManager.clear();

            expect(callback).toHaveBeenCalled();
        });
    });

    describe('Edge Cases', () => {
        it('should handle null values', () => {
            stateManager.setState({ user: { name: 'John' } });
            stateManager.setState({ user: null });

            expect(stateManager.get('user')).toBeNull();
        });

        it('should handle empty arrays', () => {
            stateManager.setState({ sensors: [{ id: 1 }] });
            stateManager.setState({ sensors: [] });

            expect(stateManager.get('sensors')).toEqual([]);
        });

        it('should handle nested objects', () => {
            const user = {
                id: 1,
                profile: {
                    name: 'John',
                    settings: {
                        notifications: true
                    }
                }
            };

            stateManager.setState({ user });

            expect(stateManager.get('user')).toEqual(user);
        });
    });
});
