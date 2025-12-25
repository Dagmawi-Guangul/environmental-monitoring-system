/**
 * NotificationSystem Module
 * Manages alerts and user notifications (toast + browser notifications)
 */

import { CONFIG } from '../config.js';

class NotificationSystem {
    constructor() {
        this.container = null;
        this.notifications = [];
        this.browserNotificationsEnabled = false;
        this.browserNotificationPermission = 'default';
    }

    /**
     * Initialize notification system
     */
    init() {
        this.container = document.getElementById('toast-container');
        if (!this.container) {
            console.error('Toast container not found');
        }

        // Check browser notification support and permission
        this.checkBrowserNotificationSupport();

        // Load saved preference
        const savedPref = localStorage.getItem(CONFIG.STORAGE_KEYS.PREFERENCES);
        if (savedPref) {
            try {
                const prefs = JSON.parse(savedPref);
                this.browserNotificationsEnabled = prefs.browserNotifications || false;
            } catch (e) {
                this.browserNotificationsEnabled = false;
            }
        }
    }

    /**
     * Check browser notification support and permission
     */
    checkBrowserNotificationSupport() {
        if (!('Notification' in window)) {
            console.log('Browser does not support notifications');
            return false;
        }

        this.browserNotificationPermission = Notification.permission;
        return true;
    }

    /**
     * Request browser notification permission
     */
    async requestBrowserPermission() {
        if (!('Notification' in window)) {
            this.warning('Browser notifications are not supported');
            return false;
        }

        if (Notification.permission === 'granted') {
            this.browserNotificationPermission = 'granted';
            this.browserNotificationsEnabled = true;
            this.saveBrowserNotificationPreference(true);
            return true;
        }

        if (Notification.permission === 'denied') {
            this.warning('Browser notifications are blocked. Please enable them in your browser settings.');
            return false;
        }

        try {
            const permission = await Notification.requestPermission();
            this.browserNotificationPermission = permission;

            if (permission === 'granted') {
                this.browserNotificationsEnabled = true;
                this.saveBrowserNotificationPreference(true);
                this.success('Browser notifications enabled');

                // Show a test notification
                this.showBrowserNotification(
                    'Notifications Enabled',
                    'You will now receive browser notifications for alerts.',
                    'info'
                );
                return true;
            } else {
                this.info('Browser notifications permission denied');
                return false;
            }
        } catch (error) {
            console.error('Error requesting notification permission:', error);
            return false;
        }
    }

    /**
     * Toggle browser notifications
     */
    async toggleBrowserNotifications() {
        if (this.browserNotificationsEnabled) {
            // Disable
            this.browserNotificationsEnabled = false;
            this.saveBrowserNotificationPreference(false);
            this.info('Browser notifications disabled');
            return false;
        } else {
            // Enable - request permission if needed
            const granted = await this.requestBrowserPermission();
            return granted;
        }
    }

    /**
     * Save browser notification preference
     */
    saveBrowserNotificationPreference(enabled) {
        let prefs = {};
        const savedPref = localStorage.getItem(CONFIG.STORAGE_KEYS.PREFERENCES);
        if (savedPref) {
            try {
                prefs = JSON.parse(savedPref);
            } catch (e) {
                prefs = {};
            }
        }
        prefs.browserNotifications = enabled;
        localStorage.setItem(CONFIG.STORAGE_KEYS.PREFERENCES, JSON.stringify(prefs));
    }

    /**
     * Get browser notification status
     */
    getBrowserNotificationStatus() {
        return {
            supported: 'Notification' in window,
            permission: this.browserNotificationPermission,
            enabled: this.browserNotificationsEnabled
        };
    }

