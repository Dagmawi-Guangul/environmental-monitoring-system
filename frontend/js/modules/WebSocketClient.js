/**
 * WebSocketClient Module
 * Maintains real-time connection to backend using STOMP over WebSocket
 */

import { CONFIG, getAuthToken } from '../config.js';

class WebSocketClient {
    constructor() {
        this.stompClient = null;
        this.socket = null;
        this.reconnectAttempts = 0;
        this.maxReconnectAttempts = CONFIG.WEBSOCKET.MAX_RECONNECT_ATTEMPTS;
        this.reconnectInterval = CONFIG.WEBSOCKET.RECONNECT_INTERVAL;
        this.heartbeatInterval = null;
        this.listeners = new Map();
        this.subscriptions = new Map();
        this.isConnected = false;
        this.pendingSubscriptions = [];
    }

    /**
     * Connect to WebSocket server using SockJS and STOMP
     */
    connect() {
        const wsUrl = `${CONFIG.WS_BASE_URL}/ws`;
        console.log('Connecting to WebSocket at:', wsUrl);

        try {
            // Check if SockJS is available
            if (typeof SockJS !== 'undefined') {
                this.socket = new SockJS(wsUrl);
            } else {
                // Fallback to native WebSocket
                const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
                const host = new URL(CONFIG.WS_BASE_URL).host || window.location.host;
                this.socket = new WebSocket(`${protocol}//${host}/ws`);
            }

            // Check if STOMP is available
            if (typeof Stomp !== 'undefined') {
                this.stompClient = Stomp.over(this.socket);

                // Disable debug logging in production
                this.stompClient.debug = (str) => {
                    if (CONFIG.DEBUG) {
                        console.log('STOMP:', str);
                    }
                };

                const headers = {};
                const token = getAuthToken();
                if (token) {
                    headers['Authorization'] = `Bearer ${token}`;
                }

                this.stompClient.connect(
                    headers,
                    this.handleConnect.bind(this),
                    this.handleError.bind(this)
                );
            } else {
                // Use raw WebSocket if STOMP is not available
                this.setupRawWebSocket();
            }
        } catch (error) {
            console.error('WebSocket connection error:', error);
            this.scheduleReconnect();
        }
    }

    /**
     * Setup raw WebSocket handlers (fallback when STOMP not available)
     */
    setupRawWebSocket() {
        this.socket.onopen = () => {
            console.log('WebSocket connected (raw mode)');
            this.isConnected = true;
            this.reconnectAttempts = 0;
            this.startHeartbeat();
            this.emit('connected', { timestamp: Date.now(), mode: 'raw' });
        };

        this.socket.onmessage = (event) => {
            this.handleMessage(event.data);
        };

        this.socket.onerror = (event) => {
            this.handleError(event);
        };

        this.socket.onclose = (event) => {
            this.handleClose(event);
        };
    }

    /**
     * Handle STOMP connection success
     */
    handleConnect(frame) {
        console.log('STOMP connected:', frame);
        this.isConnected = true;
        this.reconnectAttempts = 0;
        this.startHeartbeat();
        this.emit('connected', { timestamp: Date.now(), frame });

        // Subscribe to default channels
        this.subscribeToChannel('/topic/sensor-data', (message) => {
            this.emit('sensorData', message);
        });

        this.subscribeToChannel('/topic/alerts', (message) => {
            this.emit('alert', message);
        });

        this.subscribeToChannel('/topic/sensor-status', (message) => {
            this.emit('sensorStatus', message);
        });

        // Process pending subscriptions
        this.pendingSubscriptions.forEach(sub => {
            this.subscribeToChannel(sub.destination, sub.callback);
        });
        this.pendingSubscriptions = [];
    }

    /**
     * Subscribe to a STOMP destination
     */
    subscribeToChannel(destination, callback) {
        if (!this.isConnected || !this.stompClient) {
            this.pendingSubscriptions.push({ destination, callback });
            return null;
        }

        if (this.subscriptions.has(destination)) {
            console.log(`Already subscribed to ${destination}`);
            return this.subscriptions.get(destination);
        }

        const subscription = this.stompClient.subscribe(destination, (message) => {
            try {
                const data = JSON.parse(message.body);
                callback(data);
            } catch (error) {
                console.error('Error parsing STOMP message:', error);
                callback(message.body);
            }
        });

        this.subscriptions.set(destination, subscription);
        console.log(`Subscribed to ${destination}`);
        return subscription;
    }

    /**
     * Unsubscribe from a STOMP destination
     */
    unsubscribeFromChannel(destination) {
        const subscription = this.subscriptions.get(destination);
        if (subscription) {
            subscription.unsubscribe();
            this.subscriptions.delete(destination);
            console.log(`Unsubscribed from ${destination}`);
        }
    }

    /**
     * Handle incoming messages (raw mode)
     */
    handleMessage(data) {
        try {
            const message = JSON.parse(data);
            console.log('WebSocket message:', message);

            // Handle different message types
            if (message.type === 'sensor_data') {
                this.emit('sensorData', message.payload);
            } else if (message.type === 'alert') {
                this.emit('alert', message.payload);
            } else if (message.type === 'heartbeat') {
                this.send({ type: 'heartbeat_ack' });
            } else if (message.type === 'pong') {
                this.emit('pong', message);
            } else {
                this.emit('message', message);
            }
        } catch (error) {
            console.error('Error parsing WebSocket message:', error);
        }
    }

    /**
     * Handle errors
     */
    handleError(error) {
        console.error('WebSocket error:', error);
        this.isConnected = false;
        this.emit('error', error);
        this.scheduleReconnect();
    }

