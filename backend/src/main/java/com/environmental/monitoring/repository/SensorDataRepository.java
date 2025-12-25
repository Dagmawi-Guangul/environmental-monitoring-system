package com.environmental.monitoring.repository;

import com.environmental.monitoring.model.SensorData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SensorDataRepository extends JpaRepository<SensorData, Long> {

    // Find by sensor ID with pagination
    Page<SensorData> findBySensorIdOrderByTimestampDesc(Long sensorId, Pageable pageable);

    // Find by sensor ID and metric
    Page<SensorData> findBySensorIdAndMetricOrderByTimestampDesc(Long sensorId, String metric, Pageable pageable);

    // Find by sensor ID within time range
    @Query("SELECT sd FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.timestamp BETWEEN :startTime AND :endTime ORDER BY sd.timestamp DESC")
    Page<SensorData> findBySensorIdAndTimeRange(
            @Param("sensorId") Long sensorId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable);

    // Find by sensor ID, metric, and time range
    @Query("SELECT sd FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.metric = :metric " +
           "AND sd.timestamp BETWEEN :startTime AND :endTime ORDER BY sd.timestamp DESC")
    Page<SensorData> findBySensorIdAndMetricAndTimeRange(
            @Param("sensorId") Long sensorId,
            @Param("metric") String metric,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable);

    // Get latest reading for a sensor
    Optional<SensorData> findFirstBySensorIdOrderByTimestampDesc(Long sensorId);

    // Get latest reading for a sensor and metric
    Optional<SensorData> findFirstBySensorIdAndMetricOrderByTimestampDesc(Long sensorId, String metric);

    // Get all latest readings for a sensor (one per metric)
    @Query("SELECT sd FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.timestamp = (SELECT MAX(sd2.timestamp) FROM SensorData sd2 " +
           "WHERE sd2.sensor.id = sd.sensor.id AND sd2.metric = sd.metric)")
    List<SensorData> findLatestReadingsBySensorId(@Param("sensorId") Long sensorId);

    // Get distinct metrics for a sensor
    @Query("SELECT DISTINCT sd.metric FROM SensorData sd WHERE sd.sensor.id = :sensorId")
    List<String> findDistinctMetricsBySensorId(@Param("sensorId") Long sensorId);

    // Count readings by sensor ID
    long countBySensorId(Long sensorId);

    // Count readings by sensor ID and time range
    @Query("SELECT COUNT(sd) FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.timestamp BETWEEN :startTime AND :endTime")
    long countBySensorIdAndTimeRange(
            @Param("sensorId") Long sensorId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Aggregation queries for statistics
    @Query("SELECT AVG(sd.value) FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.metric = :metric AND sd.timestamp BETWEEN :startTime AND :endTime")
    BigDecimal calculateAverage(
            @Param("sensorId") Long sensorId,
            @Param("metric") String metric,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("SELECT MIN(sd.value) FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.metric = :metric AND sd.timestamp BETWEEN :startTime AND :endTime")
    BigDecimal calculateMin(
            @Param("sensorId") Long sensorId,
            @Param("metric") String metric,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("SELECT MAX(sd.value) FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.metric = :metric AND sd.timestamp BETWEEN :startTime AND :endTime")
    BigDecimal calculateMax(
            @Param("sensorId") Long sensorId,
            @Param("metric") String metric,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Delete old data (for data retention)
    @Query("DELETE FROM SensorData sd WHERE sd.timestamp < :cutoffTime")
    void deleteOlderThan(@Param("cutoffTime") LocalDateTime cutoffTime);

    // Find readings with low quality score
    @Query("SELECT sd FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.dataQualityScore < :threshold ORDER BY sd.timestamp DESC")
    Page<SensorData> findLowQualityReadings(
            @Param("sensorId") Long sensorId,
            @Param("threshold") BigDecimal threshold,
            Pageable pageable);

    // Bulk operations - find by multiple sensor IDs
    @Query("SELECT sd FROM SensorData sd WHERE sd.sensor.id IN :sensorIds " +
           "AND sd.timestamp BETWEEN :startTime AND :endTime ORDER BY sd.timestamp DESC")
    Page<SensorData> findBySensorIdsAndTimeRange(
            @Param("sensorIds") List<Long> sensorIds,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable);

    // For correlation analysis - all data in time range
    @Query("SELECT sd FROM SensorData sd WHERE sd.timestamp BETWEEN :start AND :end ORDER BY sd.timestamp ASC")
    List<SensorData> findByRecordedAtBetweenOrderByRecordedAtAsc(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // For correlation - sensor specific
    @Query("SELECT sd FROM SensorData sd WHERE sd.sensor.id = :sensorId " +
           "AND sd.timestamp BETWEEN :start AND :end ORDER BY sd.timestamp ASC")
    List<SensorData> findBySensorIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            @Param("sensorId") Long sensorId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    // For anomaly detection - recent data
    List<SensorData> findBySensorIdAndTimestampAfterOrderByTimestampDesc(Long sensorId, LocalDateTime since);

    // Delete all by sensor ID (for cleanup)
    void deleteAllBySensorId(Long sensorId);

    // Alias methods for backward compatibility with different naming conventions
    default Page<SensorData> findBySensorIdOrderByRecordedAtDesc(Long sensorId, Pageable pageable) {
        return findBySensorIdOrderByTimestampDesc(sensorId, pageable);
    }
}
