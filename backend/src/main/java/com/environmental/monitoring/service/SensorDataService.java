package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.*;
import com.environmental.monitoring.exception.BadRequestException;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.Sensor;
import com.environmental.monitoring.model.SensorData;
import com.environmental.monitoring.model.SensorStatus;
import com.environmental.monitoring.repository.SensorDataRepository;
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
import java.util.UUID;

@Service
@Transactional
public class SensorDataService {

    private static final Logger logger = LoggerFactory.getLogger(SensorDataService.class);

    private final SensorDataRepository sensorDataRepository;
    private final SensorRepository sensorRepository;
    private final WebSocketService webSocketService;
    private AlertService alertService;

    public SensorDataService(SensorDataRepository sensorDataRepository,
                            SensorRepository sensorRepository,
                            WebSocketService webSocketService) {
        this.sensorDataRepository = sensorDataRepository;
        this.sensorRepository = sensorRepository;
        this.webSocketService = webSocketService;
    }

    // Setter injection to avoid circular dependency
    @org.springframework.beans.factory.annotation.Autowired
    public void setAlertService(AlertService alertService) {
        this.alertService = alertService;
    }

    /**
     * Submit a single sensor reading
     */
    public SensorDataResponse submitReading(SensorDataRequest request) {
        logger.debug("Submitting sensor reading: metric={}, value={}", request.getMetric(), request.getValue());

        Sensor sensor = resolveSensor(request.getSensorId(), request.getSensorUuid(), request.getApiKey());

        // Validate sensor is active
        if (sensor.getStatus() == SensorStatus.FAILED) {
            throw new BadRequestException("Cannot submit readings for a failed sensor");
        }

        SensorData sensorData = new SensorData();
        mapRequestToEntity(request, sensorData, sensor);

        SensorData savedData = sensorDataRepository.save(sensorData);

        // Update sensor's last reading timestamp
        sensor.setLastReadingAt(savedData.getTimestamp());
        sensorRepository.save(sensor);

        logger.info("Sensor reading saved - sensorId={}, metric={}, id={}",
                sensor.getId(), request.getMetric(), savedData.getId());

        // Broadcast to WebSocket subscribers
        try {
            webSocketService.broadcastAll(savedData);
        } catch (Exception e) {
            logger.warn("Failed to broadcast sensor data via WebSocket: {}", e.getMessage());
        }

        // Evaluate alert rules
        try {
            if (alertService != null) {
                alertService.evaluateSensorData(sensor, request.getMetric(), request.getValue());
            }
        } catch (Exception e) {
            logger.warn("Failed to evaluate alert rules: {}", e.getMessage());
        }

        return SensorDataResponse.fromEntity(savedData);
    }

