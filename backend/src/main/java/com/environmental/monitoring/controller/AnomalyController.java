package com.environmental.monitoring.controller;

import com.environmental.monitoring.dto.AnomalyResponse;
import com.environmental.monitoring.service.AnomalyDetectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/anomalies")
public class AnomalyController {

    @Autowired
    private AnomalyDetectionService anomalyDetectionService;

    @GetMapping
    public ResponseEntity<Page<AnomalyResponse>> getAnomalies(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(anomalyDetectionService.getAnomalies(pageable));
    }

    @GetMapping("/sensor/{sensorId}")
    public ResponseEntity<Page<AnomalyResponse>> getAnomaliesBySensor(
            @PathVariable Long sensorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(anomalyDetectionService.getAnomaliesBySensor(sensorId, pageable));
    }

    @PutMapping("/{id}/acknowledge")
    public ResponseEntity<AnomalyResponse> acknowledgeAnomaly(
            @PathVariable Long id,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "system";
        return ResponseEntity.ok(anomalyDetectionService.acknowledgeAnomaly(id, username));
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getAnomalyStats() {
        return ResponseEntity.ok(anomalyDetectionService.getAnomalyStats());
    }
}
