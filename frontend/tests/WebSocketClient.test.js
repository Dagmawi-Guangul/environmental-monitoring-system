/**
 * WebSocketClient Unit Tests
 */

// Mock CONFIG
const CONFIG = {
    WS_BASE_URL: 'http://localhost:8080',
    WEBSOCKET: {
        RECONNECT_INTERVAL: 5000,
        MAX_RECONNECT_ATTEMPTS: 10,
        HEARTBEAT_INTERVAL: 30000
    },
    STORAGE_KEYS: {
        AUTH_TOKEN: 'ems_auth_token'
    }
};

function getWsUrl(endpoint) {
    return `${CONFIG.WS_BASE_URL}${endpoint}`;
}

function getAuthToken() {
    return localStorage.getItem(CONFIG.STORAGE_KEYS.AUTH_TOKEN);
}

// WebSocketClient class for testing (simplified version)
class WebSocketClient {
    constructor() {
        this.stompClient = null;
        this.socket = null;
        this.subscriptions = new Map();
        this.isConnected = false;
        this.reconnectAttempts = 0;
        this.reconnectTimer = null;
        this.heartbeatTimer = null;
        this.listeners = new Map();
    }

    // Synchronous connect for testing
    connectSync(mockStompClient) {
        this.stompClient = mockStompClient;
        this.isConnected = true;
        this.reconnectAttempts = 0;
        this.emit('connected', {});
    }

    disconnect() {
        this.stopHeartbeat();
        this.clearReconnect();

        if (this.stompClient && this.isConnected) {
            this.subscriptions.forEach((sub) => {
                if (sub && sub.unsubscribe) {
                    sub.unsubscribe();
                }
            });
            this.subscriptions.clear();

            if (this.stompClient.disconnect) {
                this.stompClient.disconnect(() => {});
            }
            this.isConnected = false;
            this.emit('disconnected');
        }
    }

    subscribe(destination, callback) {
        if (!this.isConnected || !this.stompClient) {
            console.error('WebSocket not connected');
            return null;
        }

        const subscription = this.stompClient.subscribe(destination, (message) => {
            try {
                const data = JSON.parse(message.body);
                callback(data);
            } catch (error) {
                console.error('Error parsing message:', error);
                callback(message.body);
            }
        });

        this.subscriptions.set(destination, subscription);
        return subscription;
    }

    unsubscribe(destination) {
        const subscription = this.subscriptions.get(destination);
        if (subscription) {
            subscription.unsubscribe();
            this.subscriptions.delete(destination);
        }
    }

    send(destination, data) {
        if (!this.isConnected || !this.stompClient) {
            console.error('WebSocket not connected');
            return false;
        }

        try {
            this.stompClient.send(destination, {}, JSON.stringify(data));
            return true;
        } catch (error) {
            console.error('Error sending message:', error);
            return false;
        }
    }

    scheduleReconnect() {
        if (this.reconnectAttempts >= CONFIG.WEBSOCKET.MAX_RECONNECT_ATTEMPTS) {
            this.emit('maxReconnectAttemptsReached');
            return;
        }

        this.clearReconnect();
        this.reconnectAttempts++;

        const delay = CONFIG.WEBSOCKET.RECONNECT_INTERVAL * Math.min(this.reconnectAttempts, 5);

        this.reconnectTimer = setTimeout(() => {
            this.emit('reconnecting', this.reconnectAttempts);
        }, delay);
    }

    clearReconnect() {
        if (this.reconnectTimer) {
            clearTimeout(this.reconnectTimer);
            this.reconnectTimer = null;
        }
    }

    startHeartbeat() {
        this.stopHeartbeat();
        this.heartbeatTimer = setInterval(() => {
            if (this.isConnected && this.stompClient) {
                this.send('/app/heartbeat', { timestamp: Date.now() });
            }
        }, CONFIG.WEBSOCKET.HEARTBEAT_INTERVAL);
    }

    stopHeartbeat() {
        if (this.heartbeatTimer) {
            clearInterval(this.heartbeatTimer);
            this.heartbeatTimer = null;
        }
    }

    on(event, callback) {
        if (!this.listeners.has(event)) {
            this.listeners.set(event, []);
        }
        this.listeners.get(event).push(callback);
    }

    off(event, callback) {
        if (this.listeners.has(event)) {
            const callbacks = this.listeners.get(event);
            const index = callbacks.indexOf(callback);
            if (index > -1) {
                callbacks.splice(index, 1);
            }
        }
    }

    emit(event, data) {
        if (this.listeners.has(event)) {
            this.listeners.get(event).forEach(callback => {
                callback(data);
            });
        }
    }

