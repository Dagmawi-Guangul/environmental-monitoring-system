package com.environmental.monitoring.controller;

import com.environmental.monitoring.dto.PageResponse;
import com.environmental.monitoring.dto.ReportRequest;
import com.environmental.monitoring.dto.ReportResponse;
import com.environmental.monitoring.model.ReportFormat;
import com.environmental.monitoring.model.ReportStatus;
import com.environmental.monitoring.model.ReportType;
import com.environmental.monitoring.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Report generation and management endpoints")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    // ==========================================
    // Report Generation
    // ==========================================

    @PostMapping
    @Operation(summary = "Create a new report",
               description = "Generate a new report with the specified parameters")
    public ResponseEntity<ReportResponse> createReport(
            @Valid @RequestBody ReportRequest request,
            Authentication authentication) {

        String username = authentication != null ? authentication.getName() : "anonymous";
        ReportResponse response = reportService.createReport(request, username);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/quick/{type}")
    @Operation(summary = "Quick report generation",
               description = "Generate a quick report with default parameters")
    public ResponseEntity<ReportResponse> createQuickReport(
            @PathVariable ReportType type,
            @RequestParam(defaultValue = "PDF") ReportFormat format,
            @RequestParam(required = false) Long sensorId,
            Authentication authentication) {

        ReportRequest request = new ReportRequest();
        request.setName(type.getDisplayName() + " - Quick Report");
        request.setReportType(type);
        request.setFormat(format);
        request.setSensorId(sensorId);

        String username = authentication != null ? authentication.getName() : "anonymous";
        ReportResponse response = reportService.createReport(request, username);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ==========================================
    // Report Queries
    // ==========================================

    @GetMapping
    @Operation(summary = "List all reports",
               description = "Get paginated list of reports with optional filters")
    public ResponseEntity<PageResponse<ReportResponse>> getReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) ReportType reportType,
            @RequestParam(required = false) String createdBy,
            @RequestParam(required = false) Long sensorId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        PageResponse<ReportResponse> response = reportService.getReports(
                status, reportType, createdBy, sensorId, pageable);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get report by ID",
               description = "Retrieve details of a specific report")
    public ResponseEntity<ReportResponse> getReportById(@PathVariable Long id) {
        ReportResponse response = reportService.getReportById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/my")
    @Operation(summary = "Get my reports",
               description = "Get reports created by the current user")
    public ResponseEntity<PageResponse<ReportResponse>> getMyReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {

        String username = authentication != null ? authentication.getName() : "anonymous";
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        PageResponse<ReportResponse> response = reportService.getReports(
                null, null, username, null, pageable);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // Report Download
    // ==========================================

    @GetMapping("/{id}/download")
    @Operation(summary = "Download report",
               description = "Download the generated report file")
    public ResponseEntity<byte[]> downloadReport(@PathVariable Long id) {
        try {
            ReportResponse report = reportService.getReportById(id);
            byte[] content = reportService.downloadReport(id);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(report.getFormat().getMimeType()));
            headers.setContentDispositionFormData("attachment",
                    report.getName().replaceAll("[^a-zA-Z0-9]", "_") + report.getFormat().getExtension());
            headers.setContentLength(content.length);

            return new ResponseEntity<>(content, headers, HttpStatus.OK);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ==========================================
    // Report Management
    // ==========================================

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete report",
               description = "Delete a report and its associated file")
    public ResponseEntity<Void> deleteReport(@PathVariable Long id) {
        reportService.deleteReport(id);
        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // Report Statistics & Metadata
    // ==========================================

    @GetMapping("/stats")
    @Operation(summary = "Get report statistics",
               description = "Get overall statistics about reports")
    public ResponseEntity<Map<String, Object>> getReportStats() {
        Map<String, Object> stats = reportService.getReportStats();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/types")
    @Operation(summary = "Get report types",
               description = "Get list of available report types")
    public ResponseEntity<List<Map<String, String>>> getReportTypes() {
        List<Map<String, String>> types = Arrays.stream(ReportType.values())
                .map(t -> Map.of("value", t.name(), "label", t.getDisplayName()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(types);
    }

    @GetMapping("/formats")
    @Operation(summary = "Get report formats",
               description = "Get list of available report formats")
    public ResponseEntity<List<Map<String, String>>> getReportFormats() {
        List<Map<String, String>> formats = Arrays.stream(ReportFormat.values())
                .map(f -> Map.of("value", f.name(), "label", f.name(), "extension", f.getExtension()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(formats);
    }

    @GetMapping("/statuses")
    @Operation(summary = "Get report statuses",
               description = "Get list of possible report statuses")
    public ResponseEntity<List<Map<String, String>>> getReportStatuses() {
        List<Map<String, String>> statuses = Arrays.stream(ReportStatus.values())
                .map(s -> Map.of("value", s.name(), "label", s.getDisplayName()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(statuses);
    }
}
