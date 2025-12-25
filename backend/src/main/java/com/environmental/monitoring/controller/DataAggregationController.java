package com.environmental.monitoring.controller;

import com.environmental.monitoring.dto.AggregationRequest;
import com.environmental.monitoring.dto.AggregationResponse;
import com.environmental.monitoring.dto.AggregationSummary;
import com.environmental.monitoring.dto.PageResponse;
import com.environmental.monitoring.model.PeriodType;
import com.environmental.monitoring.service.DataAggregationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/aggregations")
@Tag(name = "Data Aggregations", description = "Endpoints for data aggregation and statistics")
public class DataAggregationController {

    private final DataAggregationService aggregationService;

    public DataAggregationController(DataAggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    // ==========================================
    // Query Endpoints
    // ==========================================

    @GetMapping("/sensor/{sensorId}")
    @Operation(summary = "Get aggregations for a sensor",
               description = "Retrieve paginated aggregation data for a specific sensor")
    public ResponseEntity<PageResponse<AggregationResponse>> getAggregations(
            @PathVariable Long sensorId,
            @RequestParam(required = false) String metric,
            @RequestParam(required = false) PeriodType periodType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "periodStart"));
        PageResponse<AggregationResponse> response = aggregationService.getAggregations(
                sensorId, metric, periodType, pageable);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/sensor/{sensorId}/range")
    @Operation(summary = "Get aggregations within a time range",
               description = "Retrieve aggregation data for a sensor within a specific time range")
    public ResponseEntity<List<AggregationResponse>> getAggregationsByTimeRange(
            @PathVariable Long sensorId,
            @RequestParam String metric,
            @RequestParam PeriodType periodType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {

        List<AggregationResponse> aggregations = aggregationService.getAggregationsByTimeRange(
                sensorId, metric, periodType, startTime, endTime);

        return ResponseEntity.ok(aggregations);
    }

    @GetMapping("/sensor/{sensorId}/latest")
    @Operation(summary = "Get latest aggregations for a sensor",
               description = "Retrieve the most recent aggregation for each metric")
    public ResponseEntity<List<AggregationResponse>> getLatestAggregations(
            @PathVariable Long sensorId,
            @RequestParam(defaultValue = "HOURLY") PeriodType periodType) {

        List<AggregationResponse> aggregations = aggregationService.getLatestAggregations(sensorId, periodType);
        return ResponseEntity.ok(aggregations);
    }

    @GetMapping("/sensor/{sensorId}/summary")
    @Operation(summary = "Get aggregation summary",
               description = "Get comprehensive aggregation summary with trends and moving averages")
    public ResponseEntity<AggregationSummary> getAggregationSummary(
            @PathVariable Long sensorId,
            @RequestParam String metric) {

        AggregationSummary summary = aggregationService.getAggregationSummary(sensorId, metric);
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get aggregation by ID",
               description = "Retrieve a specific aggregation record by its ID")
    public ResponseEntity<AggregationResponse> getAggregationById(@PathVariable Long id) {
        AggregationResponse aggregation = aggregationService.getAggregationById(id);
        return ResponseEntity.ok(aggregation);
    }

    @GetMapping("/compare")
    @Operation(summary = "Compare aggregations across sensors",
               description = "Compare aggregation data across multiple sensors for a specific metric")
    public ResponseEntity<Map<Long, List<AggregationResponse>>> compareAggregations(
            @RequestParam List<Long> sensorIds,
            @RequestParam String metric,
            @RequestParam PeriodType periodType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {

        Map<Long, List<AggregationResponse>> comparison = aggregationService.compareAggregations(
                sensorIds, metric, periodType, startTime, endTime);

        return ResponseEntity.ok(comparison);
    }

    // ==========================================
    // Manual Aggregation Endpoints
    // ==========================================

    @PostMapping("/trigger")
    @Operation(summary = "Trigger manual aggregation",
               description = "Manually trigger aggregation for a specific sensor and time range")
    public ResponseEntity<List<AggregationResponse>> triggerAggregation(
            @Valid @RequestBody AggregationRequest request) {

        LocalDateTime startTime = request.getStartTime();
        LocalDateTime endTime = request.getEndTime();

        // Default to last period if not specified
        if (startTime == null || endTime == null) {
            endTime = LocalDateTime.now();
            startTime = switch (request.getPeriodType()) {
                case HOURLY -> endTime.minusHours(1);
                case DAILY -> endTime.minusDays(1);
                case WEEKLY -> endTime.minusWeeks(1);
                case MONTHLY -> endTime.minusMonths(1);
            };
        }

        List<AggregationResponse> results = aggregationService.triggerAggregation(
                request.getSensorId(), request.getMetric(), request.getPeriodType(),
                startTime, endTime);

        return ResponseEntity.ok(results);
    }

    @PostMapping("/trigger/all")
    @Operation(summary = "Trigger aggregation for all sensors",
               description = "Manually trigger aggregation for all active sensors")
    public ResponseEntity<Map<String, Object>> triggerAllAggregations(
            @RequestParam PeriodType periodType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {

        // Default to last period if not specified
        if (startTime == null || endTime == null) {
            endTime = LocalDateTime.now();
            startTime = switch (periodType) {
                case HOURLY -> endTime.minusHours(1);
                case DAILY -> endTime.minusDays(1);
                case WEEKLY -> endTime.minusWeeks(1);
                case MONTHLY -> endTime.minusMonths(1);
            };
        }

        aggregationService.aggregateAllSensors(periodType, startTime, endTime);

        return ResponseEntity.ok(Map.of(
                "message", "Aggregation triggered for all sensors",
                "periodType", periodType.name(),
                "startTime", startTime.toString(),
                "endTime", endTime.toString()
        ));
    }

    @PostMapping("/backfill/{sensorId}")
    @Operation(summary = "Backfill missing aggregations",
               description = "Backfill missing aggregation data for a specific sensor and time range")
    public ResponseEntity<Map<String, Object>> backfillAggregations(
            @PathVariable Long sensorId,
            @RequestParam PeriodType periodType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {

        aggregationService.backfillAggregations(sensorId, periodType, startTime, endTime);

        return ResponseEntity.ok(Map.of(
                "message", "Backfill complete",
                "sensorId", sensorId,
                "periodType", periodType.name(),
                "startTime", startTime.toString(),
                "endTime", endTime.toString()
        ));
    }

    // ==========================================
    // Statistics Endpoints
    // ==========================================

    @GetMapping("/stats")
    @Operation(summary = "Get aggregation statistics",
               description = "Get overall statistics about stored aggregations")
    public ResponseEntity<Map<String, Object>> getAggregationStats() {
        Map<String, Object> stats = aggregationService.getAggregationStats();
        return ResponseEntity.ok(stats);
    }
}
