package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.AggregationResponse;
import com.environmental.monitoring.dto.AggregationSummary;
import com.environmental.monitoring.dto.PageResponse;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.*;
import com.environmental.monitoring.repository.DataAggregationRepository;
import com.environmental.monitoring.repository.SensorDataRepository;
import com.environmental.monitoring.repository.SensorRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class DataAggregationService {

    private static final Logger logger = LoggerFactory.getLogger(DataAggregationService.class);

    private final DataAggregationRepository aggregationRepository;
    private final SensorDataRepository sensorDataRepository;
    private final SensorRepository sensorRepository;

    public DataAggregationService(DataAggregationRepository aggregationRepository,
                                  SensorDataRepository sensorDataRepository,
                                  SensorRepository sensorRepository) {
        this.aggregationRepository = aggregationRepository;
        this.sensorDataRepository = sensorDataRepository;
        this.sensorRepository = sensorRepository;
    }

    // ==========================================
    // Scheduled Aggregation Jobs
    // ==========================================

    /**
     * Run hourly aggregation at the start of each hour
     */
    @Scheduled(cron = "0 0 * * * *")
    public void runHourlyAggregation() {
        logger.info("Starting scheduled hourly aggregation");
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.HOURS);
        LocalDateTime periodStart = now.minusHours(1);
        LocalDateTime periodEnd = now;

        aggregateAllSensors(PeriodType.HOURLY, periodStart, periodEnd);
        logger.info("Completed scheduled hourly aggregation");
    }

    /**
     * Run daily aggregation at midnight
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void runDailyAggregation() {
        logger.info("Starting scheduled daily aggregation");
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.DAYS);
        LocalDateTime periodStart = now.minusDays(1);
        LocalDateTime periodEnd = now;

        aggregateAllSensors(PeriodType.DAILY, periodStart, periodEnd);
        logger.info("Completed scheduled daily aggregation");
    }

    /**
     * Run weekly aggregation on Monday at 00:10
     */
    @Scheduled(cron = "0 10 0 * * MON")
    public void runWeeklyAggregation() {
        logger.info("Starting scheduled weekly aggregation");
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.DAYS);
        LocalDateTime periodStart = now.minusWeeks(1);
        LocalDateTime periodEnd = now;

        aggregateAllSensors(PeriodType.WEEKLY, periodStart, periodEnd);
        logger.info("Completed scheduled weekly aggregation");
    }

    /**
     * Run monthly aggregation on the 1st of each month at 00:15
     */
    @Scheduled(cron = "0 15 0 1 * *")
    public void runMonthlyAggregation() {
        logger.info("Starting scheduled monthly aggregation");
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.DAYS).withDayOfMonth(1);
        LocalDateTime periodStart = now.minusMonths(1);
        LocalDateTime periodEnd = now;

        aggregateAllSensors(PeriodType.MONTHLY, periodStart, periodEnd);
        logger.info("Completed scheduled monthly aggregation");
    }

    // ==========================================
    // Core Aggregation Logic
    // ==========================================

    /**
     * Aggregate data for all active sensors
     */
    public void aggregateAllSensors(PeriodType periodType, LocalDateTime periodStart, LocalDateTime periodEnd) {
        List<Sensor> activeSensors = sensorRepository.findByStatus(SensorStatus.ACTIVE);
        logger.info("Aggregating {} active sensors for period {} [{} to {}]",
                activeSensors.size(), periodType, periodStart, periodEnd);

        int successCount = 0;
        int errorCount = 0;

        for (Sensor sensor : activeSensors) {
            try {
                aggregateSensor(sensor, periodType, periodStart, periodEnd);
                successCount++;
            } catch (Exception e) {
                logger.error("Failed to aggregate sensor {} for period {}: {}",
                        sensor.getId(), periodType, e.getMessage());
                errorCount++;
            }
        }

        logger.info("Aggregation complete: {} success, {} errors", successCount, errorCount);
    }

    /**
     * Aggregate data for a single sensor
     */
    public void aggregateSensor(Sensor sensor, PeriodType periodType,
                               LocalDateTime periodStart, LocalDateTime periodEnd) {
        // Get all distinct metrics for this sensor
        List<String> metrics = sensorDataRepository.findDistinctMetricsBySensorId(sensor.getId());

        for (String metric : metrics) {
            aggregateSensorMetric(sensor, metric, periodType, periodStart, periodEnd);
        }
    }

    /**
     * Aggregate a specific metric for a sensor
     */
    public DataAggregation aggregateSensorMetric(Sensor sensor, String metric, PeriodType periodType,
                                                 LocalDateTime periodStart, LocalDateTime periodEnd) {
        logger.debug("Aggregating sensor={}, metric={}, period={}, range=[{} to {}]",
                sensor.getId(), metric, periodType, periodStart, periodEnd);

        // Get raw data for the period
        List<SensorData> rawData = getRawDataForPeriod(sensor.getId(), metric, periodStart, periodEnd);

        if (rawData.isEmpty()) {
            logger.debug("No data found for sensor={}, metric={}, period={}", sensor.getId(), metric, periodType);
            return null;
        }

        // Calculate statistics
        List<BigDecimal> values = rawData.stream()
                .map(SensorData::getValue)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (values.isEmpty()) {
            return null;
        }

        // Check for existing aggregation (upsert)
        DataAggregation aggregation = aggregationRepository
                .findBySensorIdAndMetricAndPeriodTypeAndPeriodStart(
                        sensor.getId(), metric, periodType, periodStart)
                .orElse(new DataAggregation(sensor, metric, periodType, periodStart, periodEnd));

        // Calculate statistics
        aggregation.setSampleCount(values.size());
        aggregation.setMinValue(calculateMin(values));
        aggregation.setMaxValue(calculateMax(values));
        aggregation.setAvgValue(calculateAverage(values));
        aggregation.setStdDeviation(calculateStdDeviation(values, aggregation.getAvgValue()));
        aggregation.setSumValue(calculateSum(values));
        aggregation.setFirstValue(values.get(0));
        aggregation.setLastValue(values.get(values.size() - 1));
        aggregation.setPeriodEnd(periodEnd);

        // Calculate percentiles
        List<BigDecimal> sortedValues = new ArrayList<>(values);
        Collections.sort(sortedValues);
        aggregation.setPercentile25(calculatePercentile(sortedValues, 25));
        aggregation.setPercentile50(calculatePercentile(sortedValues, 50));
        aggregation.setPercentile75(calculatePercentile(sortedValues, 75));

        // Calculate trend (linear regression slope)
        aggregation.setTrendSlope(calculateTrendSlope(rawData));

        // Set unit from first data point
        aggregation.setUnit(rawData.get(0).getUnit());

        return aggregationRepository.save(aggregation);
    }

    /**
     * Manual aggregation trigger for a specific sensor
     */
    public List<AggregationResponse> triggerAggregation(Long sensorId, String metric,
                                                        PeriodType periodType,
                                                        LocalDateTime startTime,
                                                        LocalDateTime endTime) {
        Sensor sensor = sensorRepository.findById(sensorId)
                .orElseThrow(() -> new ResourceNotFoundException("Sensor", "id", sensorId));

        List<DataAggregation> results = new ArrayList<>();

        if (metric != null) {
            DataAggregation agg = aggregateSensorMetric(sensor, metric, periodType, startTime, endTime);
            if (agg != null) {
                results.add(agg);
            }
        } else {
            aggregateSensor(sensor, periodType, startTime, endTime);
            results = aggregationRepository.findLatestBySensorAndPeriodType(sensorId, periodType);
        }

        return results.stream()
                .map(AggregationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    // ==========================================
    // Query Methods
    // ==========================================

    /**
     * Get aggregations for a sensor
     */
    @Transactional(readOnly = true)
    public PageResponse<AggregationResponse> getAggregations(Long sensorId, String metric,
                                                             PeriodType periodType, Pageable pageable) {
        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        Page<DataAggregation> page;

        if (metric != null && periodType != null) {
            page = aggregationRepository.findBySensorIdAndMetricAndPeriodTypeOrderByPeriodStartDesc(
                    sensorId, metric, periodType, pageable);
        } else if (periodType != null) {
            page = aggregationRepository.findBySensorIdAndPeriodTypeOrderByPeriodStartDesc(
                    sensorId, periodType, pageable);
        } else {
            page = aggregationRepository.findBySensorIdOrderByPeriodStartDesc(sensorId, pageable);
        }

        return PageResponse.of(page.map(AggregationResponse::fromEntity));
    }

    /**
     * Get aggregations within a time range
     */
    @Transactional(readOnly = true)
    public List<AggregationResponse> getAggregationsByTimeRange(Long sensorId, String metric,
                                                                PeriodType periodType,
                                                                LocalDateTime startTime,
                                                                LocalDateTime endTime) {
        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        List<DataAggregation> aggregations = aggregationRepository.findByTimeRange(
                sensorId, metric, periodType, startTime, endTime);

        return aggregations.stream()
                .map(AggregationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get the latest aggregation for each metric
     */
    @Transactional(readOnly = true)
    public List<AggregationResponse> getLatestAggregations(Long sensorId, PeriodType periodType) {
        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        return aggregationRepository.findLatestBySensorAndPeriodType(sensorId, periodType).stream()
                .map(AggregationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get aggregation by ID
     */
    @Transactional(readOnly = true)
    public AggregationResponse getAggregationById(Long id) {
        DataAggregation aggregation = aggregationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("DataAggregation", "id", id));
        return AggregationResponse.fromEntity(aggregation);
    }

    /**
     * Get aggregation summary with trends and moving averages
     */
    @Transactional(readOnly = true)
    public AggregationSummary getAggregationSummary(Long sensorId, String metric) {
        Sensor sensor = sensorRepository.findById(sensorId)
                .orElseThrow(() -> new ResourceNotFoundException("Sensor", "id", sensorId));

        AggregationSummary summary = new AggregationSummary();
        summary.setSensorId(sensorId);
        summary.setSensorName(sensor.getName());
        summary.setMetric(metric);

        // Get latest aggregation by each period type
        Map<PeriodType, AggregationResponse> latestByPeriod = new EnumMap<>(PeriodType.class);
        for (PeriodType periodType : PeriodType.values()) {
            aggregationRepository.findFirstBySensorIdAndMetricAndPeriodTypeOrderByPeriodStartDesc(
                    sensorId, metric, periodType)
                    .ifPresent(agg -> latestByPeriod.put(periodType, AggregationResponse.fromEntity(agg)));
        }
        summary.setLatestByPeriod(latestByPeriod);

        // Get trend data (last 24 hourly aggregations)
        List<DataAggregation> recentHourly = aggregationRepository.findRecentAggregations(
                sensorId, metric, PeriodType.HOURLY, PageRequest.of(0, 24));

        List<AggregationSummary.TrendPoint> trendData = new ArrayList<>();
        for (DataAggregation agg : recentHourly) {
            AggregationSummary.TrendPoint point = new AggregationSummary.TrendPoint();
            point.setTimestamp(agg.getPeriodStart().atZone(java.time.ZoneId.systemDefault()).toEpochSecond() * 1000);
            point.setValue(agg.getAvgValue());
            trendData.add(point);
        }
        Collections.reverse(trendData); // Oldest first
        summary.setTrendData(trendData);

        // Calculate moving averages
        summary.setMovingAverages(calculateMovingAverages(recentHourly));

        // Set unit from latest aggregation
        if (!latestByPeriod.isEmpty()) {
            summary.setUnit(latestByPeriod.values().iterator().next().getUnit());
        }

        return summary;
    }

    /**
     * Compare aggregations across multiple sensors
     */
    @Transactional(readOnly = true)
    public Map<Long, List<AggregationResponse>> compareAggregations(List<Long> sensorIds, String metric,
                                                                    PeriodType periodType,
                                                                    LocalDateTime startTime,
                                                                    LocalDateTime endTime) {
        List<DataAggregation> allAggregations = aggregationRepository.findForMultipleSensors(
                sensorIds, metric, periodType, startTime, endTime);

        return allAggregations.stream()
                .collect(Collectors.groupingBy(
                        agg -> agg.getSensor().getId(),
                        Collectors.mapping(AggregationResponse::fromEntity, Collectors.toList())
                ));
    }

    // ==========================================
    // Statistical Calculation Methods
    // ==========================================

    private List<SensorData> getRawDataForPeriod(Long sensorId, String metric,
                                                 LocalDateTime startTime, LocalDateTime endTime) {
        Page<SensorData> page = sensorDataRepository.findBySensorIdAndMetricAndTimeRange(
                sensorId, metric, startTime, endTime, Pageable.unpaged());
        return page.getContent();
    }

    private BigDecimal calculateMin(List<BigDecimal> values) {
        return values.stream()
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
    }

    private BigDecimal calculateMax(List<BigDecimal> values) {
        return values.stream()
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
    }

    private BigDecimal calculateSum(List<BigDecimal> values) {
        return values.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal calculateAverage(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sum = calculateSum(values);
        return sum.divide(BigDecimal.valueOf(values.size()), 4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateStdDeviation(List<BigDecimal> values, BigDecimal mean) {
        if (values.size() < 2) {
            return BigDecimal.ZERO;
        }

        BigDecimal sumSquaredDiff = values.stream()
                .map(v -> v.subtract(mean).pow(2))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal variance = sumSquaredDiff.divide(
                BigDecimal.valueOf(values.size() - 1), 8, RoundingMode.HALF_UP);

        return BigDecimal.valueOf(Math.sqrt(variance.doubleValue()))
                .setScale(4, RoundingMode.HALF_UP);
    }

    private BigDecimal calculatePercentile(List<BigDecimal> sortedValues, int percentile) {
        if (sortedValues.isEmpty()) {
            return BigDecimal.ZERO;
        }
        int index = (int) Math.ceil(percentile / 100.0 * sortedValues.size()) - 1;
        index = Math.max(0, Math.min(index, sortedValues.size() - 1));
        return sortedValues.get(index);
    }

    private BigDecimal calculateTrendSlope(List<SensorData> data) {
        if (data.size() < 2) {
            return BigDecimal.ZERO;
        }

        // Simple linear regression
        int n = data.size();
        BigDecimal sumX = BigDecimal.ZERO;
        BigDecimal sumY = BigDecimal.ZERO;
        BigDecimal sumXY = BigDecimal.ZERO;
        BigDecimal sumX2 = BigDecimal.ZERO;

        for (int i = 0; i < n; i++) {
            BigDecimal x = BigDecimal.valueOf(i);
            BigDecimal y = data.get(i).getValue();

            sumX = sumX.add(x);
            sumY = sumY.add(y);
            sumXY = sumXY.add(x.multiply(y));
            sumX2 = sumX2.add(x.multiply(x));
        }

        BigDecimal nBD = BigDecimal.valueOf(n);
        BigDecimal numerator = nBD.multiply(sumXY).subtract(sumX.multiply(sumY));
        BigDecimal denominator = nBD.multiply(sumX2).subtract(sumX.multiply(sumX));

        if (denominator.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return numerator.divide(denominator, 8, RoundingMode.HALF_UP);
    }

    private AggregationSummary.MovingAverages calculateMovingAverages(List<DataAggregation> recentData) {
        AggregationSummary.MovingAverages ma = new AggregationSummary.MovingAverages();

        if (recentData.isEmpty()) {
            return ma;
        }

        List<BigDecimal> values = recentData.stream()
                .map(DataAggregation::getAvgValue)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        // Simple Moving Averages
        if (values.size() >= 5) {
            ma.setSma5(calculateSMA(values, 5));
        }
        if (values.size() >= 10) {
            ma.setSma10(calculateSMA(values, 10));
        }
        if (values.size() >= 20) {
            ma.setSma20(calculateSMA(values, 20));
        }

        // Exponential Moving Averages
        if (values.size() >= 5) {
            ma.setEma5(calculateEMA(values, 5));
        }
        if (values.size() >= 10) {
            ma.setEma10(calculateEMA(values, 10));
        }

        return ma;
    }

    private BigDecimal calculateSMA(List<BigDecimal> values, int periods) {
        if (values.size() < periods) {
            return null;
        }
        List<BigDecimal> lastN = values.subList(0, periods);
        return calculateAverage(lastN);
    }

    private BigDecimal calculateEMA(List<BigDecimal> values, int periods) {
        if (values.size() < periods) {
            return null;
        }

        BigDecimal multiplier = BigDecimal.valueOf(2.0 / (periods + 1));
        BigDecimal ema = calculateSMA(values.subList(values.size() - periods, values.size()), periods);

        // Calculate EMA from oldest to newest
        for (int i = values.size() - periods; i < values.size(); i++) {
            BigDecimal value = values.get(i);
            ema = value.subtract(ema).multiply(multiplier).add(ema);
        }

        return ema.setScale(4, RoundingMode.HALF_UP);
    }

    // ==========================================
    // Maintenance Methods
    // ==========================================

    /**
     * Clean up old aggregations based on retention policy
     */
    @Scheduled(cron = "0 0 2 * * *") // Run at 2 AM daily
    public void cleanupOldAggregations() {
        logger.info("Starting aggregation cleanup");

        // Keep hourly for 30 days
        int hourlyDeleted = aggregationRepository.deleteOldAggregations(
                PeriodType.HOURLY, LocalDateTime.now().minusDays(30));

        // Keep daily for 1 year
        int dailyDeleted = aggregationRepository.deleteOldAggregations(
                PeriodType.DAILY, LocalDateTime.now().minusYears(1));

        // Keep weekly for 2 years
        int weeklyDeleted = aggregationRepository.deleteOldAggregations(
                PeriodType.WEEKLY, LocalDateTime.now().minusYears(2));

        // Keep monthly indefinitely (no cleanup)

        logger.info("Aggregation cleanup complete - deleted: hourly={}, daily={}, weekly={}",
                hourlyDeleted, dailyDeleted, weeklyDeleted);
    }

    /**
     * Backfill missing aggregations for a sensor
     */
    public void backfillAggregations(Long sensorId, PeriodType periodType,
                                     LocalDateTime startTime, LocalDateTime endTime) {
        Sensor sensor = sensorRepository.findById(sensorId)
                .orElseThrow(() -> new ResourceNotFoundException("Sensor", "id", sensorId));

        logger.info("Backfilling aggregations for sensor={}, period={}, range=[{} to {}]",
                sensorId, periodType, startTime, endTime);

        LocalDateTime current = startTime;
        while (current.isBefore(endTime)) {
            LocalDateTime periodEnd = calculatePeriodEnd(current, periodType);
            if (periodEnd.isAfter(endTime)) {
                periodEnd = endTime;
            }

            aggregateSensor(sensor, periodType, current, periodEnd);
            current = periodEnd;
        }

        logger.info("Backfill complete for sensor={}", sensorId);
    }

    private LocalDateTime calculatePeriodEnd(LocalDateTime start, PeriodType periodType) {
        return switch (periodType) {
            case HOURLY -> start.plusHours(1);
            case DAILY -> start.plusDays(1);
            case WEEKLY -> start.plusWeeks(1);
            case MONTHLY -> start.plusMonths(1);
        };
    }

    /**
     * Get aggregation statistics
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getAggregationStats() {
        Map<String, Object> stats = new HashMap<>();

        List<Object[]> countsByPeriod = aggregationRepository.getAggregationCountsByPeriodType();
        Map<String, Long> periodCounts = new HashMap<>();
        for (Object[] row : countsByPeriod) {
            periodCounts.put(((PeriodType) row[1]).name(), (Long) row[0]);
        }
        stats.put("countsByPeriodType", periodCounts);

        stats.put("totalAggregations", aggregationRepository.count());

        return stats;
    }
}