    getConnectionState() {
        return {
            isConnected: this.isConnected,
            reconnectAttempts: this.reconnectAttempts,
            subscriptionCount: this.subscriptions.size
        };
    }

    subscribeToSensorData(sensorId, callback) {
        return this.subscribe(`/topic/sensors/${sensorId}/data`, callback);
    }

    subscribeToAlerts(callback) {
        return this.subscribe('/topic/alerts', callback);
    }

    subscribeToAllSensorData(callback) {
        return this.subscribe('/topic/sensors/data', callback);
    }
}

describe('WebSocketClient', () => {
    let wsClient;
    let mockStompClient;

    beforeEach(() => {
        wsClient = new WebSocketClient();
        localStorage.clear();

        // Setup mock Stomp client
        mockStompClient = {
            connect: jest.fn(),
            disconnect: jest.fn((callback) => {
                if (callback) callback();
            }),
            subscribe: jest.fn((dest, cb) => ({
                id: 'sub-1',
                unsubscribe: jest.fn(),
                callback: cb
            })),
            send: jest.fn(),
            debug: null
        };
    });

    afterEach(() => {
        wsClient.disconnect();
    });

    describe('connectSync', () => {
        it('should set isConnected to true', () => {
            wsClient.connectSync(mockStompClient);

            expect(wsClient.isConnected).toBe(true);
        });

        it('should reset reconnect attempts', () => {
            wsClient.reconnectAttempts = 5;

            wsClient.connectSync(mockStompClient);

            expect(wsClient.reconnectAttempts).toBe(0);
        });

        it('should emit connected event', () => {
            const callback = jest.fn();
            wsClient.on('connected', callback);

            wsClient.connectSync(mockStompClient);

            expect(callback).toHaveBeenCalled();
        });

        it('should store stompClient reference', () => {
            wsClient.connectSync(mockStompClient);

            expect(wsClient.stompClient).toBe(mockStompClient);
        });
    });

    describe('disconnect', () => {
        beforeEach(() => {
            wsClient.connectSync(mockStompClient);
        });

        it('should call disconnect on stomp client', () => {
            wsClient.disconnect();

            expect(mockStompClient.disconnect).toHaveBeenCalled();
        });

        it('should set isConnected to false', () => {
            wsClient.disconnect();

            expect(wsClient.isConnected).toBe(false);
        });

        it('should clear all subscriptions', () => {
            wsClient.subscribe('/topic/test', jest.fn());
            expect(wsClient.subscriptions.size).toBe(1);

            wsClient.disconnect();

            expect(wsClient.subscriptions.size).toBe(0);
        });

        it('should emit disconnected event', () => {
            const callback = jest.fn();
            wsClient.on('disconnected', callback);

            wsClient.disconnect();

            expect(callback).toHaveBeenCalled();
        });

        it('should stop heartbeat', () => {
            wsClient.heartbeatTimer = setInterval(() => {}, 1000);
            const stopSpy = jest.spyOn(wsClient, 'stopHeartbeat');

            wsClient.disconnect();

            expect(stopSpy).toHaveBeenCalled();
        });

        it('should clear reconnect timer', () => {
            wsClient.reconnectTimer = setTimeout(() => {}, 1000);
            const clearSpy = jest.spyOn(wsClient, 'clearReconnect');

            wsClient.disconnect();

            expect(clearSpy).toHaveBeenCalled();
        });
    });

    describe('subscribe', () => {
        beforeEach(() => {
            wsClient.connectSync(mockStompClient);
        });

        it('should subscribe to destination', () => {
            wsClient.subscribe('/topic/test', jest.fn());

            expect(mockStompClient.subscribe).toHaveBeenCalledWith(
                '/topic/test',
                expect.any(Function)
            );
        });

        it('should store subscription', () => {
            wsClient.subscribe('/topic/test', jest.fn());

            expect(wsClient.subscriptions.has('/topic/test')).toBe(true);
        });

        it('should return subscription object', () => {
            const sub = wsClient.subscribe('/topic/test', jest.fn());

            expect(sub).toBeDefined();
            expect(sub.id).toBe('sub-1');
        });

        it('should return null when not connected', () => {
            wsClient.isConnected = false;
            const consoleSpy = jest.spyOn(console, 'error').mockImplementation();

            const result = wsClient.subscribe('/topic/test', jest.fn());

            expect(result).toBeNull();
            expect(consoleSpy).toHaveBeenCalledWith('WebSocket not connected');
            consoleSpy.mockRestore();
        });

        it('should parse JSON message body', () => {
            const callback = jest.fn();
            wsClient.subscribe('/topic/test', callback);

            // Get the callback that was passed to stomp subscribe
            const stompCallback = mockStompClient.subscribe.mock.calls[0][1];
            stompCallback({ body: '{"id": 1, "value": 42}' });

            expect(callback).toHaveBeenCalledWith({ id: 1, value: 42 });
        });

        it('should handle non-JSON message body', () => {
            const callback = jest.fn();
            const consoleSpy = jest.spyOn(console, 'error').mockImplementation();

            wsClient.subscribe('/topic/test', callback);

            const stompCallback = mockStompClient.subscribe.mock.calls[0][1];
            stompCallback({ body: 'plain text' });

            expect(callback).toHaveBeenCalledWith('plain text');
            consoleSpy.mockRestore();
        });
    });

    describe('unsubscribe', () => {
        beforeEach(() => {
            wsClient.connectSync(mockStompClient);
        });

        it('should unsubscribe from destination', () => {
            const mockUnsubscribe = jest.fn();
            mockStompClient.subscribe.mockReturnValue({
                id: 'sub-1',
                unsubscribe: mockUnsubscribe
            });

            wsClient.subscribe('/topic/test', jest.fn());
            wsClient.unsubscribe('/topic/test');

            expect(mockUnsubscribe).toHaveBeenCalled();
        });

        it('should remove subscription from map', () => {
            wsClient.subscribe('/topic/test', jest.fn());
            expect(wsClient.subscriptions.has('/topic/test')).toBe(true);

            wsClient.unsubscribe('/topic/test');

            expect(wsClient.subscriptions.has('/topic/test')).toBe(false);
        });

        it('should handle unsubscribe for non-existent subscription', () => {
            // Should not throw
            expect(() => wsClient.unsubscribe('/topic/nonexistent')).not.toThrow();
        });
    });

    describe('send', () => {
        beforeEach(() => {
            wsClient.connectSync(mockStompClient);
        });

        it('should send message to destination', () => {
            const data = { value: 42 };

            wsClient.send('/app/test', data);

            expect(mockStompClient.send).toHaveBeenCalledWith(
                '/app/test',
                {},
                JSON.stringify(data)
            );
        });

        it('should return true on success', () => {
            const result = wsClient.send('/app/test', { value: 42 });

            expect(result).toBe(true);
        });

        it('should return false when not connected', () => {
            wsClient.isConnected = false;
            const consoleSpy = jest.spyOn(console, 'error').mockImplementation();

            const result = wsClient.send('/app/test', { value: 42 });

            expect(result).toBe(false);
            consoleSpy.mockRestore();
        });

        it('should return false on send error', () => {
            mockStompClient.send.mockImplementation(() => {
                throw new Error('Send failed');
            });
            const consoleSpy = jest.spyOn(console, 'error').mockImplementation();

            const result = wsClient.send('/app/test', { value: 42 });

            expect(result).toBe(false);
            consoleSpy.mockRestore();
        });
    });

    describe('scheduleReconnect', () => {
        it('should schedule reconnect attempt', () => {
            wsClient.scheduleReconnect();

            expect(wsClient.reconnectTimer).not.toBeNull();
        });

        it('should increment reconnect attempts', () => {
            wsClient.scheduleReconnect();

            expect(wsClient.reconnectAttempts).toBe(1);
        });

        it('should stop when max attempts reached', () => {
            wsClient.reconnectAttempts = CONFIG.WEBSOCKET.MAX_RECONNECT_ATTEMPTS;

            const callback = jest.fn();
            wsClient.on('maxReconnectAttemptsReached', callback);

            wsClient.scheduleReconnect();

            expect(callback).toHaveBeenCalled();
            expect(wsClient.reconnectTimer).toBeNull();
        });

        it('should clear previous reconnect timer', () => {
            wsClient.reconnectTimer = setTimeout(() => {}, 10000);
            const clearSpy = jest.spyOn(wsClient, 'clearReconnect');

            wsClient.scheduleReconnect();

            expect(clearSpy).toHaveBeenCalled();
        });
    });

    describe('clearReconnect', () => {
        it('should clear reconnect timer', () => {
            wsClient.reconnectTimer = setTimeout(() => {}, 10000);

            wsClient.clearReconnect();

            expect(wsClient.reconnectTimer).toBeNull();
        });

        it('should handle null timer', () => {
            wsClient.reconnectTimer = null;

            expect(() => wsClient.clearReconnect()).not.toThrow();
        });
    });

    describe('Event Emitter', () => {
        it('should add listener with on()', () => {
            const callback = jest.fn();

            wsClient.on('test', callback);

            expect(wsClient.listeners.has('test')).toBe(true);
            expect(wsClient.listeners.get('test')).toContain(callback);
        });

        it('should remove listener with off()', () => {
            const callback = jest.fn();

            wsClient.on('test', callback);
            wsClient.off('test', callback);

            expect(wsClient.listeners.get('test')).not.toContain(callback);
        });

        it('should call listeners on emit()', () => {
            const callback1 = jest.fn();
            const callback2 = jest.fn();

            wsClient.on('test', callback1);
            wsClient.on('test', callback2);

            wsClient.emit('test', { data: 'value' });

            expect(callback1).toHaveBeenCalledWith({ data: 'value' });
            expect(callback2).toHaveBeenCalledWith({ data: 'value' });
        });

        it('should handle emit for non-existent event', () => {
            expect(() => wsClient.emit('nonexistent', {})).not.toThrow();
        });

        it('should support multiple events', () => {
            const callback1 = jest.fn();
            const callback2 = jest.fn();

            wsClient.on('event1', callback1);
            wsClient.on('event2', callback2);

            wsClient.emit('event1', 'data1');
            wsClient.emit('event2', 'data2');

            expect(callback1).toHaveBeenCalledWith('data1');
            expect(callback2).toHaveBeenCalledWith('data2');
        });
    });

    describe('getConnectionState', () => {
        it('should return correct state when disconnected', () => {
            const state = wsClient.getConnectionState();

            expect(state).toEqual({
                isConnected: false,
                reconnectAttempts: 0,
                subscriptionCount: 0
            });
        });

        it('should return correct state when connected with subscriptions', () => {
            wsClient.connectSync(mockStompClient);
            wsClient.subscribe('/topic/test1', jest.fn());
            wsClient.subscribe('/topic/test2', jest.fn());

            const state = wsClient.getConnectionState();

            expect(state).toEqual({
                isConnected: true,
                reconnectAttempts: 0,
                subscriptionCount: 2
            });
        });
    });

    describe('Convenience Subscription Methods', () => {
        beforeEach(() => {
            wsClient.connectSync(mockStompClient);
        });

        it('subscribeToSensorData should subscribe to sensor topic', () => {
            wsClient.subscribeToSensorData(123, jest.fn());

            expect(mockStompClient.subscribe).toHaveBeenCalledWith(
                '/topic/sensors/123/data',
                expect.any(Function)
            );
        });

        it('subscribeToAlerts should subscribe to alerts topic', () => {
            wsClient.subscribeToAlerts(jest.fn());

            expect(mockStompClient.subscribe).toHaveBeenCalledWith(
                '/topic/alerts',
                expect.any(Function)
            );
        });

        it('subscribeToAllSensorData should subscribe to all sensors topic', () => {
            wsClient.subscribeToAllSensorData(jest.fn());

            expect(mockStompClient.subscribe).toHaveBeenCalledWith(
                '/topic/sensors/data',
                expect.any(Function)
            );
        });
    });

    describe('Heartbeat', () => {
        beforeEach(() => {
            wsClient.connectSync(mockStompClient);
        });

        it('startHeartbeat should set interval', () => {
            wsClient.startHeartbeat();

            expect(wsClient.heartbeatTimer).not.toBeNull();
        });

        it('stopHeartbeat should clear interval', () => {
            wsClient.startHeartbeat();
            expect(wsClient.heartbeatTimer).not.toBeNull();

            wsClient.stopHeartbeat();

            expect(wsClient.heartbeatTimer).toBeNull();
        });

        it('startHeartbeat should clear existing timer first', () => {
            wsClient.startHeartbeat();
            const firstTimer = wsClient.heartbeatTimer;

            wsClient.startHeartbeat();

            expect(wsClient.heartbeatTimer).not.toBe(firstTimer);
        });
    });

    describe('Edge Cases', () => {
        it('should handle multiple subscriptions to same destination', () => {
            wsClient.connectSync(mockStompClient);

            wsClient.subscribe('/topic/test', jest.fn());
            wsClient.subscribe('/topic/test', jest.fn()); // Overwrites

            expect(wsClient.subscriptions.size).toBe(1);
        });

        it('should handle disconnect when not connected', () => {
            expect(() => wsClient.disconnect()).not.toThrow();
        });

        it('should handle off() for non-existent event', () => {
            expect(() => wsClient.off('nonexistent', jest.fn())).not.toThrow();
        });

        it('should handle off() for callback not in list', () => {
            wsClient.on('test', jest.fn());

            expect(() => wsClient.off('test', jest.fn())).not.toThrow();
        });
    });
});
