package com.environmental.monitoring.repository;

import com.environmental.monitoring.model.AlertRule;
import com.environmental.monitoring.model.AlertSeverity;
import com.environmental.monitoring.model.SensorType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlertRuleRepository extends JpaRepository<AlertRule, Long> {

    // Find rules by sensor
    List<AlertRule> findBySensorId(Long sensorId);

    List<AlertRule> findBySensorIdAndEnabled(Long sensorId, Boolean enabled);

    // Find rules by sensor type
    List<AlertRule> findBySensorType(SensorType sensorType);

    List<AlertRule> findBySensorTypeAndEnabled(SensorType sensorType, Boolean enabled);

    // Find enabled rules
    List<AlertRule> findByEnabled(Boolean enabled);

    Page<AlertRule> findByEnabled(Boolean enabled, Pageable pageable);

    // Find rules by metric type
    List<AlertRule> findByMetricType(String metricType);

    List<AlertRule> findByMetricTypeAndEnabled(String metricType, Boolean enabled);

    // Find rules by severity
    List<AlertRule> findBySeverity(AlertSeverity severity);

    Page<AlertRule> findBySeverity(AlertSeverity severity, Pageable pageable);

    // Find rules applicable to a specific sensor and metric
    @Query("SELECT r FROM AlertRule r WHERE r.enabled = true AND " +
            "(r.sensor.id = :sensorId OR (r.sensor IS NULL AND r.sensorType = :sensorType)) AND " +
            "r.metricType = :metricType")
    List<AlertRule> findApplicableRules(
            @Param("sensorId") Long sensorId,
            @Param("sensorType") SensorType sensorType,
            @Param("metricType") String metricType);

    // Find global rules (not sensor-specific)
    @Query("SELECT r FROM AlertRule r WHERE r.sensor IS NULL AND r.enabled = true")
    List<AlertRule> findGlobalEnabledRules();

    // Find global rules by sensor type
    @Query("SELECT r FROM AlertRule r WHERE r.sensor IS NULL AND r.sensorType = :sensorType AND r.enabled = true")
    List<AlertRule> findGlobalRulesBySensorType(@Param("sensorType") SensorType sensorType);

    // Count rules
    long countByEnabled(Boolean enabled);

    long countBySensorId(Long sensorId);

    // Find by name
    boolean existsByName(String name);

    AlertRule findByName(String name);

    // Complex search
    @Query("SELECT r FROM AlertRule r WHERE " +
            "(:sensorId IS NULL OR r.sensor.id = :sensorId) AND " +
            "(:sensorType IS NULL OR r.sensorType = :sensorType) AND " +
            "(:metricType IS NULL OR r.metricType = :metricType) AND " +
            "(:severity IS NULL OR r.severity = :severity) AND " +
            "(:enabled IS NULL OR r.enabled = :enabled) " +
            "ORDER BY r.createdAt DESC")
    Page<AlertRule> findRules(
            @Param("sensorId") Long sensorId,
            @Param("sensorType") SensorType sensorType,
            @Param("metricType") String metricType,
            @Param("severity") AlertSeverity severity,
            @Param("enabled") Boolean enabled,
            Pageable pageable);

    // Statistics
    @Query("SELECT r.severity, COUNT(r) FROM AlertRule r WHERE r.enabled = true GROUP BY r.severity")
    List<Object[]> countEnabledRulesBySeverity();

    @Query("SELECT r.metricType, COUNT(r) FROM AlertRule r WHERE r.enabled = true GROUP BY r.metricType")
    List<Object[]> countEnabledRulesByMetricType();
}
