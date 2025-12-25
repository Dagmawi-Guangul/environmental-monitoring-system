package com.environmental.monitoring.service;

import com.environmental.monitoring.model.*;
import com.environmental.monitoring.repository.AnomalyRepository;
import com.environmental.monitoring.repository.SensorDataRepository;
import com.environmental.monitoring.repository.SensorRepository;
import com.environmental.monitoring.dto.AnomalyResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnomalyDetectionService {

    private static final double Z_SCORE_THRESHOLD = 3.0;
    private static final double IQR_MULTIPLIER = 1.5;
    private static final int MIN_DATA_POINTS = 10;

    @Autowired
    private AnomalyRepository anomalyRepository;

    @Autowired
    private SensorDataRepository sensorDataRepository;

    @Autowired
    private SensorRepository sensorRepository;

    @Autowired
    private WebSocketService webSocketService;

    /**
     * Analyze a single sensor reading for anomalies
     */
    @Transactional
    public List<Anomaly> analyzeReading(SensorData reading) {
        List<Anomaly> detected = new ArrayList<>();
        Sensor sensor = reading.getSensor();

        // Get historical data for comparison (last 24 hours)
        LocalDateTime since = reading.getTimestamp().minusHours(24);
        List<SensorData> historicalData = sensorDataRepository
                .findBySensorIdAndTimestampAfterOrderByTimestampDesc(sensor.getId(), since);

        if (historicalData.size() < MIN_DATA_POINTS) {
            return detected; // Not enough data for analysis
        }

        // Group by metric and analyze each
        Map<String, List<Double>> metricValues = new HashMap<>();
        for (SensorData data : historicalData) {
            metricValues.computeIfAbsent(data.getMetric(), k -> new ArrayList<>())
                    .add(data.getValue().doubleValue());
        }

        // Check the current reading's metric
        String metric = reading.getMetric();
        Double value = reading.getValue().doubleValue();
        List<Double> values = metricValues.get(metric);

        if (values != null && values.size() >= MIN_DATA_POINTS) {
            // Z-Score analysis
            Anomaly zScoreAnomaly = detectByZScore(sensor, metric, value, values, reading.getTimestamp());
            if (zScoreAnomaly != null) {
                detected.add(anomalyRepository.save(zScoreAnomaly));
            }

            // IQR analysis
            Anomaly iqrAnomaly = detectByIQR(sensor, metric, value, values, reading.getTimestamp());
            if (iqrAnomaly != null && zScoreAnomaly == null) {
                detected.add(anomalyRepository.save(iqrAnomaly));
            }

            // Spike/Drop detection
            Anomaly spikeAnomaly = detectSpikeOrDrop(sensor, metric, value, values, reading.getTimestamp());
            if (spikeAnomaly != null) {
                detected.add(anomalyRepository.save(spikeAnomaly));
            }
        }

        // Broadcast anomalies via WebSocket
        for (Anomaly anomaly : detected) {
            webSocketService.broadcastAlert(createAlertFromAnomaly(anomaly));
        }

        return detected;
    }

    /**
     * Detect anomaly using Z-Score method
     */
    private Anomaly detectByZScore(Sensor sensor, String metric, Double value,
                                    List<Double> historicalValues, LocalDateTime timestamp) {
        double mean = calculateMean(historicalValues);
        double stdDev = calculateStdDev(historicalValues, mean);

        if (stdDev == 0) return null;

        double zScore = (value - mean) / stdDev;

        if (Math.abs(zScore) > Z_SCORE_THRESHOLD) {
            Anomaly anomaly = new Anomaly();
            anomaly.setSensor(sensor);
            anomaly.setMetric(metric);
            anomaly.setAnomalyType(zScore > 0 ? AnomalyType.OUTLIER_HIGH : AnomalyType.OUTLIER_LOW);
            anomaly.setActualValue(value);
            anomaly.setExpectedValue(mean);
            anomaly.setZScore(zScore);
            anomaly.setLowerBound(mean - (Z_SCORE_THRESHOLD * stdDev));
            anomaly.setUpperBound(mean + (Z_SCORE_THRESHOLD * stdDev));
            anomaly.setDeviationPercent(Math.abs((value - mean) / mean) * 100);
            anomaly.setConfidenceScore(Math.min(Math.abs(zScore) / 5.0, 1.0));
            anomaly.setDetectedAt(LocalDateTime.now());
            anomaly.setDataTimestamp(timestamp);
            anomaly.setDescription(String.format("Z-Score anomaly: value %.2f is %.2f standard deviations from mean %.2f",
                    value, zScore, mean));
            return anomaly;
        }
        return null;
    }

    /**
     * Detect anomaly using IQR method
     */
    private Anomaly detectByIQR(Sensor sensor, String metric, Double value,
                                 List<Double> historicalValues, LocalDateTime timestamp) {
        List<Double> sorted = historicalValues.stream().sorted().collect(Collectors.toList());
        int n = sorted.size();

        double q1 = sorted.get(n / 4);
        double q3 = sorted.get(3 * n / 4);
        double iqr = q3 - q1;

        double lowerBound = q1 - (IQR_MULTIPLIER * iqr);
        double upperBound = q3 + (IQR_MULTIPLIER * iqr);

        if (value < lowerBound || value > upperBound) {
            Anomaly anomaly = new Anomaly();
            anomaly.setSensor(sensor);
            anomaly.setMetric(metric);
            anomaly.setAnomalyType(value > upperBound ? AnomalyType.OUTLIER_HIGH : AnomalyType.OUTLIER_LOW);
            anomaly.setActualValue(value);
            anomaly.setExpectedValue((q1 + q3) / 2); // Median approximation
            anomaly.setLowerBound(lowerBound);
            anomaly.setUpperBound(upperBound);
            anomaly.setDeviationPercent(value > upperBound ?
                    ((value - upperBound) / upperBound) * 100 :
                    ((lowerBound - value) / lowerBound) * 100);
            anomaly.setConfidenceScore(0.8);
            anomaly.setDetectedAt(LocalDateTime.now());
            anomaly.setDataTimestamp(timestamp);
            anomaly.setDescription(String.format("IQR anomaly: value %.2f outside bounds [%.2f, %.2f]",
                    value, lowerBound, upperBound));
            return anomaly;
        }
        return null;
    }

    /**
     * Detect sudden spikes or drops
     */
    private Anomaly detectSpikeOrDrop(Sensor sensor, String metric, Double value,
                                       List<Double> historicalValues, LocalDateTime timestamp) {
        if (historicalValues.isEmpty()) return null;

        Double previousValue = historicalValues.get(0);
        double changePercent = Math.abs((value - previousValue) / previousValue) * 100;

        // Spike/drop if change > 50%
        if (changePercent > 50) {
            Anomaly anomaly = new Anomaly();
            anomaly.setSensor(sensor);
            anomaly.setMetric(metric);
            anomaly.setAnomalyType(value > previousValue ? AnomalyType.SPIKE : AnomalyType.DROP);
            anomaly.setActualValue(value);
            anomaly.setExpectedValue(previousValue);
            anomaly.setDeviationPercent(changePercent);
            anomaly.setConfidenceScore(Math.min(changePercent / 100, 1.0));
            anomaly.setDetectedAt(LocalDateTime.now());
            anomaly.setDataTimestamp(timestamp);
            anomaly.setDescription(String.format("Sudden %s: %.2f%% change from %.2f to %.2f",
                    value > previousValue ? "spike" : "drop", changePercent, previousValue, value));
            return anomaly;
        }
        return null;
    }

    /**
     * Scheduled job to detect flatline anomalies
     */
    @Scheduled(fixedRate = 300000) // Every 5 minutes
    @Transactional
    public void detectFlatlines() {
        LocalDateTime since = LocalDateTime.now().minusHours(1);
        List<Sensor> activeSensors = sensorRepository.findByStatus(SensorStatus.ACTIVE);

        for (Sensor sensor : activeSensors) {
            List<SensorData> recentData = sensorDataRepository
                    .findBySensorIdAndTimestampAfterOrderByTimestampDesc(sensor.getId(), since);

            if (recentData.size() < 5) continue;

            // Group by metric
            Map<String, List<Double>> metricValues = new HashMap<>();
            for (SensorData data : recentData) {
                metricValues.computeIfAbsent(data.getMetric(), k -> new ArrayList<>())
                        .add(data.getValue().doubleValue());
            }

            for (Map.Entry<String, List<Double>> entry : metricValues.entrySet()) {
                List<Double> values = entry.getValue();
                if (values.size() >= 5 && calculateStdDev(values, calculateMean(values)) < 0.001) {
                    Anomaly anomaly = new Anomaly();
                    anomaly.setSensor(sensor);
                    anomaly.setMetric(entry.getKey());
                    anomaly.setAnomalyType(AnomalyType.FLATLINE);
                    anomaly.setActualValue(values.get(0));
                    anomaly.setConfidenceScore(0.9);
                    anomaly.setDetectedAt(LocalDateTime.now());
                    anomaly.setDataTimestamp(recentData.get(0).getTimestamp());
                    anomaly.setDescription("Flatline detected: sensor may be stuck or malfunctioning");
                    anomalyRepository.save(anomaly);
                }
            }
        }
    }

    private Alert createAlertFromAnomaly(Anomaly anomaly) {
        Alert alert = new Alert();
        alert.setSensor(anomaly.getSensor());
        alert.setMessage("Anomaly detected: " + anomaly.getDescription());
        alert.setSeverity(anomaly.getConfidenceScore() > 0.8 ? AlertSeverity.HIGH : AlertSeverity.MEDIUM);
        alert.setStatus(AlertStatus.ACTIVE);
        alert.setTriggeredAt(anomaly.getDetectedAt());
        alert.setActualValue(anomaly.getActualValue() != null ? BigDecimal.valueOf(anomaly.getActualValue()) : null);
        alert.setThresholdValue(anomaly.getExpectedValue() != null ? BigDecimal.valueOf(anomaly.getExpectedValue()) : null);
        return alert;
    }

    private double calculateMean(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    private double calculateStdDev(List<Double> values, double mean) {
        double variance = values.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average().orElse(0.0);
        return Math.sqrt(variance);
    }

    // Public API methods
    public Page<AnomalyResponse> getAnomalies(Pageable pageable) {
        return anomalyRepository.findByAcknowledgedFalseOrderByDetectedAtDesc(pageable)
                .map(AnomalyResponse::fromEntity);
    }

    public Page<AnomalyResponse> getAnomaliesBySensor(Long sensorId, Pageable pageable) {
        return anomalyRepository.findBySensorIdOrderByDetectedAtDesc(sensorId, pageable)
                .map(AnomalyResponse::fromEntity);
    }

    @Transactional
    public AnomalyResponse acknowledgeAnomaly(Long id, String username) {
        Anomaly anomaly = anomalyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Anomaly not found"));
        anomaly.setAcknowledged(true);
        anomaly.setAcknowledgedBy(username);
        anomaly.setAcknowledgedAt(LocalDateTime.now());
        return AnomalyResponse.fromEntity(anomalyRepository.save(anomaly));
    }

    public Map<String, Object> getAnomalyStats() {
        LocalDateTime last24h = LocalDateTime.now().minusHours(24);
        List<Object[]> typeCounts = anomalyRepository.countByTypesSince(last24h);

        Map<String, Object> stats = new HashMap<>();
        Map<String, Long> byType = new HashMap<>();
        long total = 0;

        for (Object[] row : typeCounts) {
            String type = ((AnomalyType) row[0]).name();
            Long count = (Long) row[1];
            byType.put(type, count);
            total += count;
        }

        stats.put("total24h", total);
        stats.put("byType", byType);
        return stats;
    }
}
