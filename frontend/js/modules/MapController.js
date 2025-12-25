/**
 * MapController Module
 * Handles map interactions and overlays including heat maps
 */

import { CONFIG } from '../config.js';

class MapController {
    constructor() {
        this.map = null;
        this.markers = new Map();
        this.markerClusterGroup = null;
        this.clusteringEnabled = true;
        this.heatmapLayer = null;
        this.heatmapEnabled = false;
        this.heatmapData = [];
        this.currentMetric = 'temperature';
        this.markersVisible = true;
    }

    /**
     * Initialize map
     */
    init(containerId) {
        const container = document.getElementById(containerId);
        if (!container) {
            console.error('Map container not found');
            return;
        }

        // Create map instance
        this.map = L.map(containerId).setView(
            CONFIG.MAP.DEFAULT_CENTER,
            CONFIG.MAP.DEFAULT_ZOOM
        );

        // Add tile layer
        L.tileLayer(CONFIG.MAP.TILE_LAYER, {
            attribution: CONFIG.MAP.ATTRIBUTION,
            maxZoom: 18
        }).addTo(this.map);

        // Initialize marker cluster group
        if (window.L.markerClusterGroup) {
            this.markerClusterGroup = L.markerClusterGroup({
                maxClusterRadius: 50,
                spiderfyOnMaxZoom: true,
                showCoverageOnHover: false,
                zoomToBoundsOnClick: true,
                disableClusteringAtZoom: 16
            });
            this.map.addLayer(this.markerClusterGroup);
        }

        return this.map;
    }

    /**
     * Toggle clustering on/off
     */
    toggleClustering() {
        this.clusteringEnabled = !this.clusteringEnabled;
        this.refreshMarkers();
        return this.clusteringEnabled;
    }

    /**
     * Set clustering enabled state
     */
    setClusteringEnabled(enabled) {
        if (this.clusteringEnabled !== enabled) {
            this.clusteringEnabled = enabled;
            this.refreshMarkers();
        }
    }

    /**
     * Refresh all markers (re-add to map with current settings)
     */
    refreshMarkers() {
        if (!this.map) return;

        // Remove all markers from map/cluster
        if (this.markerClusterGroup) {
            this.markerClusterGroup.clearLayers();
        }
        this.markers.forEach(marker => marker.remove());

        // Re-add markers based on clustering setting
        this.markers.forEach(marker => {
            if (this.clusteringEnabled && this.markerClusterGroup) {
                this.markerClusterGroup.addLayer(marker);
            } else {
                marker.addTo(this.map);
            }
        });
    }

    /**
     * Add sensor marker to map
     */
    addSensorMarker(sensor) {
        if (!this.map) return;

        const { id, name, location_lat, location_lng, type, status } = sensor;

        if (!location_lat || !location_lng) return;

        // Define marker icon based on sensor type and status
        const iconColors = {
            ACTIVE: '#2ecc71',
            INACTIVE: '#95a5a6',
            MAINTENANCE: '#f39c12',
            FAILED: '#e74c3c'
        };

        const icon = L.divIcon({
            className: 'custom-marker',
            html: `<div style="background-color: ${iconColors[status]};
                              width: 30px;
                              height: 30px;
                              border-radius: 50%;
                              border: 3px solid white;
                              box-shadow: 0 2px 4px rgba(0,0,0,0.3);"></div>`,
            iconSize: [30, 30]
        });

        const marker = L.marker([location_lat, location_lng], { icon })
            .bindPopup(this.createPopupContent(sensor));

        // Add to cluster group or directly to map
        if (this.clusteringEnabled && this.markerClusterGroup) {
            this.markerClusterGroup.addLayer(marker);
        } else {
            marker.addTo(this.map);
        }

        this.markers.set(id, marker);

        return marker;
    }

    /**
     * Create popup content for sensor
     */
    createPopupContent(sensor) {
        return `
            <div style="min-width: 200px;">
                <h3 style="margin: 0 0 10px 0; color: #2c3e50;">${sensor.name}</h3>
                <p style="margin: 5px 0;"><strong>Type:</strong> ${sensor.type}</p>
                <p style="margin: 5px 0;"><strong>Status:</strong>
                    <span style="color: ${this.getStatusColor(sensor.status)}">${sensor.status}</span>
                </p>
                <button onclick="viewSensorDetails('${sensor.id}')"
                        style="margin-top: 10px; padding: 5px 10px;
                               background: #3498db; color: white;
                               border: none; border-radius: 4px; cursor: pointer;">
                    View Details
                </button>
            </div>
        `;
    }

