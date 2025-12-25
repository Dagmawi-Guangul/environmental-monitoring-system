/**
 * ChartManager Module
 * Manages all chart instances and updates
 */

import { CONFIG } from '../config.js';

class ChartManager {
    constructor() {
        this.charts = new Map();
        this.defaultOptions = {
            responsive: true,
            maintainAspectRatio: true,
            animation: {
                duration: CONFIG.CHARTS.ANIMATION_DURATION
            },
            plugins: {
                legend: {
                    display: true,
                    position: 'top'
                }
            }
        };
    }

    /**
     * Create a line chart
     */
    createLineChart(canvasId, data, options = {}) {
        const ctx = document.getElementById(canvasId);
        if (!ctx) {
            console.error(`Canvas element ${canvasId} not found`);
            return null;
        }

        const chart = new Chart(ctx, {
            type: 'line',
            data: data,
            options: {
                ...this.defaultOptions,
                ...options
            }
        });

        this.charts.set(canvasId, chart);
        return chart;
    }

    /**
     * Create a bar chart
     */
    createBarChart(canvasId, data, options = {}) {
        const ctx = document.getElementById(canvasId);
        if (!ctx) return null;

        const chart = new Chart(ctx, {
            type: 'bar',
            data: data,
            options: {
                ...this.defaultOptions,
                ...options
            }
        });

        this.charts.set(canvasId, chart);
        return chart;
    }

    /**
     * Update chart data
     */
    updateChart(canvasId, newData) {
        const chart = this.charts.get(canvasId);
        if (!chart) {
            console.warn(`Chart ${canvasId} not found`);
            return;
        }

        // Update datasets
        if (newData.datasets) {
            chart.data.datasets = newData.datasets;
        }

        // Update labels
        if (newData.labels) {
            chart.data.labels = newData.labels;
        }

        chart.update();
    }

    /**
     * Add data point to chart
     */
    addDataPoint(canvasId, datasetIndex, label, value) {
        const chart = this.charts.get(canvasId);
        if (!chart) return;

        chart.data.labels.push(label);
        chart.data.datasets[datasetIndex].data.push(value);

        // Limit data points
        if (chart.data.labels.length > CONFIG.CHARTS.MAX_DATA_POINTS) {
            chart.data.labels.shift();
            chart.data.datasets[datasetIndex].data.shift();
        }

        chart.update();
    }

    /**
     * Destroy chart
     */
    destroyChart(canvasId) {
        const chart = this.charts.get(canvasId);
        if (chart) {
            chart.destroy();
            this.charts.delete(canvasId);
        }
    }

    /**
     * Destroy all charts
     */
    destroyAll() {
        this.charts.forEach(chart => chart.destroy());
        this.charts.clear();
    }

    /**
     * Get chart instance
     */
    getChart(canvasId) {
        return this.charts.get(canvasId);
    }
}

export default new ChartManager();