    /**
     * Submit multiple sensor readings in batch
     */
    public BatchSensorDataResponse submitBatchReadings(BatchSensorDataRequest batchRequest) {
        logger.info("Processing batch submission with {} readings", batchRequest.getReadings().size());

        BatchSensorDataResponse response = new BatchSensorDataResponse(batchRequest.getReadings().size());

        // Resolve the batch-level sensor if provided
        Sensor batchSensor = null;
        if (batchRequest.getSensorId() != null || batchRequest.getSensorUuid() != null
                || batchRequest.getApiKey() != null) {
            try {
                batchSensor = resolveSensor(batchRequest.getSensorId(),
                        batchRequest.getSensorUuid(), batchRequest.getApiKey());
            } catch (Exception e) {
                logger.warn("Failed to resolve batch-level sensor: {}", e.getMessage());
            }
        }

        LocalDateTime latestTimestamp = null;
        Sensor latestSensor = null;

        for (int i = 0; i < batchRequest.getReadings().size(); i++) {
            SensorDataRequest reading = batchRequest.getReadings().get(i);
            try {
                // Use batch-level sensor if reading doesn't specify one
                Sensor sensor = batchSensor;
                if (reading.hasSensorIdentifier()) {
                    sensor = resolveSensor(reading.getSensorId(), reading.getSensorUuid(), reading.getApiKey());
                }

                if (sensor == null) {
                    response.addError(i, "No sensor identifier provided");
                    continue;
                }

                if (sensor.getStatus() == SensorStatus.FAILED) {
                    response.addError(i, "Cannot submit readings for a failed sensor");
                    continue;
                }

                SensorData sensorData = new SensorData();
                mapRequestToEntity(reading, sensorData, sensor);

                SensorData savedData = sensorDataRepository.save(sensorData);
                response.addSavedReading(SensorDataResponse.fromEntity(savedData));

                // Broadcast to WebSocket subscribers
                try {
                    webSocketService.broadcastAll(savedData);
                } catch (Exception e) {
                    logger.warn("Failed to broadcast batch sensor data via WebSocket: {}", e.getMessage());
                }

                // Evaluate alert rules
                try {
                    if (alertService != null) {
                        alertService.evaluateSensorData(sensor, reading.getMetric(), reading.getValue());
                    }
                } catch (Exception e) {
                    logger.warn("Failed to evaluate alert rules in batch: {}", e.getMessage());
                }

                // Track the latest timestamp for updating sensor
                if (latestTimestamp == null || savedData.getTimestamp().isAfter(latestTimestamp)) {
                    latestTimestamp = savedData.getTimestamp();
                    latestSensor = sensor;
                }

            } catch (Exception e) {
                logger.warn("Failed to process reading at index {}: {}", i, e.getMessage());
                response.addError(i, e.getMessage());
            }
        }

        // Update the sensor's last reading timestamp
        if (latestSensor != null && latestTimestamp != null) {
            latestSensor.setLastReadingAt(latestTimestamp);
            sensorRepository.save(latestSensor);
        }

        logger.info("Batch submission completed - success={}, failures={}",
                response.getSuccessCount(), response.getFailureCount());

        return response;
    }

    /**
     * Get sensor data by ID
     */
    @Transactional(readOnly = true)
    public SensorDataResponse getById(Long id) {
        SensorData sensorData = sensorDataRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SensorData", "id", id));
        return SensorDataResponse.fromEntity(sensorData);
    }

    /**
     * Get historical data for a sensor with optional filters
     */
    @Transactional(readOnly = true)
    public PageResponse<SensorDataResponse> getHistoricalData(
            Long sensorId,
            String metric,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Pageable pageable) {

        logger.debug("Fetching historical data - sensorId={}, metric={}, range=[{} to {}]",
                sensorId, metric, startTime, endTime);

        // Verify sensor exists
        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        Page<SensorData> dataPage;

        if (metric != null && startTime != null && endTime != null) {
            dataPage = sensorDataRepository.findBySensorIdAndMetricAndTimeRange(
                    sensorId, metric, startTime, endTime, pageable);
        } else if (startTime != null && endTime != null) {
            dataPage = sensorDataRepository.findBySensorIdAndTimeRange(
                    sensorId, startTime, endTime, pageable);
        } else if (metric != null) {
            dataPage = sensorDataRepository.findBySensorIdAndMetricOrderByTimestampDesc(
                    sensorId, metric, pageable);
        } else {
            dataPage = sensorDataRepository.findBySensorIdOrderByTimestampDesc(sensorId, pageable);
        }

        Page<SensorDataResponse> responsePage = dataPage.map(SensorDataResponse::fromEntity);
        return PageResponse.of(responsePage);
    }

    /**
     * Get the latest reading for a sensor
     */
    @Transactional(readOnly = true)
    public SensorDataResponse getLatestReading(Long sensorId) {
        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        return sensorDataRepository.findFirstBySensorIdOrderByTimestampDesc(sensorId)
                .map(SensorDataResponse::fromEntity)
                .orElse(null);
    }

    /**
     * Get the latest reading for a sensor and specific metric
     */
    @Transactional(readOnly = true)
    public SensorDataResponse getLatestReadingByMetric(Long sensorId, String metric) {
        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        return sensorDataRepository.findFirstBySensorIdAndMetricOrderByTimestampDesc(sensorId, metric)
                .map(SensorDataResponse::fromEntity)
                .orElse(null);
    }

    /**
     * Get all latest readings for a sensor (one per metric)
     */
    @Transactional(readOnly = true)
    public List<SensorDataResponse> getAllLatestReadings(Long sensorId) {
        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        return sensorDataRepository.findLatestReadingsBySensorId(sensorId).stream()
                .map(SensorDataResponse::fromEntity)
                .toList();
    }

