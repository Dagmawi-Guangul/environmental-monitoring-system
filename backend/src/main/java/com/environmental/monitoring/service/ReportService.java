package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.PageResponse;
import com.environmental.monitoring.dto.ReportRequest;
import com.environmental.monitoring.dto.ReportResponse;
import com.environmental.monitoring.exception.BadRequestException;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.*;
import com.environmental.monitoring.repository.*;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.*;
import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ReportService {

    private static final Logger logger = LoggerFactory.getLogger(ReportService.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final ReportRepository reportRepository;
    private final SensorRepository sensorRepository;
    private final SensorDataRepository sensorDataRepository;
    private final AlertRepository alertRepository;
    private final DataAggregationRepository aggregationRepository;

    @Value("${app.reports.storage-path:./reports}")
    private String storagePath;

    @Value("${app.reports.expiry-days:7}")
    private int expiryDays;

    public ReportService(ReportRepository reportRepository,
                        SensorRepository sensorRepository,
                        SensorDataRepository sensorDataRepository,
                        AlertRepository alertRepository,
                        DataAggregationRepository aggregationRepository) {
        this.reportRepository = reportRepository;
        this.sensorRepository = sensorRepository;
        this.sensorDataRepository = sensorDataRepository;
        this.alertRepository = alertRepository;
        this.aggregationRepository = aggregationRepository;
    }

    // ==========================================
    // Report Generation
    // ==========================================

    /**
     * Create and generate a report
     */
    public ReportResponse createReport(ReportRequest request, String username) {
        // Create report record
        Report report = new Report(request.getName(), request.getReportType(), request.getFormat());
        report.setDescription(request.getDescription());
        report.setCreatedBy(username);
        report.setPeriodStart(request.getPeriodStart());
        report.setPeriodEnd(request.getPeriodEnd());
        report.setExpiresAt(LocalDateTime.now().plusDays(expiryDays));

        // Set sensor if provided
        if (request.getSensorId() != null) {
            Sensor sensor = sensorRepository.findById(request.getSensorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sensor", "id", request.getSensorId()));
            report.setSensor(sensor);
        }

        // Save parameters as JSON
        report.setParameters(serializeParameters(request));

        report = reportRepository.save(report);

        // Generate report asynchronously
        generateReportAsync(report.getId(), request);

        return ReportResponse.fromEntity(report);
    }

    /**
     * Generate report asynchronously (for scheduled reports that already have Report entity)
     */
    @Async
    public void generateReportAsync(Long reportId) {
        Report report = reportRepository.findById(reportId).orElse(null);
        if (report == null) {
            logger.error("Report not found for async generation: {}", reportId);
            return;
        }
        // Create a request from the report entity
        ReportRequest request = new ReportRequest();
        request.setName(report.getName());
        request.setReportType(report.getReportType());
        request.setFormat(report.getFormat());
        request.setPeriodStart(report.getPeriodStart());
        request.setPeriodEnd(report.getPeriodEnd());
        request.setIncludeStatistics(true);
        request.setIncludeCharts(true);
        generateReportAsync(reportId, request);
    }

    /**
     * Generate report asynchronously
     */
    @Async
    public void generateReportAsync(Long reportId, ReportRequest request) {
        Report report = reportRepository.findById(reportId).orElse(null);
        if (report == null) {
            logger.error("Report not found for async generation: {}", reportId);
            return;
        }

        try {
            report.markAsGenerating();
            reportRepository.save(report);

            // Ensure storage directory exists
            Path storageDir = Paths.get(storagePath);
            if (!Files.exists(storageDir)) {
                Files.createDirectories(storageDir);
            }

            // Generate file
            String fileName = generateFileName(report);
            Path filePath = storageDir.resolve(fileName);

            long fileSize;
            switch (request.getFormat()) {
                case PDF:
                    fileSize = generatePdfReport(report, request, filePath);
                    break;
                case CSV:
                    fileSize = generateCsvReport(report, request, filePath);
                    break;
                case JSON:
                    fileSize = generateJsonReport(report, request, filePath);
                    break;
                default:
                    throw new BadRequestException("Unsupported format: " + request.getFormat());
            }

            report.markAsCompleted(filePath.toString(), fileSize);
            reportRepository.save(report);

            logger.info("Report generated successfully: {} ({})", report.getName(), formatFileSize(fileSize));

        } catch (Exception e) {
            logger.error("Failed to generate report {}: {}", reportId, e.getMessage(), e);
            report.markAsFailed(e.getMessage());
            reportRepository.save(report);
        }
    }

    /**
     * Generate PDF report
     */
    private long generatePdfReport(Report report, ReportRequest request, Path filePath) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(filePath.toFile())) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, fos);
            document.open();

            // Add header
            addPdfHeader(document, report);

            // Add content based on report type
            switch (report.getReportType()) {
                case SENSOR_SUMMARY:
                    addSensorSummaryContent(document, report, request);
                    break;
                case DATA_ANALYSIS:
                    addDataAnalysisContent(document, report, request);
                    break;
                case ALERT_SUMMARY:
                    addAlertSummaryContent(document, report, request);
                    break;
                case COMPLIANCE:
                case PERFORMANCE:
                case CUSTOM:
                    addGenericContent(document, report, request);
                    break;
            }

            // Add footer
            addPdfFooter(document, report);

            document.close();
        }

        return Files.size(filePath);
    }

    private void addPdfHeader(Document document, Report report) throws DocumentException {
        Font titleFont = new Font(Font.HELVETICA, 20, Font.BOLD, new Color(0, 102, 153));
        Font subtitleFont = new Font(Font.HELVETICA, 12, Font.NORMAL, Color.GRAY);

        Paragraph title = new Paragraph(report.getName(), titleFont);
        title.setAlignment(Element.ALIGN_CENTER);
        title.setSpacingAfter(10);
        document.add(title);

        Paragraph subtitle = new Paragraph("Environmental Monitoring System", subtitleFont);
        subtitle.setAlignment(Element.ALIGN_CENTER);
        subtitle.setSpacingAfter(5);
        document.add(subtitle);

        String dateRange = "";
        if (report.getPeriodStart() != null && report.getPeriodEnd() != null) {
            dateRange = String.format("Period: %s to %s",
                    report.getPeriodStart().format(DATE_FORMATTER),
                    report.getPeriodEnd().format(DATE_FORMATTER));
        }
        Paragraph period = new Paragraph(dateRange, subtitleFont);
        period.setAlignment(Element.ALIGN_CENTER);
        period.setSpacingAfter(20);
        document.add(period);

        // Add horizontal line
        document.add(new Paragraph(" "));
        LineSeparator line = new LineSeparator();
        document.add(new Chunk(line));
        document.add(new Paragraph(" "));
    }

    private void addSensorSummaryContent(Document document, Report report, ReportRequest request) throws DocumentException {
        Font sectionFont = new Font(Font.HELVETICA, 14, Font.BOLD);
        Font normalFont = new Font(Font.HELVETICA, 10, Font.NORMAL);

        // Get sensors
        List<Sensor> sensors;
        if (request.getSensorId() != null) {
            sensors = sensorRepository.findById(request.getSensorId())
                    .map(List::of)
                    .orElse(Collections.emptyList());
        } else if (request.getSensorIds() != null && !request.getSensorIds().isEmpty()) {
            sensors = sensorRepository.findAllById(request.getSensorIds());
        } else {
            sensors = sensorRepository.findAll();
        }

        // Sensor Overview Section
        document.add(new Paragraph("Sensor Overview", sectionFont));
        document.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(5);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{2, 2, 1.5f, 1.5f, 2});

        // Header
        addTableHeader(table, "Name", "Type", "Status", "Location", "Last Reading");

        // Data rows
        for (Sensor sensor : sensors) {
            table.addCell(createCell(sensor.getName(), normalFont));
            table.addCell(createCell(sensor.getType().name(), normalFont));
            table.addCell(createCell(sensor.getStatus().name(), normalFont));
            table.addCell(createCell(formatLocation(sensor.getLocationLat(), sensor.getLocationLng()), normalFont));
            table.addCell(createCell(formatDateTime(sensor.getLastReadingAt()), normalFont));
        }

        document.add(table);
        document.add(new Paragraph(" "));

        // Statistics
        if (Boolean.TRUE.equals(request.getIncludeStatistics())) {
            addSensorStatistics(document, sensors, request);
        }
    }

    private void addDataAnalysisContent(Document document, Report report, ReportRequest request) throws DocumentException {
        Font sectionFont = new Font(Font.HELVETICA, 14, Font.BOLD);
        Font normalFont = new Font(Font.HELVETICA, 10, Font.NORMAL);

        document.add(new Paragraph("Data Analysis", sectionFont));
        document.add(new Paragraph(" "));

        if (request.getSensorId() == null) {
            document.add(new Paragraph("No sensor specified for data analysis.", normalFont));
            return;
        }

        // Get aggregated data
        List<DataAggregation> aggregations = new ArrayList<>();
        if (report.getPeriodStart() != null && report.getPeriodEnd() != null) {
            aggregations = aggregationRepository.findByTimeRange(
                    request.getSensorId(),
                    request.getMetric(),
                    PeriodType.DAILY,
                    report.getPeriodStart(),
                    report.getPeriodEnd());
        }

        if (aggregations.isEmpty()) {
            document.add(new Paragraph("No aggregated data available for the specified period.", normalFont));
            return;
        }

        // Create statistics table
        PdfPTable statsTable = new PdfPTable(2);
        statsTable.setWidthPercentage(50);
        statsTable.setHorizontalAlignment(Element.ALIGN_LEFT);

        DataAggregation latest = aggregations.get(0);
        addStatsRow(statsTable, "Average", formatDecimal(latest.getAvgValue()));
        addStatsRow(statsTable, "Minimum", formatDecimal(latest.getMinValue()));
        addStatsRow(statsTable, "Maximum", formatDecimal(latest.getMaxValue()));
        addStatsRow(statsTable, "Std Deviation", formatDecimal(latest.getStdDeviation()));
        addStatsRow(statsTable, "Sample Count", String.valueOf(latest.getSampleCount()));

        document.add(statsTable);
        document.add(new Paragraph(" "));

        // Data table
        if (Boolean.TRUE.equals(request.getIncludeRawData())) {
            addRawDataTable(document, request);
        }
    }

    private void addAlertSummaryContent(Document document, Report report, ReportRequest request) throws DocumentException {
        Font sectionFont = new Font(Font.HELVETICA, 14, Font.BOLD);
        Font normalFont = new Font(Font.HELVETICA, 10, Font.NORMAL);

        document.add(new Paragraph("Alert Summary", sectionFont));
        document.add(new Paragraph(" "));

        // Get alerts
        List<Alert> alerts;
        if (request.getSensorId() != null && report.getPeriodStart() != null && report.getPeriodEnd() != null) {
            alerts = alertRepository.findBySensorIdAndTriggeredAtBetweenOrderByTriggeredAtDesc(
                    request.getSensorId(), report.getPeriodStart(), report.getPeriodEnd());
        } else if (report.getPeriodStart() != null && report.getPeriodEnd() != null) {
            alerts = alertRepository.findByTimeRange(report.getPeriodStart(), report.getPeriodEnd());
        } else {
            Page<Alert> alertPage = alertRepository.findAllByOrderByTriggeredAtDesc(PageRequest.of(0, 100));
            alerts = alertPage.getContent();
        }

        // Summary statistics
        Map<AlertSeverity, Long> countBySeverity = alerts.stream()
                .collect(Collectors.groupingBy(Alert::getSeverity, Collectors.counting()));

        PdfPTable summaryTable = new PdfPTable(2);
        summaryTable.setWidthPercentage(40);
        summaryTable.setHorizontalAlignment(Element.ALIGN_LEFT);

        addStatsRow(summaryTable, "Total Alerts", String.valueOf(alerts.size()));
        addStatsRow(summaryTable, "Critical", String.valueOf(countBySeverity.getOrDefault(AlertSeverity.CRITICAL, 0L)));
        addStatsRow(summaryTable, "High", String.valueOf(countBySeverity.getOrDefault(AlertSeverity.HIGH, 0L)));
        addStatsRow(summaryTable, "Medium", String.valueOf(countBySeverity.getOrDefault(AlertSeverity.MEDIUM, 0L)));
        addStatsRow(summaryTable, "Low", String.valueOf(countBySeverity.getOrDefault(AlertSeverity.LOW, 0L)));

        document.add(summaryTable);
        document.add(new Paragraph(" "));

        // Alert details table
        if (!alerts.isEmpty()) {
            document.add(new Paragraph("Alert Details", sectionFont));
            document.add(new Paragraph(" "));

            PdfPTable alertTable = new PdfPTable(5);
            alertTable.setWidthPercentage(100);
            alertTable.setWidths(new float[]{2, 1, 1, 2, 2});

            addTableHeader(alertTable, "Triggered", "Severity", "Status", "Sensor", "Message");

            for (Alert alert : alerts.subList(0, Math.min(alerts.size(), 50))) {
                alertTable.addCell(createCell(formatDateTime(alert.getTriggeredAt()), normalFont));
                alertTable.addCell(createCell(alert.getSeverity().name(), normalFont));
                alertTable.addCell(createCell(alert.getStatus().name(), normalFont));
                alertTable.addCell(createCell(alert.getSensor() != null ? alert.getSensor().getName() : "N/A", normalFont));
                alertTable.addCell(createCell(truncate(alert.getMessage(), 50), normalFont));
            }

            document.add(alertTable);
        }
    }

    private void addGenericContent(Document document, Report report, ReportRequest request) throws DocumentException {
        Font normalFont = new Font(Font.HELVETICA, 10, Font.NORMAL);
        document.add(new Paragraph("Report generated successfully.", normalFont));
        document.add(new Paragraph(" "));
        document.add(new Paragraph("Report Type: " + report.getReportType().getDisplayName(), normalFont));
        document.add(new Paragraph("Format: " + report.getFormat().name(), normalFont));
    }

    private void addPdfFooter(Document document, Report report) throws DocumentException {
        Font footerFont = new Font(Font.HELVETICA, 8, Font.ITALIC, Color.GRAY);

        document.add(new Paragraph(" "));
        LineSeparator line = new LineSeparator();
        document.add(new Chunk(line));

        String footer = String.format("Generated: %s | By: %s | Environmental Monitoring System",
                LocalDateTime.now().format(DATE_FORMATTER),
                report.getCreatedBy() != null ? report.getCreatedBy() : "System");

        Paragraph footerPara = new Paragraph(footer, footerFont);
        footerPara.setAlignment(Element.ALIGN_CENTER);
        document.add(footerPara);
    }

    // PDF Helper methods
    private void addTableHeader(PdfPTable table, String... headers) {
        Font headerFont = new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE);
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
            cell.setBackgroundColor(new Color(0, 102, 153));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setPadding(5);
            table.addCell(cell);
        }
    }

    private PdfPCell createCell(String content, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(content != null ? content : "", font));
        cell.setPadding(4);
        return cell;
    }

    private void addStatsRow(PdfPTable table, String label, String value) {
        Font labelFont = new Font(Font.HELVETICA, 10, Font.BOLD);
        Font valueFont = new Font(Font.HELVETICA, 10, Font.NORMAL);
        table.addCell(createCell(label, labelFont));
        table.addCell(createCell(value, valueFont));
    }

    private void addSensorStatistics(Document document, List<Sensor> sensors, ReportRequest request) throws DocumentException {
        Font sectionFont = new Font(Font.HELVETICA, 14, Font.BOLD);

        document.add(new Paragraph("Sensor Statistics", sectionFont));
        document.add(new Paragraph(" "));

        PdfPTable statsTable = new PdfPTable(2);
        statsTable.setWidthPercentage(50);
        statsTable.setHorizontalAlignment(Element.ALIGN_LEFT);

        long activeCount = sensors.stream().filter(s -> s.getStatus() == SensorStatus.ACTIVE).count();
        long inactiveCount = sensors.stream().filter(s -> s.getStatus() == SensorStatus.INACTIVE).count();
        long maintenanceCount = sensors.stream().filter(s -> s.getStatus() == SensorStatus.MAINTENANCE).count();

        addStatsRow(statsTable, "Total Sensors", String.valueOf(sensors.size()));
        addStatsRow(statsTable, "Active", String.valueOf(activeCount));
        addStatsRow(statsTable, "Inactive", String.valueOf(inactiveCount));
        addStatsRow(statsTable, "Maintenance", String.valueOf(maintenanceCount));

        document.add(statsTable);
    }

    private void addRawDataTable(Document document, ReportRequest request) throws DocumentException {
        Font sectionFont = new Font(Font.HELVETICA, 14, Font.BOLD);
        Font normalFont = new Font(Font.HELVETICA, 9, Font.NORMAL);

        document.add(new Paragraph("Raw Data", sectionFont));
        document.add(new Paragraph(" "));

        // Get sensor data
        Page<SensorData> dataPage = sensorDataRepository.findBySensorIdOrderByRecordedAtDesc(
                request.getSensorId(), PageRequest.of(0, Math.min(request.getMaxDataPoints(), 100)));

        if (dataPage.isEmpty()) {
            document.add(new Paragraph("No data available.", normalFont));
            return;
        }

        PdfPTable dataTable = new PdfPTable(4);
        dataTable.setWidthPercentage(100);

        addTableHeader(dataTable, "Timestamp", "Metric", "Value", "Unit");

        for (SensorData data : dataPage.getContent()) {
            dataTable.addCell(createCell(formatDateTime(data.getRecordedAt()), normalFont));
            dataTable.addCell(createCell(data.getMetricType(), normalFont));
            dataTable.addCell(createCell(formatDecimal(data.getValue()), normalFont));
            dataTable.addCell(createCell(data.getUnit(), normalFont));
        }

        document.add(dataTable);
    }

    /**
     * Generate CSV report
     */
    private long generateCsvReport(Report report, ReportRequest request, Path filePath) throws Exception {
        try (Writer writer = new FileWriter(filePath.toFile());
             CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT.builder()
                     .setHeader(getCsvHeaders(report.getReportType()))
                     .build())) {

            switch (report.getReportType()) {
                case SENSOR_SUMMARY:
                    writeSensorSummaryCsv(csvPrinter, request);
                    break;
                case DATA_ANALYSIS:
                    writeDataAnalysisCsv(csvPrinter, report, request);
                    break;
                case ALERT_SUMMARY:
                    writeAlertSummaryCsv(csvPrinter, report, request);
                    break;
                default:
                    writeGenericCsv(csvPrinter, report);
            }
        }

        return Files.size(filePath);
    }

    private String[] getCsvHeaders(ReportType reportType) {
        return switch (reportType) {
            case SENSOR_SUMMARY -> new String[]{"ID", "Name", "Type", "Status", "Location Lat", "Location Lng", "Last Reading"};
            case DATA_ANALYSIS -> new String[]{"Timestamp", "Sensor", "Metric", "Value", "Unit", "Quality Score"};
            case ALERT_SUMMARY -> new String[]{"ID", "Triggered At", "Severity", "Status", "Sensor", "Message", "Actual Value", "Threshold"};
            default -> new String[]{"Field", "Value"};
        };
    }

    private void writeSensorSummaryCsv(CSVPrinter csvPrinter, ReportRequest request) throws IOException {
        List<Sensor> sensors = sensorRepository.findAll();

        for (Sensor sensor : sensors) {
            csvPrinter.printRecord(
                    sensor.getId(),
                    sensor.getName(),
                    sensor.getType().name(),
                    sensor.getStatus().name(),
                    sensor.getLocationLat(),
                    sensor.getLocationLng(),
                    formatDateTime(sensor.getLastReadingAt())
            );
        }
    }

    private void writeDataAnalysisCsv(CSVPrinter csvPrinter, Report report, ReportRequest request) throws IOException {
        if (request.getSensorId() == null) {
            return;
        }

        Page<SensorData> dataPage = sensorDataRepository.findBySensorIdAndTimeRange(
                request.getSensorId(),
                report.getPeriodStart(),
                report.getPeriodEnd(),
                PageRequest.of(0, request.getMaxDataPoints())
        );

        Sensor sensor = sensorRepository.findById(request.getSensorId()).orElse(null);
        String sensorName = sensor != null ? sensor.getName() : "Unknown";

        for (SensorData data : dataPage.getContent()) {
            csvPrinter.printRecord(
                    formatDateTime(data.getRecordedAt()),
                    sensorName,
                    data.getMetricType(),
                    data.getValue(),
                    data.getUnit(),
                    data.getQualityScore()
            );
        }
    }

    private void writeAlertSummaryCsv(CSVPrinter csvPrinter, Report report, ReportRequest request) throws IOException {
        List<Alert> alerts;
        if (report.getPeriodStart() != null && report.getPeriodEnd() != null) {
            alerts = alertRepository.findByTimeRange(report.getPeriodStart(), report.getPeriodEnd());
        } else {
            Page<Alert> alertPage = alertRepository.findAllByOrderByTriggeredAtDesc(PageRequest.of(0, 1000));
            alerts = alertPage.getContent();
        }

        for (Alert alert : alerts) {
            csvPrinter.printRecord(
                    alert.getId(),
                    formatDateTime(alert.getTriggeredAt()),
                    alert.getSeverity().name(),
                    alert.getStatus().name(),
                    alert.getSensor() != null ? alert.getSensor().getName() : "N/A",
                    alert.getMessage(),
                    alert.getActualValue(),
                    alert.getThresholdValue()
            );
        }
    }

    private void writeGenericCsv(CSVPrinter csvPrinter, Report report) throws IOException {
        csvPrinter.printRecord("Report Name", report.getName());
        csvPrinter.printRecord("Report Type", report.getReportType().getDisplayName());
        csvPrinter.printRecord("Generated At", formatDateTime(LocalDateTime.now()));
    }

    /**
     * Generate JSON report
     */
    private long generateJsonReport(Report report, ReportRequest request, Path filePath) throws Exception {
        Map<String, Object> reportData = new HashMap<>();
        reportData.put("name", report.getName());
        reportData.put("type", report.getReportType().name());
        reportData.put("generatedAt", LocalDateTime.now().toString());
        reportData.put("periodStart", report.getPeriodStart() != null ? report.getPeriodStart().toString() : null);
        reportData.put("periodEnd", report.getPeriodEnd() != null ? report.getPeriodEnd().toString() : null);

        // Add data based on report type
        switch (report.getReportType()) {
            case SENSOR_SUMMARY:
                reportData.put("sensors", getSensorSummaryData(request));
                break;
            case ALERT_SUMMARY:
                reportData.put("alerts", getAlertSummaryData(report, request));
                break;
            default:
                reportData.put("message", "Report generated successfully");
        }

        // Write JSON using Jackson
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        mapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        mapper.writerWithDefaultPrettyPrinter().writeValue(filePath.toFile(), reportData);

        return Files.size(filePath);
    }

    private List<Map<String, Object>> getSensorSummaryData(ReportRequest request) {
        List<Sensor> sensors = sensorRepository.findAll();
        return sensors.stream().map(s -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", s.getId());
            map.put("name", s.getName());
            map.put("type", s.getType().name());
            map.put("status", s.getStatus().name());
            map.put("locationLat", s.getLocationLat());
            map.put("locationLng", s.getLocationLng());
            return map;
        }).collect(Collectors.toList());
    }

    private List<Map<String, Object>> getAlertSummaryData(Report report, ReportRequest request) {
        List<Alert> alerts;
        if (report.getPeriodStart() != null && report.getPeriodEnd() != null) {
            alerts = alertRepository.findByTimeRange(report.getPeriodStart(), report.getPeriodEnd());
        } else {
            Page<Alert> alertPage = alertRepository.findAllByOrderByTriggeredAtDesc(PageRequest.of(0, 1000));
            alerts = alertPage.getContent();
        }

        return alerts.stream().map(a -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", a.getId());
            map.put("triggeredAt", a.getTriggeredAt().toString());
            map.put("severity", a.getSeverity().name());
            map.put("status", a.getStatus().name());
            map.put("message", a.getMessage());
            return map;
        }).collect(Collectors.toList());
    }

    // ==========================================
    // Query Methods
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<ReportResponse> getReports(ReportStatus status, ReportType reportType,
                                                   String createdBy, Long sensorId, Pageable pageable) {
        Page<Report> page = reportRepository.findWithFilters(status, reportType, createdBy, sensorId, pageable);
        return PageResponse.of(page.map(ReportResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public ReportResponse getReportById(Long id) {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report", "id", id));
        return ReportResponse.fromEntity(report);
    }

    @Transactional(readOnly = true)
    public byte[] downloadReport(Long id) throws IOException {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report", "id", id));

        if (!report.isDownloadable()) {
            throw new BadRequestException("Report is not available for download");
        }

        Path filePath = Paths.get(report.getFilePath());
        if (!Files.exists(filePath)) {
            throw new ResourceNotFoundException("Report file", "path", report.getFilePath());
        }

        report.incrementDownloadCount();
        reportRepository.save(report);

        return Files.readAllBytes(filePath);
    }

    public void deleteReport(Long id) {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Report", "id", id));

        // Delete file if exists
        if (report.getFilePath() != null) {
            try {
                Files.deleteIfExists(Paths.get(report.getFilePath()));
            } catch (IOException e) {
                logger.warn("Failed to delete report file: {}", report.getFilePath());
            }
        }

        reportRepository.delete(report);
    }

    // ==========================================
    // Maintenance Methods
    // ==========================================

    @Scheduled(cron = "0 0 3 * * *") // Run at 3 AM daily
    public void cleanupExpiredReports() {
        logger.info("Starting expired reports cleanup");

        // Mark expired reports
        int marked = reportRepository.markExpiredReports(LocalDateTime.now());
        logger.info("Marked {} reports as expired", marked);

        // Delete expired report files
        List<Report> expiredReports = reportRepository.findExpiredReports(LocalDateTime.now());
        for (Report report : expiredReports) {
            if (report.getFilePath() != null) {
                try {
                    Files.deleteIfExists(Paths.get(report.getFilePath()));
                } catch (IOException e) {
                    logger.warn("Failed to delete expired report file: {}", report.getFilePath());
                }
            }
        }

        logger.info("Cleanup complete");
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getReportStats() {
        Map<String, Object> stats = new HashMap<>();

        stats.put("total", reportRepository.count());
        stats.put("storageUsed", formatFileSize(reportRepository.getTotalStorageUsed()));

        Map<String, Long> statusCounts = new HashMap<>();
        for (Object[] row : reportRepository.getReportCountsByStatus()) {
            statusCounts.put(((ReportStatus) row[0]).name(), (Long) row[1]);
        }
        stats.put("byStatus", statusCounts);

        Map<String, Long> typeCounts = new HashMap<>();
        for (Object[] row : reportRepository.getReportCountsByType()) {
            typeCounts.put(((ReportType) row[0]).name(), (Long) row[1]);
        }
        stats.put("byType", typeCounts);

        return stats;
    }

    // ==========================================
    // Helper Methods
    // ==========================================

    private String generateFileName(Report report) {
        String timestamp = LocalDateTime.now().format(FILE_DATE_FORMATTER);
        String safeName = report.getName().replaceAll("[^a-zA-Z0-9]", "_");
        return String.format("%s_%s_%s%s", safeName, report.getReportType().name(), timestamp, report.getFormat().getExtension());
    }

    private String serializeParameters(ReportRequest request) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            mapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
            return mapper.writeValueAsString(request);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DATE_FORMATTER) : "N/A";
    }

    private String formatDecimal(BigDecimal value) {
        return value != null ? value.setScale(2, RoundingMode.HALF_UP).toString() : "N/A";
    }

    private String formatLocation(BigDecimal lat, BigDecimal lng) {
        if (lat == null || lng == null) return "N/A";
        return String.format("%.4f, %.4f", lat.doubleValue(), lng.doubleValue());
    }

    private String formatFileSize(Long bytes) {
        if (bytes == null || bytes == 0) return "0 B";
        String[] units = {"B", "KB", "MB", "GB"};
        int unitIndex = 0;
        double size = bytes;
        while (size >= 1024 && unitIndex < units.length - 1) {
            size /= 1024;
            unitIndex++;
        }
        return String.format("%.1f %s", size, units[unitIndex]);
    }

    private String truncate(String str, int maxLength) {
        if (str == null) return "";
        return str.length() > maxLength ? str.substring(0, maxLength) + "..." : str;
    }
}