    /**
     * Get status color
     */
    getStatusColor(status) {
        const colors = {
            ACTIVE: '#2ecc71',
            INACTIVE: '#95a5a6',
            MAINTENANCE: '#f39c12',
            FAILED: '#e74c3c'
        };
        return colors[status] || '#95a5a6';
    }

    /**
     * Remove sensor marker
     */
    removeSensorMarker(sensorId) {
        const marker = this.markers.get(sensorId);
        if (marker) {
            marker.remove();
            this.markers.delete(sensorId);
        }
    }

    /**
     * Clear all markers
     */
    clearMarkers() {
        if (this.markerClusterGroup) {
            this.markerClusterGroup.clearLayers();
        }
        this.markers.forEach(marker => marker.remove());
        this.markers.clear();
    }

    /**
     * Show/Hide markers
     */
    setMarkersVisible(visible) {
        this.markersVisible = visible;
        this.markers.forEach(marker => {
            if (visible) {
                marker.addTo(this.map);
            } else {
                marker.remove();
            }
        });
    }

    /**
     * Center map on sensor
     */
    centerOnSensor(sensorId, zoom = 15) {
        const marker = this.markers.get(sensorId);
        if (marker) {
            this.map.setView(marker.getLatLng(), zoom);
            marker.openPopup();
        }
    }

    /**
     * Fit map to show all markers
     */
    fitToMarkers() {
        if (this.markers.size === 0) return;

        const group = L.featureGroup(Array.from(this.markers.values()));
        this.map.fitBounds(group.getBounds().pad(0.1));
    }

    /**
     * Set heat map data from sensor readings
     * @param {Array} sensorData - Array of {lat, lng, value, sensorId, metric}
     */
    setHeatmapData(sensorData) {
        this.heatmapData = sensorData;

        if (this.heatmapEnabled) {
            this.updateHeatmap();
        }
    }

    /**
     * Update heat map data for a specific metric
     */
    updateHeatmapForMetric(metric) {
        this.currentMetric = metric;
        if (this.heatmapEnabled) {
            this.updateHeatmap();
        }
    }

    /**
     * Get heat map gradient colors based on metric
     */
    getHeatmapGradient(metric) {
        const gradients = {
            temperature: {
                0.0: 'blue',
                0.25: 'cyan',
                0.5: 'lime',
                0.75: 'yellow',
                1.0: 'red'
            },
            humidity: {
                0.0: '#ffffd9',
                0.25: '#c7e9b4',
                0.5: '#7fcdbb',
                0.75: '#41b6c4',
                1.0: '#253494'
            },
            pm25: {
                0.0: '#00e400',  // Good (green)
                0.25: '#ffff00', // Moderate (yellow)
                0.5: '#ff7e00',  // Unhealthy for Sensitive (orange)
                0.75: '#ff0000', // Unhealthy (red)
                1.0: '#99004c'   // Very Unhealthy/Hazardous (purple)
            },
            co2: {
                0.0: '#00e400',
                0.25: '#92d050',
                0.5: '#ffff00',
                0.75: '#ff7e00',
                1.0: '#ff0000'
            },
            noise: {
                0.0: '#2ecc71',
                0.25: '#27ae60',
                0.5: '#f1c40f',
                0.75: '#e67e22',
                1.0: '#e74c3c'
            },
            default: {
                0.0: 'blue',
                0.4: 'cyan',
                0.6: 'lime',
                0.8: 'yellow',
                1.0: 'red'
            }
        };

        return gradients[metric] || gradients.default;
    }

    /**
     * Toggle heat map layer on/off
     */
    toggleHeatmap() {
        this.heatmapEnabled = !this.heatmapEnabled;

        if (this.heatmapEnabled) {
            this.updateHeatmap();
        } else {
            this.removeHeatmap();
        }

        return this.heatmapEnabled;
    }

    /**
     * Enable heat map
     */
    enableHeatmap() {
        if (!this.heatmapEnabled) {
            this.heatmapEnabled = true;
            this.updateHeatmap();
        }
    }

    /**
     * Disable heat map
     */
    disableHeatmap() {
        if (this.heatmapEnabled) {
            this.heatmapEnabled = false;
            this.removeHeatmap();
        }
    }

