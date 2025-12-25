package com.environmental.monitoring.service;

import com.environmental.monitoring.model.*;
import com.environmental.monitoring.repository.ReportRepository;
import com.environmental.monitoring.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ScheduledReportService {

    @Autowired
    private ReportService reportService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Generate daily summary reports - runs at 6 AM every day
     */
    @Scheduled(cron = "0 0 6 * * *")
    @Transactional
    public void generateDailySummaryReports() {
        System.out.println("Generating daily summary reports...");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime yesterday = now.minusDays(1);

        // Create daily sensor summary report
        try {
            Report report = new Report();
            report.setName("Daily Sensor Summary - " + now.toLocalDate());
            report.setReportType(ReportType.SENSOR_SUMMARY);
            report.setFormat(ReportFormat.PDF);
            report.setStatus(ReportStatus.PENDING);
            report.setPeriodStart(yesterday);
            report.setPeriodEnd(now);
            report.setCreatedBy("SYSTEM");
            report = reportRepository.save(report);

            reportService.generateReportAsync(report.getId());

            // Email to admin users after generation
            scheduleReportEmail(report.getId(), "admin");
        } catch (Exception e) {
            System.err.println("Failed to generate daily summary: " + e.getMessage());
        }
    }

    /**
     * Generate weekly reports - runs at 7 AM every Monday
     */
    @Scheduled(cron = "0 0 7 * * MON")
    @Transactional
    public void generateWeeklyReports() {
        System.out.println("Generating weekly reports...");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lastWeek = now.minusWeeks(1);

        try {
            // Weekly data analysis report
            Report report = new Report();
            report.setName("Weekly Data Analysis - Week " + (now.getDayOfYear() / 7));
            report.setReportType(ReportType.DATA_ANALYSIS);
            report.setFormat(ReportFormat.PDF);
            report.setStatus(ReportStatus.PENDING);
            report.setPeriodStart(lastWeek);
            report.setPeriodEnd(now);
            report.setCreatedBy("SYSTEM");
            report = reportRepository.save(report);

            reportService.generateReportAsync(report.getId());
            scheduleReportEmail(report.getId(), "admin");

            // Weekly alert summary
            Report alertReport = new Report();
            alertReport.setName("Weekly Alert Summary - Week " + (now.getDayOfYear() / 7));
            alertReport.setReportType(ReportType.ALERT_SUMMARY);
            alertReport.setFormat(ReportFormat.PDF);
            alertReport.setStatus(ReportStatus.PENDING);
            alertReport.setPeriodStart(lastWeek);
            alertReport.setPeriodEnd(now);
            alertReport.setCreatedBy("SYSTEM");
            alertReport = reportRepository.save(alertReport);

            reportService.generateReportAsync(alertReport.getId());
            scheduleReportEmail(alertReport.getId(), "admin");
        } catch (Exception e) {
            System.err.println("Failed to generate weekly reports: " + e.getMessage());
        }
    }

    /**
     * Generate monthly compliance reports - runs at 8 AM on the 1st of each month
     */
    @Scheduled(cron = "0 0 8 1 * *")
    @Transactional
    public void generateMonthlyReports() {
        System.out.println("Generating monthly compliance reports...");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime lastMonth = now.minusMonths(1);

        try {
            Report report = new Report();
            report.setName("Monthly Compliance Report - " + lastMonth.getMonth());
            report.setReportType(ReportType.COMPLIANCE);
            report.setFormat(ReportFormat.PDF);
            report.setStatus(ReportStatus.PENDING);
            report.setPeriodStart(lastMonth.withDayOfMonth(1));
            report.setPeriodEnd(lastMonth.withDayOfMonth(lastMonth.toLocalDate().lengthOfMonth()));
            report.setCreatedBy("SYSTEM");
            report = reportRepository.save(report);

            reportService.generateReportAsync(report.getId());
            scheduleReportEmail(report.getId(), "admin");
        } catch (Exception e) {
            System.err.println("Failed to generate monthly reports: " + e.getMessage());
        }
    }

    /**
     * Schedule email delivery for a report
     */
    private void scheduleReportEmail(Long reportId, String roleFilter) {
        // This runs async - waits for report to complete then sends
        new Thread(() -> {
            try {
                // Wait for report to complete (max 5 minutes)
                int attempts = 0;
                Report report = null;
                while (attempts < 30) {
                    Thread.sleep(10000); // Wait 10 seconds
                    report = reportRepository.findById(reportId).orElse(null);
                    if (report != null && report.getStatus() == ReportStatus.COMPLETED) {
                        break;
                    }
                    attempts++;
                }

                if (report != null && report.getStatus() == ReportStatus.COMPLETED && report.getFilePath() != null) {
                    File reportFile = new File(report.getFilePath());
                    if (reportFile.exists()) {
                        // Get admin users to email
                        List<User> admins = userRepository.findByRole(Role.ADMIN);
                        for (User admin : admins) {
                            if (admin.getEmail() != null) {
                                emailService.sendReportEmail(admin.getEmail(), report.getName(), reportFile);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("Failed to email report: " + e.getMessage());
            }
        }).start();
    }

    /**
     * Get scheduled report status
     */
    public String getScheduledReportInfo() {
        return "Scheduled Reports:\n" +
                "- Daily Summary: 6:00 AM every day\n" +
                "- Weekly Analysis: 7:00 AM every Monday\n" +
                "- Monthly Compliance: 8:00 AM on 1st of month";
    }
}
