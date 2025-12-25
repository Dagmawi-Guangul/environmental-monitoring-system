package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.*;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.*;
import com.environmental.monitoring.repository.AlertRepository;
import com.environmental.monitoring.repository.AlertRuleRepository;
import com.environmental.monitoring.repository.SensorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final AlertRepository alertRepository;
    private final AlertRuleRepository alertRuleRepository;
    private final SensorRepository sensorRepository;
    private final WebSocketService webSocketService;

    public AlertService(AlertRepository alertRepository,
                        AlertRuleRepository alertRuleRepository,
                        SensorRepository sensorRepository,
                        WebSocketService webSocketService) {
        this.alertRepository = alertRepository;
        this.alertRuleRepository = alertRuleRepository;
        this.sensorRepository = sensorRepository;
        this.webSocketService = webSocketService;
    }

    // ========================================
    // Alert CRUD Operations
    // ========================================

    public AlertResponse createAlert(AlertRequest request) {
        Sensor sensor = sensorRepository.findById(request.getSensorId())
                .orElseThrow(() -> new ResourceNotFoundException("Sensor not found with id: " + request.getSensorId()));

        Alert alert = new Alert();
        alert.setSensor(sensor);
        alert.setMessage(request.getMessage());
        alert.setSeverity(request.getSeverity());
        alert.setMetricType(request.getMetricType());
        alert.setActualValue(request.getActualValue());
        alert.setThresholdValue(request.getThresholdValue());
        alert.setTriggeredAt(LocalDateTime.now());

        if (request.getAlertRuleId() != null) {
            AlertRule rule = alertRuleRepository.findById(request.getAlertRuleId()).orElse(null);
            alert.setAlertRule(rule);
        }

        Alert savedAlert = alertRepository.save(alert);
        log.info("Created alert {} for sensor {}", savedAlert.getId(), sensor.getName());

        // Broadcast alert via WebSocket
        broadcastAlert(savedAlert);

        return new AlertResponse(savedAlert);
    }

    public AlertResponse getAlertById(Long id) {
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found with id: " + id));
        return new AlertResponse(alert);
    }

    public PageResponse<AlertResponse> getAlerts(Long sensorId, AlertStatus status,
                                                  AlertSeverity severity,
                                                  LocalDateTime startTime, LocalDateTime endTime,
                                                  Pageable pageable) {
        Page<Alert> alerts = alertRepository.findAlerts(sensorId, status, severity, startTime, endTime, pageable);
        return new PageResponse<>(alerts.map(AlertResponse::new));
    }

    public PageResponse<AlertResponse> getAlertsBySensor(Long sensorId, Pageable pageable) {
        Page<Alert> alerts = alertRepository.findBySensorId(sensorId, pageable);
        return new PageResponse<>(alerts.map(AlertResponse::new));
    }

    public List<AlertResponse> getActiveAlerts() {
        return alertRepository.findActiveAlerts().stream()
                .map(AlertResponse::new)
                .collect(Collectors.toList());
    }

    public AlertResponse acknowledgeAlert(Long id, String username) {
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found with id: " + id));

        alert.acknowledge(username);
        Alert savedAlert = alertRepository.save(alert);
        log.info("Alert {} acknowledged by {}", id, username);

        return new AlertResponse(savedAlert);
    }

    public AlertResponse resolveAlert(Long id, String username, String notes) {
        Alert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found with id: " + id));

        alert.resolve(username, notes);
        Alert savedAlert = alertRepository.save(alert);
        log.info("Alert {} resolved by {}", id, username);

        return new AlertResponse(savedAlert);
    }

    public void deleteAlert(Long id) {
        if (!alertRepository.existsById(id)) {
            throw new ResourceNotFoundException("Alert not found with id: " + id);
        }
        alertRepository.deleteById(id);
        log.info("Deleted alert {}", id);
    }

    // ========================================
    // Alert Rule CRUD Operations
    // ========================================

    public AlertRuleResponse createAlertRule(AlertRuleRequest request, String username) {
        AlertRule rule = new AlertRule();
        rule.setName(request.getName());
        rule.setDescription(request.getDescription());
        rule.setMetricType(request.getMetricType());
        rule.setComparisonOperator(request.getComparisonOperator());
        rule.setThresholdValue(request.getThresholdValue());
        rule.setThresholdValueSecondary(request.getThresholdValueSecondary());
        rule.setSeverity(request.getSeverity());
        rule.setCooldownMinutes(request.getCooldownMinutes());
        rule.setConsecutiveReadings(request.getConsecutiveReadings());
        rule.setEnabled(request.getEnabled() != null ? request.getEnabled() : true);
        rule.setNotificationEmail(request.getNotificationEmail());
        rule.setNotificationWebhook(request.getNotificationWebhook());
        rule.setCreatedBy(username);

        if (request.getSensorId() != null) {
            Sensor sensor = sensorRepository.findById(request.getSensorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sensor not found with id: " + request.getSensorId()));
            rule.setSensor(sensor);
        }

        if (request.getSensorType() != null) {
            rule.setSensorType(request.getSensorType());
        }

        AlertRule savedRule = alertRuleRepository.save(rule);
        log.info("Created alert rule: {}", savedRule.getName());

        return new AlertRuleResponse(savedRule);
    }

    public AlertRuleResponse getAlertRuleById(Long id) {
        AlertRule rule = alertRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert rule not found with id: " + id));
        return new AlertRuleResponse(rule);
    }

    public PageResponse<AlertRuleResponse> getAlertRules(Long sensorId, SensorType sensorType,
                                                          String metricType, AlertSeverity severity,
                                                          Boolean enabled, Pageable pageable) {
        Page<AlertRule> rules = alertRuleRepository.findRules(sensorId, sensorType, metricType, severity, enabled, pageable);
        return new PageResponse<>(rules.map(AlertRuleResponse::new));
    }

    public AlertRuleResponse updateAlertRule(Long id, AlertRuleRequest request) {
        AlertRule rule = alertRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert rule not found with id: " + id));

        rule.setName(request.getName());
        rule.setDescription(request.getDescription());
        rule.setMetricType(request.getMetricType());
        rule.setComparisonOperator(request.getComparisonOperator());
        rule.setThresholdValue(request.getThresholdValue());
        rule.setThresholdValueSecondary(request.getThresholdValueSecondary());
        rule.setSeverity(request.getSeverity());
        rule.setCooldownMinutes(request.getCooldownMinutes());
        rule.setConsecutiveReadings(request.getConsecutiveReadings());
        rule.setEnabled(request.getEnabled());
        rule.setNotificationEmail(request.getNotificationEmail());
        rule.setNotificationWebhook(request.getNotificationWebhook());

        if (request.getSensorId() != null) {
            Sensor sensor = sensorRepository.findById(request.getSensorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sensor not found with id: " + request.getSensorId()));
            rule.setSensor(sensor);
        } else {
            rule.setSensor(null);
        }

        rule.setSensorType(request.getSensorType());

        AlertRule savedRule = alertRuleRepository.save(rule);
        log.info("Updated alert rule: {}", savedRule.getName());

        return new AlertRuleResponse(savedRule);
    }

    public void toggleAlertRule(Long id, boolean enabled) {
        AlertRule rule = alertRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert rule not found with id: " + id));
        rule.setEnabled(enabled);
        alertRuleRepository.save(rule);
        log.info("Alert rule {} {} ", id, enabled ? "enabled" : "disabled");
    }

    public void deleteAlertRule(Long id) {
        if (!alertRuleRepository.existsById(id)) {
            throw new ResourceNotFoundException("Alert rule not found with id: " + id);
        }
        alertRuleRepository.deleteById(id);
        log.info("Deleted alert rule {}", id);
    }

    // ========================================
    // Alert Rule Engine
    // ========================================

    /**
     * Evaluate sensor data against alert rules and create alerts if thresholds are exceeded
     */
    public void evaluateSensorData(Sensor sensor, String metricType, BigDecimal value) {
        if (sensor == null || metricType == null || value == null) {
            return;
        }

        // Find applicable rules for this sensor and metric
        List<AlertRule> rules = alertRuleRepository.findApplicableRules(
                sensor.getId(), sensor.getType(), metricType);

        for (AlertRule rule : rules) {
            evaluateRule(sensor, metricType, value, rule);
        }
    }

    private void evaluateRule(Sensor sensor, String metricType, BigDecimal value, AlertRule rule) {
        // Check if rule is enabled
        if (!rule.getEnabled()) {
            return;
        }

        // Check if cooldown has expired
        if (!rule.isCooldownExpired()) {
            log.debug("Rule {} is in cooldown period", rule.getName());
            return;
        }

        // Evaluate the threshold
        if (rule.evaluate(value)) {
            // Threshold exceeded - create alert
            createAlertFromRule(sensor, metricType, value, rule);
        }
    }

    private void createAlertFromRule(Sensor sensor, String metricType, BigDecimal value, AlertRule rule) {
        String message = generateAlertMessage(sensor, metricType, value, rule);

        Alert alert = new Alert();
        alert.setSensor(sensor);
        alert.setAlertRule(rule);
        alert.setMessage(message);
        alert.setSeverity(rule.getSeverity());
        alert.setMetricType(metricType);
        alert.setActualValue(value);
        alert.setThresholdValue(rule.getThresholdValue());
        alert.setTriggeredAt(LocalDateTime.now());

        Alert savedAlert = alertRepository.save(alert);

        // Update rule's last triggered time
        rule.recordTrigger();
        alertRuleRepository.save(rule);

        log.warn("Alert triggered: {} - {} {} {} (actual: {}, threshold: {})",
                sensor.getName(), metricType, rule.getComparisonOperator(),
                rule.getThresholdValue(), value, rule.getThresholdValue());

        // Broadcast alert via WebSocket
        broadcastAlert(savedAlert);
    }

    private String generateAlertMessage(Sensor sensor, String metricType, BigDecimal value, AlertRule rule) {
        String operatorText = switch (rule.getComparisonOperator()) {
            case GREATER_THAN -> "exceeded";
            case GREATER_THAN_OR_EQUAL -> "reached or exceeded";
            case LESS_THAN -> "dropped below";
            case LESS_THAN_OR_EQUAL -> "at or below";
            case EQUAL -> "equals";
            case NOT_EQUAL -> "changed from";
        };

        return String.format("%s: %s has %s threshold of %s (current value: %s)",
                sensor.getName(), metricType, operatorText, rule.getThresholdValue(), value);
    }

    private void broadcastAlert(Alert alert) {
        try {
            AlertResponse response = new AlertResponse(alert);
            webSocketService.broadcastAlert(response);
        } catch (Exception e) {
            log.error("Failed to broadcast alert via WebSocket", e);
        }
    }

    // ========================================
    // Statistics
    // ========================================

    public AlertStats getAlertStats() {
        AlertStats stats = new AlertStats();
        stats.setTotalActive(alertRepository.countActiveAlerts());
        stats.setTotalAlerts(alertRepository.count());
        stats.setTotalRules(alertRuleRepository.count());
        stats.setEnabledRules(alertRuleRepository.countByEnabled(true));

        // Count by severity
        List<Object[]> severityCounts = alertRepository.countActiveAlertsBySeverity();
        Map<String, Long> bySeverity = severityCounts.stream()
                .collect(Collectors.toMap(
                        arr -> ((AlertSeverity) arr[0]).name(),
                        arr -> (Long) arr[1]
                ));
        stats.setActiveBySeverity(bySeverity);

        return stats;
    }

    // Stats DTO
    public static class AlertStats {
        private long totalActive;
        private long totalAlerts;
        private long totalRules;
        private long enabledRules;
        private Map<String, Long> activeBySeverity;

        public long getTotalActive() {
            return totalActive;
        }

        public void setTotalActive(long totalActive) {
            this.totalActive = totalActive;
        }

        public long getTotalAlerts() {
            return totalAlerts;
        }

        public void setTotalAlerts(long totalAlerts) {
            this.totalAlerts = totalAlerts;
        }

        public long getTotalRules() {
            return totalRules;
        }

        public void setTotalRules(long totalRules) {
            this.totalRules = totalRules;
        }

        public long getEnabledRules() {
            return enabledRules;
        }

        public void setEnabledRules(long enabledRules) {
            this.enabledRules = enabledRules;
        }

        public Map<String, Long> getActiveBySeverity() {
            return activeBySeverity;
        }

        public void setActiveBySeverity(Map<String, Long> activeBySeverity) {
            this.activeBySeverity = activeBySeverity;
        }
    }
}