    /**
     * Update heat map layer with current data
     */
    updateHeatmap() {
        if (!this.map || !window.L.heatLayer) {
            console.warn('Leaflet.heat plugin not loaded');
            return;
        }

        // Remove existing heat map
        this.removeHeatmap();

        // Filter data for current metric and prepare heat map points
        const filteredData = this.heatmapData.filter(
            d => d.metric === this.currentMetric || !d.metric
        );

        if (filteredData.length === 0) {
            console.log('No heat map data available for metric:', this.currentMetric);
            return;
        }

        // Normalize values to 0-1 range for intensity
        const values = filteredData.map(d => d.value);
        const minVal = Math.min(...values);
        const maxVal = Math.max(...values);
        const range = maxVal - minVal || 1;

        const heatData = filteredData.map(d => {
            const normalizedValue = (d.value - minVal) / range;
            return [d.lat, d.lng, normalizedValue];
        });

        // Create heat map layer
        this.heatmapLayer = L.heatLayer(heatData, {
            radius: 35,
            blur: 25,
            maxZoom: 17,
            max: 1.0,
            gradient: this.getHeatmapGradient(this.currentMetric)
        }).addTo(this.map);
    }

    /**
     * Remove heat map layer from map
     */
    removeHeatmap() {
        if (this.heatmapLayer) {
            this.map.removeLayer(this.heatmapLayer);
            this.heatmapLayer = null;
        }
    }

    /**
     * Generate simulated heat map data from sensors
     * Used when actual sensor readings aren't available
     */
    generateHeatmapDataFromSensors(sensors, metric = 'temperature') {
        const heatData = [];

        sensors.forEach(sensor => {
            if (sensor.location_lat && sensor.location_lng) {
                // Generate random value for demonstration
                // In production, this would use actual sensor readings
                let value;
                switch (metric) {
                    case 'temperature':
                        value = 15 + Math.random() * 25; // 15-40 degrees
                        break;
                    case 'humidity':
                        value = 30 + Math.random() * 50; // 30-80%
                        break;
                    case 'pm25':
                        value = Math.random() * 150; // 0-150 µg/m³
                        break;
                    case 'co2':
                        value = 350 + Math.random() * 650; // 350-1000 ppm
                        break;
                    case 'noise':
                        value = 30 + Math.random() * 60; // 30-90 dB
                        break;
                    default:
                        value = Math.random() * 100;
                }

                heatData.push({
                    lat: sensor.location_lat,
                    lng: sensor.location_lng,
                    value: value,
                    sensorId: sensor.id,
                    metric: metric
                });

                // Add some interpolated points around the sensor
                // to create a smoother heat map
                const spread = 0.01; // ~1km at equator
                for (let i = 0; i < 5; i++) {
                    const offsetLat = (Math.random() - 0.5) * spread;
                    const offsetLng = (Math.random() - 0.5) * spread;
                    const offsetValue = value * (0.7 + Math.random() * 0.3);

                    heatData.push({
                        lat: sensor.location_lat + offsetLat,
                        lng: sensor.location_lng + offsetLng,
                        value: offsetValue,
                        sensorId: sensor.id,
                        metric: metric
                    });
                }
            }
        });

        return heatData;
    }

    /**
     * Set heat map data from sensor data with actual readings
     */
    setHeatmapDataFromReadings(sensorReadings) {
        const heatData = [];

        sensorReadings.forEach(reading => {
            if (reading.sensor && reading.sensor.location_lat && reading.sensor.location_lng) {
                Object.entries(reading.metrics || {}).forEach(([metric, value]) => {
                    if (typeof value === 'number') {
                        heatData.push({
                            lat: reading.sensor.location_lat,
                            lng: reading.sensor.location_lng,
                            value: value,
                            sensorId: reading.sensor.id,
                            metric: metric.toLowerCase()
                        });
                    }
                });
            }
        });

        this.heatmapData = heatData;

        if (this.heatmapEnabled) {
            this.updateHeatmap();
        }
    }

    /**
     * Get available metrics from current heat map data
     */
    getAvailableMetrics() {
        const metrics = new Set();
        this.heatmapData.forEach(d => {
            if (d.metric) {
                metrics.add(d.metric);
            }
        });
        return Array.from(metrics);
    }

    /**
     * Get heat map status
     */
    getHeatmapStatus() {
        return {
            enabled: this.heatmapEnabled,
            metric: this.currentMetric,
            dataPoints: this.heatmapData.length
        };
    }

    /**
     * Destroy map
     */
    destroy() {
        if (this.map) {
            this.removeHeatmap();
            this.map.remove();
            this.map = null;
            this.markers.clear();
            this.heatmapData = [];
        }
    }
}

export default new MapController();
