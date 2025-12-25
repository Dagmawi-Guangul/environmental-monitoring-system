package com.environmental.monitoring.controller;

import com.environmental.monitoring.dto.CorrelationResult;
import com.environmental.monitoring.service.CorrelationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1/correlations")
public class CorrelationController {

    @Autowired
    private CorrelationService correlationService;

    @GetMapping
    public ResponseEntity<CorrelationResult> getCorrelationMatrix(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        return ResponseEntity.ok(correlationService.calculateCorrelationMatrix(startTime, endTime));
    }

    @GetMapping("/sensor/{sensorId}")
    public ResponseEntity<CorrelationResult> getSensorCorrelation(
            @PathVariable Long sensorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {
        return ResponseEntity.ok(correlationService.calculateSensorCorrelation(sensorId, startTime, endTime));
    }
}
