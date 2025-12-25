package com.environmental.monitoring.repository;

import com.environmental.monitoring.model.Anomaly;
import com.environmental.monitoring.model.AnomalyType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AnomalyRepository extends JpaRepository<Anomaly, Long> {

    Page<Anomaly> findBySensorIdOrderByDetectedAtDesc(Long sensorId, Pageable pageable);

    List<Anomaly> findBySensorIdAndDetectedAtBetweenOrderByDetectedAtDesc(
            Long sensorId, LocalDateTime start, LocalDateTime end);

    Page<Anomaly> findByAcknowledgedFalseOrderByDetectedAtDesc(Pageable pageable);

    List<Anomaly> findByAnomalyTypeAndDetectedAtAfter(AnomalyType type, LocalDateTime since);

    @Query("SELECT a FROM Anomaly a WHERE a.sensor.id = :sensorId AND a.metric = :metric " +
           "AND a.detectedAt BETWEEN :start AND :end ORDER BY a.detectedAt DESC")
    List<Anomaly> findBySensorAndMetricInRange(@Param("sensorId") Long sensorId,
                                                @Param("metric") String metric,
                                                @Param("start") LocalDateTime start,
                                                @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(a) FROM Anomaly a WHERE a.sensor.id = :sensorId AND a.acknowledged = false")
    long countUnacknowledgedBySensor(@Param("sensorId") Long sensorId);

    @Query("SELECT a.anomalyType, COUNT(a) FROM Anomaly a WHERE a.detectedAt >= :since GROUP BY a.anomalyType")
    List<Object[]> countByTypesSince(@Param("since") LocalDateTime since);

    @Query("SELECT a FROM Anomaly a WHERE a.detectedAt >= :since ORDER BY a.confidenceScore DESC")
    List<Anomaly> findRecentHighConfidence(@Param("since") LocalDateTime since, Pageable pageable);
}
