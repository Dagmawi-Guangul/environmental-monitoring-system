package com.environmental.monitoring.repository;

import com.environmental.monitoring.model.DataAggregation;
import com.environmental.monitoring.model.PeriodType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface DataAggregationRepository extends JpaRepository<DataAggregation, Long> {

    // Find by sensor, metric, and period type with pagination
    Page<DataAggregation> findBySensorIdAndMetricAndPeriodTypeOrderByPeriodStartDesc(
            Long sensorId, String metric, PeriodType periodType, Pageable pageable);

    // Find by sensor and period type
    Page<DataAggregation> findBySensorIdAndPeriodTypeOrderByPeriodStartDesc(
            Long sensorId, PeriodType periodType, Pageable pageable);

    // Find by sensor only
    Page<DataAggregation> findBySensorIdOrderByPeriodStartDesc(Long sensorId, Pageable pageable);

    // Find latest aggregation for a sensor, metric, and period type
    Optional<DataAggregation> findFirstBySensorIdAndMetricAndPeriodTypeOrderByPeriodStartDesc(
            Long sensorId, String metric, PeriodType periodType);

    // Find aggregations within a time range
    @Query("SELECT da FROM DataAggregation da WHERE da.sensor.id = :sensorId " +
           "AND da.metric = :metric AND da.periodType = :periodType " +
           "AND da.periodStart >= :startTime AND da.periodEnd <= :endTime " +
           "ORDER BY da.periodStart DESC")
    List<DataAggregation> findByTimeRange(
            @Param("sensorId") Long sensorId,
            @Param("metric") String metric,
            @Param("periodType") PeriodType periodType,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Find aggregations by time range with pagination
    @Query("SELECT da FROM DataAggregation da WHERE da.sensor.id = :sensorId " +
           "AND da.periodType = :periodType " +
           "AND da.periodStart >= :startTime AND da.periodEnd <= :endTime " +
           "ORDER BY da.periodStart DESC")
    Page<DataAggregation> findByTimeRangePaginated(
            @Param("sensorId") Long sensorId,
            @Param("periodType") PeriodType periodType,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable);

    // Find all aggregations for a specific period
    @Query("SELECT da FROM DataAggregation da WHERE da.periodType = :periodType " +
           "AND da.periodStart = :periodStart ORDER BY da.sensor.id, da.metric")
    List<DataAggregation> findByPeriodTypeAndPeriodStart(
            @Param("periodType") PeriodType periodType,
            @Param("periodStart") LocalDateTime periodStart);

    // Check if aggregation exists for a specific period
    boolean existsBySensorIdAndMetricAndPeriodTypeAndPeriodStart(
            Long sensorId, String metric, PeriodType periodType, LocalDateTime periodStart);

    // Find existing aggregation for upsert
    Optional<DataAggregation> findBySensorIdAndMetricAndPeriodTypeAndPeriodStart(
            Long sensorId, String metric, PeriodType periodType, LocalDateTime periodStart);

    // Get distinct metrics for a sensor
    @Query("SELECT DISTINCT da.metric FROM DataAggregation da WHERE da.sensor.id = :sensorId")
    List<String> findDistinctMetricsBySensorId(@Param("sensorId") Long sensorId);

    // Get latest aggregations for all metrics of a sensor (one per metric)
    @Query("SELECT da FROM DataAggregation da WHERE da.sensor.id = :sensorId " +
           "AND da.periodType = :periodType " +
           "AND da.periodStart = (SELECT MAX(da2.periodStart) FROM DataAggregation da2 " +
           "WHERE da2.sensor.id = da.sensor.id AND da2.metric = da.metric AND da2.periodType = da.periodType)")
    List<DataAggregation> findLatestBySensorAndPeriodType(
            @Param("sensorId") Long sensorId,
            @Param("periodType") PeriodType periodType);

    // Count aggregations by sensor
    long countBySensorId(Long sensorId);

    // Count aggregations by period type
    long countByPeriodType(PeriodType periodType);

    // Delete old aggregations (for data retention)
    @Modifying
    @Query("DELETE FROM DataAggregation da WHERE da.periodType = :periodType AND da.periodEnd < :cutoffTime")
    int deleteOldAggregations(
            @Param("periodType") PeriodType periodType,
            @Param("cutoffTime") LocalDateTime cutoffTime);

    // Find aggregations for multiple sensors (for comparison)
    @Query("SELECT da FROM DataAggregation da WHERE da.sensor.id IN :sensorIds " +
           "AND da.metric = :metric AND da.periodType = :periodType " +
           "AND da.periodStart >= :startTime AND da.periodEnd <= :endTime " +
           "ORDER BY da.periodStart DESC")
    List<DataAggregation> findForMultipleSensors(
            @Param("sensorIds") List<Long> sensorIds,
            @Param("metric") String metric,
            @Param("periodType") PeriodType periodType,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Get aggregation statistics
    @Query("SELECT COUNT(da), da.periodType FROM DataAggregation da GROUP BY da.periodType")
    List<Object[]> getAggregationCountsByPeriodType();

    // Find N most recent aggregations for trend calculation
    @Query("SELECT da FROM DataAggregation da WHERE da.sensor.id = :sensorId " +
           "AND da.metric = :metric AND da.periodType = :periodType " +
           "ORDER BY da.periodStart DESC")
    List<DataAggregation> findRecentAggregations(
            @Param("sensorId") Long sensorId,
            @Param("metric") String metric,
            @Param("periodType") PeriodType periodType,
            Pageable pageable);
}