    /**
     * Get distinct metrics for a sensor
     */
    @Transactional(readOnly = true)
    public List<String> getMetricsForSensor(Long sensorId) {
        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        return sensorDataRepository.findDistinctMetricsBySensorId(sensorId);
    }

    /**
     * Get statistics for a sensor and metric within a time range
     */
    @Transactional(readOnly = true)
    public SensorDataStats getStatistics(Long sensorId, String metric,
            LocalDateTime startTime, LocalDateTime endTime) {

        if (!sensorRepository.existsById(sensorId)) {
            throw new ResourceNotFoundException("Sensor", "id", sensorId);
        }

        BigDecimal avg = sensorDataRepository.calculateAverage(sensorId, metric, startTime, endTime);
        BigDecimal min = sensorDataRepository.calculateMin(sensorId, metric, startTime, endTime);
        BigDecimal max = sensorDataRepository.calculateMax(sensorId, metric, startTime, endTime);
        long count = sensorDataRepository.countBySensorIdAndTimeRange(sensorId, startTime, endTime);

        return new SensorDataStats(sensorId, metric, startTime, endTime, avg, min, max, count);
    }

    /**
     * Count readings for a sensor
     */
    @Transactional(readOnly = true)
    public long countBySensor(Long sensorId) {
        return sensorDataRepository.countBySensorId(sensorId);
    }

    /**
     * Delete a sensor reading
     */
    public void deleteReading(Long id) {
        if (!sensorDataRepository.existsById(id)) {
            throw new ResourceNotFoundException("SensorData", "id", id);
        }
        sensorDataRepository.deleteById(id);
        logger.info("Deleted sensor reading with id={}", id);
    }

    // Helper methods

    private Sensor resolveSensor(Long sensorId, UUID sensorUuid, String apiKey) {
        if (sensorId != null) {
            return sensorRepository.findById(sensorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Sensor", "id", sensorId));
        }
        if (sensorUuid != null) {
            return sensorRepository.findByUuid(sensorUuid)
                    .orElseThrow(() -> new ResourceNotFoundException("Sensor", "uuid", sensorUuid));
        }
        if (apiKey != null && !apiKey.isBlank()) {
            return sensorRepository.findByApiKey(apiKey)
                    .orElseThrow(() -> new ResourceNotFoundException("Sensor", "apiKey", apiKey));
        }
        throw new BadRequestException("Sensor identifier is required (sensorId, sensorUuid, or apiKey)");
    }

    private void mapRequestToEntity(SensorDataRequest request, SensorData sensorData, Sensor sensor) {
        sensorData.setSensor(sensor);
        sensorData.setMetric(request.getMetric());
        sensorData.setValue(request.getValue());
        sensorData.setUnit(request.getUnit());
        sensorData.setTimestamp(request.getTimestamp() != null ? request.getTimestamp() : LocalDateTime.now());
        sensorData.setDataQualityScore(request.getDataQualityScore());
        sensorData.setRawValue(request.getRawValue());
        sensorData.setProcessedValue(request.getProcessedValue());
        sensorData.setMetadata(request.getMetadata());
    }

    // Inner class for statistics response
    public static class SensorDataStats {
        private Long sensorId;
        private String metric;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private BigDecimal average;
        private BigDecimal minimum;
        private BigDecimal maximum;
        private long count;

        public SensorDataStats(Long sensorId, String metric, LocalDateTime startTime,
                LocalDateTime endTime, BigDecimal average, BigDecimal minimum,
                BigDecimal maximum, long count) {
            this.sensorId = sensorId;
            this.metric = metric;
            this.startTime = startTime;
            this.endTime = endTime;
            this.average = average;
            this.minimum = minimum;
            this.maximum = maximum;
            this.count = count;
        }

        // Getters
        public Long getSensorId() { return sensorId; }
        public String getMetric() { return metric; }
        public LocalDateTime getStartTime() { return startTime; }
        public LocalDateTime getEndTime() { return endTime; }
        public BigDecimal getAverage() { return average; }
        public BigDecimal getMinimum() { return minimum; }
        public BigDecimal getMaximum() { return maximum; }
        public long getCount() { return count; }
    }
}