    /**
     * Handle connection close
     */
    handleClose(event) {
        console.log('WebSocket closed:', event?.code, event?.reason);
        this.isConnected = false;
        this.stopHeartbeat();
        this.subscriptions.clear();
        this.emit('disconnected', { code: event?.code, reason: event?.reason });

        if (!event?.wasClean) {
            this.scheduleReconnect();
        }
    }

    /**
     * Schedule reconnection attempt
     */
    scheduleReconnect() {
        if (this.reconnectAttempts >= this.maxReconnectAttempts) {
            console.error('Max reconnection attempts reached');
            this.emit('reconnectFailed');
            return;
        }

        this.reconnectAttempts++;
        const delay = this.reconnectInterval * Math.min(this.reconnectAttempts, 5);
        console.log(`Reconnecting in ${delay / 1000}s (attempt ${this.reconnectAttempts})`);

        setTimeout(() => {
            console.log('Attempting to reconnect...');
            this.connect();
        }, delay);
    }

    /**
     * Start heartbeat to keep connection alive
     */
    startHeartbeat() {
        this.heartbeatInterval = setInterval(() => {
            if (this.isConnected) {
                this.ping();
            }
        }, CONFIG.WEBSOCKET.HEARTBEAT_INTERVAL);
    }

    /**
     * Stop heartbeat
     */
    stopHeartbeat() {
        if (this.heartbeatInterval) {
            clearInterval(this.heartbeatInterval);
            this.heartbeatInterval = null;
        }
    }

    /**
     * Send message via STOMP
     */
    send(destination, data) {
        if (this.stompClient && this.isConnected) {
            this.stompClient.send(destination, {}, JSON.stringify(data));
        } else if (this.socket && this.socket.readyState === WebSocket.OPEN) {
            this.socket.send(JSON.stringify(data));
        } else {
            console.warn('WebSocket not connected, cannot send message');
        }
    }

    /**
     * Send ping to server
     */
    ping() {
        if (this.stompClient && this.isConnected) {
            this.stompClient.send('/app/ping', {}, '{}');
        }
    }

    /**
     * Send sensor data via WebSocket
     */
    sendSensorData(data) {
        this.send('/app/sensor-data', data);
    }

    /**
     * Subscribe to specific sensor updates
     */
    subscribeSensor(sensorId, callback) {
        const destination = `/topic/sensor/${sensorId}`;
        this.subscribeToChannel(destination, callback || ((data) => {
            this.emit('sensorData', data);
        }));
    }

    /**
     * Unsubscribe from sensor updates
     */
    unsubscribeSensor(sensorId) {
        this.unsubscribeFromChannel(`/topic/sensor/${sensorId}`);
    }

    /**
     * Subscribe to sensor by UUID
     */
    subscribeSensorUuid(uuid, callback) {
        const destination = `/topic/sensor/uuid/${uuid}`;
        this.subscribeToChannel(destination, callback || ((data) => {
            this.emit('sensorData', data);
        }));
    }

    /**
     * Subscribe to location updates
     */
    subscribeLocation(locationId, callback) {
        const destination = `/topic/location/${locationId}`;
        this.subscribeToChannel(destination, callback || ((data) => {
            this.emit('sensorData', data);
        }));
    }

    /**
     * Unsubscribe from location updates
     */
    unsubscribeLocation(locationId) {
        this.unsubscribeFromChannel(`/topic/location/${locationId}`);
    }

    /**
     * Subscribe to metric type updates
     */
    subscribeMetric(metricType, callback) {
        const destination = `/topic/metric/${metricType}`;
        this.subscribeToChannel(destination, callback || ((data) => {
            this.emit('sensorData', data);
        }));
    }

    /**
     * Unsubscribe from metric updates
     */
    unsubscribeMetric(metricType) {
        this.unsubscribeFromChannel(`/topic/metric/${metricType}`);
    }

    /**
     * Register event listener
     */
    on(event, callback) {
        if (!this.listeners.has(event)) {
            this.listeners.set(event, []);
        }
        this.listeners.get(event).push(callback);
    }

    /**
     * Unregister event listener
     */
    off(event, callback) {
        if (this.listeners.has(event)) {
            const callbacks = this.listeners.get(event);
            const index = callbacks.indexOf(callback);
            if (index > -1) {
                callbacks.splice(index, 1);
            }
        }
    }

    /**
     * Emit event to listeners
     */
    emit(event, data) {
        if (this.listeners.has(event)) {
            this.listeners.get(event).forEach(callback => {
                try {
                    callback(data);
                } catch (error) {
                    console.error(`Error in ${event} listener:`, error);
                }
            });
        }
    }

    /**
     * Disconnect WebSocket
     */
    disconnect() {
        console.log('Disconnecting WebSocket...');
        this.stopHeartbeat();

        // Unsubscribe from all channels
        this.subscriptions.forEach((subscription, destination) => {
            try {
                subscription.unsubscribe();
            } catch (e) {
                console.warn(`Error unsubscribing from ${destination}:`, e);
            }
        });
        this.subscriptions.clear();

        if (this.stompClient) {
            try {
                this.stompClient.disconnect(() => {
                    console.log('STOMP disconnected');
                });
            } catch (e) {
                console.warn('Error disconnecting STOMP:', e);
            }
            this.stompClient = null;
        }

        if (this.socket) {
            try {
                this.socket.close();
            } catch (e) {
                console.warn('Error closing socket:', e);
            }
            this.socket = null;
        }

        this.isConnected = false;
    }

    /**
     * Get connection status
     */
    getStatus() {
        return {
            isConnected: this.isConnected,
            reconnectAttempts: this.reconnectAttempts,
            subscriptionCount: this.subscriptions.size,
            readyState: this.socket ? this.socket.readyState : null
        };
    }
}

// Export singleton instance
export default new WebSocketClient();