    /**
     * Show browser notification
     */
    showBrowserNotification(title, body, type = 'info', data = {}) {
        if (!this.browserNotificationsEnabled) {
            return;
        }

        if (Notification.permission !== 'granted') {
            return;
        }

        // Determine icon based on type
        const icons = {
            success: '/assets/icons/notification-success.png',
            error: '/assets/icons/notification-error.png',
            warning: '/assets/icons/notification-warning.png',
            info: '/assets/icons/notification-info.png',
            alert: '/assets/icons/notification-alert.png'
        };

        try {
            const notification = new Notification(title, {
                body: body,
                icon: icons[type] || icons.info,
                badge: '/assets/icons/favicon.png',
                tag: data.id || `notification-${Date.now()}`,
                requireInteraction: type === 'error' || type === 'alert',
                data: data
            });

            // Handle click
            notification.onclick = () => {
                window.focus();
                notification.close();

                // Navigate to alerts page if it's an alert notification
                if (data.alertId) {
                    window.location.hash = '#alerts';
                }
            };

            // Auto-close after 10 seconds (except for critical)
            if (type !== 'error' && type !== 'alert') {
                setTimeout(() => notification.close(), 10000);
            }

            return notification;
        } catch (error) {
            console.error('Error showing browser notification:', error);
        }
    }

    /**
     * Show alert as browser notification
     */
    showAlertBrowserNotification(alert) {
        if (!this.browserNotificationsEnabled) {
            return;
        }

        const severityTitles = {
            CRITICAL: 'CRITICAL ALERT',
            HIGH: 'High Priority Alert',
            MEDIUM: 'Alert',
            LOW: 'Low Priority Alert'
        };

        const title = severityTitles[alert.severity] || 'Alert';
        const body = alert.message || 'A new alert has been triggered';

        // Determine notification type based on severity
        let notificationType = 'info';
        if (alert.severity === 'CRITICAL') {
            notificationType = 'error';
        } else if (alert.severity === 'HIGH') {
            notificationType = 'warning';
        } else if (alert.severity === 'MEDIUM') {
            notificationType = 'alert';
        }

        this.showBrowserNotification(title, body, notificationType, {
            alertId: alert.id,
            sensorId: alert.sensorId,
            severity: alert.severity
        });
    }

    /**
     * Show notification
     */
    show(message, type = 'info', duration = CONFIG.NOTIFICATIONS.DURATION) {
        if (!this.container) {
            console.error('Notification system not initialized');
            return;
        }

        const notification = this.createNotification(message, type);
        this.notifications.push(notification);

        // Limit visible notifications
        if (this.notifications.length > CONFIG.NOTIFICATIONS.MAX_VISIBLE) {
            const oldest = this.notifications.shift();
            oldest.remove();
        }

        this.container.appendChild(notification);

        // Auto-dismiss
        setTimeout(() => {
            this.dismiss(notification);
        }, duration);
    }

    /**
     * Create notification element
     */
    createNotification(message, type) {
        const toast = document.createElement('div');
        toast.className = `toast toast-${type}`;

        const icons = {
            success: 'fa-check-circle',
            error: 'fa-exclamation-circle',
            warning: 'fa-exclamation-triangle',
            info: 'fa-info-circle'
        };

        toast.innerHTML = `
            <div class="toast-icon">
                <i class="fas ${icons[type] || icons.info}"></i>
            </div>
            <div class="toast-content">
                <p>${message}</p>
            </div>
        `;

        // Click to dismiss
        toast.addEventListener('click', () => this.dismiss(toast));

        return toast;
    }

    /**
     * Dismiss notification
     */
    dismiss(notification) {
        notification.style.animation = 'slideOut 0.3s ease-out';
        setTimeout(() => {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
            const index = this.notifications.indexOf(notification);
            if (index > -1) {
                this.notifications.splice(index, 1);
            }
        }, 300);
    }

    /**
     * Show success notification
     */
    success(message) {
        this.show(message, 'success');
    }

    /**
     * Show error notification
     */
    error(message) {
        this.show(message, 'error');
    }

    /**
     * Show warning notification
     */
    warning(message) {
        this.show(message, 'warning');
    }

    /**
     * Show info notification
     */
    info(message) {
        this.show(message, 'info');
    }
}

export default new NotificationSystem();
