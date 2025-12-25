package com.environmental.monitoring.controller;

import com.environmental.monitoring.dto.*;
import com.environmental.monitoring.service.SensorDataService;
import com.environmental.monitoring.service.SensorDataService.SensorDataStats;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/data")
@Tag(name = "Sensor Data", description = "Sensor data ingestion and retrieval APIs")
public class SensorDataController {

    private final SensorDataService sensorDataService;

    public SensorDataController(SensorDataService sensorDataService) {
        this.sensorDataService = sensorDataService;
    }

    @PostMapping
    @Operation(summary = "Submit sensor reading", description = "Submit a single sensor data reading")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Reading submitted successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    public ResponseEntity<SensorDataResponse> submitReading(
            @Valid @RequestBody SensorDataRequest request) {
        SensorDataResponse response = sensorDataService.submitReading(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/batch")
    @Operation(summary = "Submit batch readings", description = "Submit multiple sensor readings at once (max 1000)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Batch processed (check response for individual results)"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<BatchSensorDataResponse> submitBatchReadings(
            @Valid @RequestBody BatchSensorDataRequest request) {
        BatchSensorDataResponse response = sensorDataService.submitBatchReadings(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get reading by ID", description = "Retrieve a specific sensor reading by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Reading found"),
            @ApiResponse(responseCode = "404", description = "Reading not found")
    })
    public ResponseEntity<SensorDataResponse> getReadingById(@PathVariable Long id) {
        SensorDataResponse response = sensorDataService.getById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/historical")
    @Operation(summary = "Get historical data", description = "Retrieve historical sensor data with optional filters")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Data retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    public ResponseEntity<PageResponse<SensorDataResponse>> getHistoricalData(
            @Parameter(description = "Sensor ID", required = true)
            @RequestParam Long sensorId,

            @Parameter(description = "Metric type filter")
            @RequestParam(required = false) String metric,

            @Parameter(description = "Start time (ISO format)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,

            @Parameter(description = "End time (ISO format)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,

            @Parameter(description = "Page number (0-based)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "100") int size) {

        Pageable pageable = PageRequest.of(page, Math.min(size, 1000), Sort.by("timestamp").descending());
        PageResponse<SensorDataResponse> response = sensorDataService.getHistoricalData(
                sensorId, metric, startTime, endTime, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/sensor/{sensorId}/latest")
    @Operation(summary = "Get latest reading", description = "Get the most recent reading for a sensor")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Latest reading found"),
            @ApiResponse(responseCode = "204", description = "No readings available"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    public ResponseEntity<SensorDataResponse> getLatestReading(@PathVariable Long sensorId) {
        SensorDataResponse response = sensorDataService.getLatestReading(sensorId);
        if (response == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/sensor/{sensorId}/latest/{metric}")
    @Operation(summary = "Get latest reading by metric", description = "Get the most recent reading for a sensor and metric")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Latest reading found"),
            @ApiResponse(responseCode = "204", description = "No readings available for this metric"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    public ResponseEntity<SensorDataResponse> getLatestReadingByMetric(
            @PathVariable Long sensorId,
            @PathVariable String metric) {
        SensorDataResponse response = sensorDataService.getLatestReadingByMetric(sensorId, metric);
        if (response == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/sensor/{sensorId}/latest-all")
    @Operation(summary = "Get all latest readings", description = "Get the latest reading for each metric of a sensor")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Latest readings retrieved"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    public ResponseEntity<List<SensorDataResponse>> getAllLatestReadings(@PathVariable Long sensorId) {
        List<SensorDataResponse> response = sensorDataService.getAllLatestReadings(sensorId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/sensor/{sensorId}/metrics")
    @Operation(summary = "Get sensor metrics", description = "Get list of all metrics recorded for a sensor")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Metrics list retrieved"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    public ResponseEntity<List<String>> getSensorMetrics(@PathVariable Long sensorId) {
        List<String> metrics = sensorDataService.getMetricsForSensor(sensorId);
        return ResponseEntity.ok(metrics);
    }

    @GetMapping("/sensor/{sensorId}/stats")
    @Operation(summary = "Get statistics", description = "Get statistical summary for a sensor and metric within a time range")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statistics calculated"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    public ResponseEntity<SensorDataStats> getStatistics(
            @PathVariable Long sensorId,

            @Parameter(description = "Metric type", required = true)
            @RequestParam String metric,

            @Parameter(description = "Start time (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,

            @Parameter(description = "End time (ISO format)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {

        SensorDataStats stats = sensorDataService.getStatistics(sensorId, metric, startTime, endTime);
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/sensor/{sensorId}/count")
    @Operation(summary = "Get reading count", description = "Get total number of readings for a sensor")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Count retrieved")
    })
    public ResponseEntity<Long> getReadingCount(@PathVariable Long sensorId) {
        long count = sensorDataService.countBySensor(sensorId);
        return ResponseEntity.ok(count);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete reading", description = "Delete a sensor reading by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Reading deleted"),
            @ApiResponse(responseCode = "404", description = "Reading not found")
    })
    public ResponseEntity<Void> deleteReading(@PathVariable Long id) {
        sensorDataService.deleteReading(id);
        return ResponseEntity.noContent().build();
    }
}
