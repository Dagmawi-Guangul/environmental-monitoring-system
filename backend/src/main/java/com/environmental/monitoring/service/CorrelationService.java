package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.CorrelationResult;
import com.environmental.monitoring.model.SensorData;
import com.environmental.monitoring.repository.SensorDataRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class CorrelationService {

    @Autowired
    private SensorDataRepository sensorDataRepository;

    /**
     * Calculate Pearson correlation matrix for metrics across all sensors
     */
    public CorrelationResult calculateCorrelationMatrix(LocalDateTime start, LocalDateTime end) {
        // Get all sensor data in the time range
        List<SensorData> allData = sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(start, end);

        if (allData.isEmpty()) {
            return createEmptyResult(start, end);
        }

        // Group data by metric type
        Map<String, List<Double>> metricValues = new LinkedHashMap<>();
        Map<String, List<LocalDateTime>> metricTimestamps = new HashMap<>();

        for (SensorData data : allData) {
            String metric = data.getMetric();
            metricValues.computeIfAbsent(metric, k -> new ArrayList<>()).add(data.getValue().doubleValue());
            metricTimestamps.computeIfAbsent(metric, k -> new ArrayList<>()).add(data.getTimestamp());
        }

        List<String> metrics = new ArrayList<>(metricValues.keySet());
        int n = metrics.size();

        // Calculate correlation matrix
        double[][] matrix = new double[n][n];
        Map<String, Map<String, Double>> correlations = new LinkedHashMap<>();

        for (int i = 0; i < n; i++) {
            correlations.put(metrics.get(i), new LinkedHashMap<>());
            for (int j = 0; j < n; j++) {
                double corr;
                if (i == j) {
                    corr = 1.0;
                } else {
                    corr = calculatePearsonCorrelation(
                            metricValues.get(metrics.get(i)),
                            metricValues.get(metrics.get(j))
                    );
                }
                matrix[i][j] = corr;
                correlations.get(metrics.get(i)).put(metrics.get(j), Math.round(corr * 1000.0) / 1000.0);
            }
        }

        CorrelationResult result = new CorrelationResult();
        result.setMetrics(metrics);
        result.setMatrix(matrix);
        result.setCorrelations(correlations);
        result.setSampleSize(allData.size());
        result.setPeriodStart(start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        result.setPeriodEnd(end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        return result;
    }

    /**
     * Calculate correlation for a specific sensor's metrics
     */
    public CorrelationResult calculateSensorCorrelation(Long sensorId, LocalDateTime start, LocalDateTime end) {
        List<SensorData> sensorData = sensorDataRepository
                .findBySensorIdAndRecordedAtBetweenOrderByRecordedAtAsc(sensorId, start, end);

        if (sensorData.isEmpty()) {
            return createEmptyResult(start, end);
        }

        // Group by metric
        Map<String, List<Double>> metricValues = new LinkedHashMap<>();
        for (SensorData data : sensorData) {
            metricValues.computeIfAbsent(data.getMetric(), k -> new ArrayList<>())
                    .add(data.getValue().doubleValue());
        }

        List<String> metrics = new ArrayList<>(metricValues.keySet());
        int n = metrics.size();

        double[][] matrix = new double[n][n];
        Map<String, Map<String, Double>> correlations = new LinkedHashMap<>();

        for (int i = 0; i < n; i++) {
            correlations.put(metrics.get(i), new LinkedHashMap<>());
            for (int j = 0; j < n; j++) {
                double corr = (i == j) ? 1.0 : calculatePearsonCorrelation(
                        metricValues.get(metrics.get(i)),
                        metricValues.get(metrics.get(j))
                );
                matrix[i][j] = corr;
                correlations.get(metrics.get(i)).put(metrics.get(j), Math.round(corr * 1000.0) / 1000.0);
            }
        }

        CorrelationResult result = new CorrelationResult();
        result.setMetrics(metrics);
        result.setMatrix(matrix);
        result.setCorrelations(correlations);
        result.setSampleSize(sensorData.size());
        result.setPeriodStart(start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        result.setPeriodEnd(end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        return result;
    }

    /**
     * Calculate Pearson correlation coefficient between two lists
     */
    private double calculatePearsonCorrelation(List<Double> x, List<Double> y) {
        int n = Math.min(x.size(), y.size());
        if (n < 2) return 0.0;

        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0, sumY2 = 0;

        for (int i = 0; i < n; i++) {
            double xi = x.get(i);
            double yi = y.get(i);
            sumX += xi;
            sumY += yi;
            sumXY += xi * yi;
            sumX2 += xi * xi;
            sumY2 += yi * yi;
        }

        double numerator = n * sumXY - sumX * sumY;
        double denominator = Math.sqrt((n * sumX2 - sumX * sumX) * (n * sumY2 - sumY * sumY));

        if (denominator == 0) return 0.0;
        return numerator / denominator;
    }

    private CorrelationResult createEmptyResult(LocalDateTime start, LocalDateTime end) {
        CorrelationResult result = new CorrelationResult();
        result.setMetrics(new ArrayList<>());
        result.setMatrix(new double[0][0]);
        result.setCorrelations(new HashMap<>());
        result.setSampleSize(0);
        result.setPeriodStart(start.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        result.setPeriodEnd(end.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        return result;
    }
}
