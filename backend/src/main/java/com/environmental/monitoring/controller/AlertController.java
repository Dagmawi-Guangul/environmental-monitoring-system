package com.environmental.monitoring.controller;

import com.environmental.monitoring.dto.*;
import com.environmental.monitoring.model.AlertSeverity;
import com.environmental.monitoring.model.AlertStatus;
import com.environmental.monitoring.model.SensorType;
import com.environmental.monitoring.service.AlertService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/alerts")
@Tag(name = "Alerts", description = "Alert management APIs")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    // ========================================
    // Alert Endpoints
    // ========================================

    @PostMapping
    @Operation(summary = "Create alert", description = "Create a new alert manually")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Alert created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    public ResponseEntity<AlertResponse> createAlert(@Valid @RequestBody AlertRequest request) {
        AlertResponse response = alertService.createAlert(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Get alerts", description = "Get alerts with optional filters")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Alerts retrieved successfully")
    })
    public ResponseEntity<PageResponse<AlertResponse>> getAlerts(
            @Parameter(description = "Filter by sensor ID")
            @RequestParam(required = false) Long sensorId,

            @Parameter(description = "Filter by status")
            @RequestParam(required = false) AlertStatus status,

            @Parameter(description = "Filter by severity")
            @RequestParam(required = false) AlertSeverity severity,

            @Parameter(description = "Start time filter")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,

            @Parameter(description = "End time filter")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,

            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("triggeredAt").descending());
        PageResponse<AlertResponse> response = alertService.getAlerts(sensorId, status, severity, startTime, endTime, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/active")
    @Operation(summary = "Get active alerts", description = "Get all currently active alerts")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Active alerts retrieved")
    })
    public ResponseEntity<List<AlertResponse>> getActiveAlerts() {
        List<AlertResponse> alerts = alertService.getActiveAlerts();
        return ResponseEntity.ok(alerts);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get alert by ID", description = "Get a specific alert by its ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Alert found"),
            @ApiResponse(responseCode = "404", description = "Alert not found")
    })
    public ResponseEntity<AlertResponse> getAlertById(@PathVariable Long id) {
        AlertResponse response = alertService.getAlertById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/sensor/{sensorId}")
    @Operation(summary = "Get alerts by sensor", description = "Get alerts for a specific sensor")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Alerts retrieved")
    })
    public ResponseEntity<PageResponse<AlertResponse>> getAlertsBySensor(
            @PathVariable Long sensorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("triggeredAt").descending());
        PageResponse<AlertResponse> response = alertService.getAlertsBySensor(sensorId, pageable);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/acknowledge")
    @Operation(summary = "Acknowledge alert", description = "Acknowledge an active alert")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Alert acknowledged"),
            @ApiResponse(responseCode = "404", description = "Alert not found")
    })
    public ResponseEntity<AlertResponse> acknowledgeAlert(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails != null ? userDetails.getUsername() : "system";
        AlertResponse response = alertService.acknowledgeAlert(id, username);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/resolve")
    @Operation(summary = "Resolve alert", description = "Resolve an alert with optional notes")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Alert resolved"),
            @ApiResponse(responseCode = "404", description = "Alert not found")
    })
    public ResponseEntity<AlertResponse> resolveAlert(
            @PathVariable Long id,
            @RequestParam(required = false) String notes,
            @AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails != null ? userDetails.getUsername() : "system";
        AlertResponse response = alertService.resolveAlert(id, username, notes);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete alert", description = "Delete an alert by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Alert deleted"),
            @ApiResponse(responseCode = "404", description = "Alert not found")
    })
    public ResponseEntity<Void> deleteAlert(@PathVariable Long id) {
        alertService.deleteAlert(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    @Operation(summary = "Get alert statistics", description = "Get alert and rule statistics")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statistics retrieved")
    })
    public ResponseEntity<AlertService.AlertStats> getAlertStats() {
        AlertService.AlertStats stats = alertService.getAlertStats();
        return ResponseEntity.ok(stats);
    }

    // ========================================
    // Alert Rule Endpoints
    // ========================================

    @PostMapping("/rules")
    @Operation(summary = "Create alert rule", description = "Create a new alert rule")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Rule created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request data")
    })
    public ResponseEntity<AlertRuleResponse> createAlertRule(
            @Valid @RequestBody AlertRuleRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        String username = userDetails != null ? userDetails.getUsername() : "system";
        AlertRuleResponse response = alertService.createAlertRule(request, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/rules")
    @Operation(summary = "Get alert rules", description = "Get alert rules with optional filters")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rules retrieved successfully")
    })
    public ResponseEntity<PageResponse<AlertRuleResponse>> getAlertRules(
            @Parameter(description = "Filter by sensor ID")
            @RequestParam(required = false) Long sensorId,

            @Parameter(description = "Filter by sensor type")
            @RequestParam(required = false) SensorType sensorType,

            @Parameter(description = "Filter by metric type")
            @RequestParam(required = false) String metricType,

            @Parameter(description = "Filter by severity")
            @RequestParam(required = false) AlertSeverity severity,

            @Parameter(description = "Filter by enabled status")
            @RequestParam(required = false) Boolean enabled,

            @Parameter(description = "Page number")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        PageResponse<AlertRuleResponse> response = alertService.getAlertRules(sensorId, sensorType, metricType, severity, enabled, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/rules/{id}")
    @Operation(summary = "Get alert rule by ID", description = "Get a specific alert rule")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rule found"),
            @ApiResponse(responseCode = "404", description = "Rule not found")
    })
    public ResponseEntity<AlertRuleResponse> getAlertRuleById(@PathVariable Long id) {
        AlertRuleResponse response = alertService.getAlertRuleById(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/rules/{id}")
    @Operation(summary = "Update alert rule", description = "Update an existing alert rule")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Rule updated"),
            @ApiResponse(responseCode = "400", description = "Invalid request data"),
            @ApiResponse(responseCode = "404", description = "Rule not found")
    })
    public ResponseEntity<AlertRuleResponse> updateAlertRule(
            @PathVariable Long id,
            @Valid @RequestBody AlertRuleRequest request) {
        AlertRuleResponse response = alertService.updateAlertRule(id, request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/rules/{id}/toggle")
    @Operation(summary = "Toggle alert rule", description = "Enable or disable an alert rule")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Rule toggled"),
            @ApiResponse(responseCode = "404", description = "Rule not found")
    })
    public ResponseEntity<Void> toggleAlertRule(
            @PathVariable Long id,
            @RequestParam boolean enabled) {
        alertService.toggleAlertRule(id, enabled);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/rules/{id}")
    @Operation(summary = "Delete alert rule", description = "Delete an alert rule by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Rule deleted"),
            @ApiResponse(responseCode = "404", description = "Rule not found")
    })
    public ResponseEntity<Void> deleteAlertRule(@PathVariable Long id) {
        alertService.deleteAlertRule(id);
        return ResponseEntity.noContent().build();
    }
}
