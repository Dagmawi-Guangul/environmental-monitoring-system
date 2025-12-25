/**
 * StateManager Module
 * Centralized application state management
 */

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

    /**
     * Get current state
     */
    getState() {
        return { ...this.state };
    }

    /**
     * Update state
     */
    setState(updates) {
        const oldState = { ...this.state };
        this.state = { ...this.state, ...updates };
        this.notifyListeners(oldState, this.state);
    }

    /**
     * Subscribe to state changes
     */
    subscribe(key, callback) {
        if (!this.listeners.has(key)) {
            this.listeners.set(key, []);
        }
        this.listeners.get(key).push(callback);

        // Return unsubscribe function
        return () => {
            const callbacks = this.listeners.get(key);
            const index = callbacks.indexOf(callback);
            if (index > -1) {
                callbacks.splice(index, 1);
            }
        };
    }

    /**
     * Notify listeners of state changes
     */
    notifyListeners(oldState, newState) {
        // Notify global listeners
        if (this.listeners.has('*')) {
            this.listeners.get('*').forEach(callback => {
                callback(newState, oldState);
            });
        }

        // Notify specific key listeners
        Object.keys(newState).forEach(key => {
            if (oldState[key] !== newState[key] && this.listeners.has(key)) {
                this.listeners.get(key).forEach(callback => {
                    callback(newState[key], oldState[key]);
                });
            }
        });
    }

    /**
     * Get specific state value
     */
    get(key) {
        return this.state[key];
    }

    /**
     * Set specific state value
     */
    set(key, value) {
        this.setState({ [key]: value });
    }

    /**
     * Clear all state (reset to initial values)
     */
    clear() {
        const oldState = { ...this.state };
        this.state = {
            sensors: [],
            alerts: [],
            currentPage: 'dashboard',
            theme: this.state.theme, // Preserve theme preference
            user: null,
            isLoading: false
        };
        this.notifyListeners(oldState, this.state);
    }
}

export default new StateManager();
