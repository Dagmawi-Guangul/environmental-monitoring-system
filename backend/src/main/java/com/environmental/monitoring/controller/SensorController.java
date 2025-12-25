package com.environmental.monitoring.controller;

import com.environmental.monitoring.dto.PageResponse;
import com.environmental.monitoring.dto.SensorRequest;
import com.environmental.monitoring.dto.SensorResponse;
import com.environmental.monitoring.model.SensorStatus;
import com.environmental.monitoring.model.SensorType;
import com.environmental.monitoring.service.SensorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sensors")
@Tag(name = "Sensors", description = "Sensor management API")
public class SensorController {

    private final SensorService sensorService;

    public SensorController(SensorService sensorService) {
        this.sensorService = sensorService;
    }

    @Operation(summary = "Create a new sensor", description = "Creates a new sensor with the provided details")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Sensor created successfully",
                    content = @Content(schema = @Schema(implementation = SensorResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid input"),
            @ApiResponse(responseCode = "409", description = "Sensor with this name already exists")
    })
    @PostMapping
    public ResponseEntity<SensorResponse> createSensor(
            @Valid @RequestBody SensorRequest request) {
        SensorResponse sensor = sensorService.createSensor(request);
        return new ResponseEntity<>(sensor, HttpStatus.CREATED);
    }

    @Operation(summary = "Get all sensors", description = "Retrieves all sensors with optional filtering and pagination")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved sensors")
    })
    @GetMapping
    public ResponseEntity<PageResponse<SensorResponse>> getAllSensors(
            @Parameter(description = "Filter by sensor status")
            @RequestParam(required = false) SensorStatus status,
            @Parameter(description = "Filter by sensor type")
            @RequestParam(required = false) SensorType type,
            @Parameter(description = "Filter by location ID")
            @RequestParam(required = false) Long locationId,
            @Parameter(description = "Page number (0-based)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field")
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction (asc/desc)")
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        PageResponse<SensorResponse> sensors;
        if (status != null || type != null || locationId != null) {
            sensors = sensorService.getSensorsByFilters(status, type, locationId, pageable);
        } else {
            sensors = sensorService.getAllSensors(pageable);
        }

        return ResponseEntity.ok(sensors);
    }

    @Operation(summary = "Get sensor by ID", description = "Retrieves a specific sensor by its ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved sensor"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<SensorResponse> getSensorById(
            @Parameter(description = "Sensor ID")
            @PathVariable Long id) {
        SensorResponse sensor = sensorService.getSensorById(id);
        return ResponseEntity.ok(sensor);
    }

    @Operation(summary = "Get sensor by UUID", description = "Retrieves a specific sensor by its UUID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved sensor"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    @GetMapping("/uuid/{uuid}")
    public ResponseEntity<SensorResponse> getSensorByUuid(
            @Parameter(description = "Sensor UUID")
            @PathVariable UUID uuid) {
        SensorResponse sensor = sensorService.getSensorByUuid(uuid);
        return ResponseEntity.ok(sensor);
    }

    @Operation(summary = "Update sensor", description = "Updates an existing sensor with the provided details")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sensor updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid input"),
            @ApiResponse(responseCode = "404", description = "Sensor not found"),
            @ApiResponse(responseCode = "409", description = "Sensor with this name already exists")
    })
    @PutMapping("/{id}")
    public ResponseEntity<SensorResponse> updateSensor(
            @Parameter(description = "Sensor ID")
            @PathVariable Long id,
            @Valid @RequestBody SensorRequest request) {
        SensorResponse sensor = sensorService.updateSensor(id, request);
        return ResponseEntity.ok(sensor);
    }

    @Operation(summary = "Update sensor status", description = "Updates the status of a sensor")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sensor status updated successfully"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    @PatchMapping("/{id}/status")
    public ResponseEntity<SensorResponse> updateSensorStatus(
            @Parameter(description = "Sensor ID")
            @PathVariable Long id,
            @RequestBody Map<String, String> statusUpdate) {
        SensorStatus status = SensorStatus.valueOf(statusUpdate.get("status"));
        SensorResponse sensor = sensorService.updateSensorStatus(id, status);
        return ResponseEntity.ok(sensor);
    }

    @Operation(summary = "Delete sensor", description = "Deletes a sensor by its ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Sensor deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Sensor not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSensor(
            @Parameter(description = "Sensor ID")
            @PathVariable Long id) {
        sensorService.deleteSensor(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Get sensors by location", description = "Retrieves all sensors at a specific location")
    @GetMapping("/location/{locationId}")
    public ResponseEntity<List<SensorResponse>> getSensorsByLocation(
            @Parameter(description = "Location ID")
            @PathVariable Long locationId) {
        List<SensorResponse> sensors = sensorService.getSensorsByLocationId(locationId);
        return ResponseEntity.ok(sensors);
    }

    @Operation(summary = "Get sensors with coordinates", description = "Retrieves all sensors that have GPS coordinates")
    @GetMapping("/map")
    public ResponseEntity<List<SensorResponse>> getSensorsWithCoordinates() {
        List<SensorResponse> sensors = sensorService.getAllSensorsWithCoordinates();
        return ResponseEntity.ok(sensors);
    }

    @Operation(summary = "Get sensors within bounds", description = "Retrieves sensors within geographic bounds")
    @GetMapping("/bounds")
    public ResponseEntity<List<SensorResponse>> getSensorsWithinBounds(
            @RequestParam double minLat,
            @RequestParam double maxLat,
            @RequestParam double minLng,
            @RequestParam double maxLng) {
        List<SensorResponse> sensors = sensorService.getSensorsWithinBounds(minLat, maxLat, minLng, maxLng);
        return ResponseEntity.ok(sensors);
    }

    @Operation(summary = "Get sensor statistics", description = "Retrieves sensor count statistics")
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getSensorStats() {
        Map<String, Object> stats = Map.of(
                "total", sensorService.countAll(),
                "active", sensorService.countByStatus(SensorStatus.ACTIVE),
                "inactive", sensorService.countByStatus(SensorStatus.INACTIVE),
                "maintenance", sensorService.countByStatus(SensorStatus.MAINTENANCE),
                "failed", sensorService.countByStatus(SensorStatus.FAILED)
        );
        return ResponseEntity.ok(stats);
    }

    @Operation(summary = "Get stale sensors", description = "Retrieves sensors with stale data (no readings for specified hours)")
    @GetMapping("/stale")
    public ResponseEntity<List<SensorResponse>> getStaleSensors(
            @Parameter(description = "Hours threshold for stale data")
            @RequestParam(defaultValue = "24") int hoursThreshold) {
        List<SensorResponse> sensors = sensorService.getSensorsWithStaleData(hoursThreshold);
        return ResponseEntity.ok(sensors);
    }
}
