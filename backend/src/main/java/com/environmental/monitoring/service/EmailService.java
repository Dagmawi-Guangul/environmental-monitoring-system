package com.environmental.monitoring.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.File;

@Service
public class EmailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@environmental-monitoring.local}")
    private String fromEmail;

    @Value("${app.email.enabled:false}")
    private boolean emailEnabled;

    @Async
    public void sendEmail(String to, String subject, String body) {
        if (!emailEnabled || mailSender == null) {
            System.out.println("Email disabled - would send to: " + to + ", subject: " + subject);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email", e);
        }
    }

    @Async
    public void sendEmailWithAttachment(String to, String subject, String body, File attachment) {
        if (!emailEnabled || mailSender == null) {
            System.out.println("Email disabled - would send to: " + to + " with attachment: " + attachment.getName());
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true);
            helper.addAttachment(attachment.getName(), attachment);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email with attachment", e);
        }
    }

    public void sendReportEmail(String to, String reportName, File reportFile) {
        String subject = "Environmental Monitoring Report: " + reportName;
        String body = "<html><body>" +
                "<h2>Environmental Monitoring System</h2>" +
                "<p>Please find attached your scheduled report: <strong>" + reportName + "</strong></p>" +
                "<p>This is an automated message from the Environmental Monitoring System.</p>" +
                "</body></html>";
        sendEmailWithAttachment(to, subject, body, reportFile);
    }

    public void sendAlertNotification(String to, String alertMessage, String severity) {
        String subject = "[" + severity + "] Environmental Monitoring Alert";
        String body = "<html><body>" +
                "<h2 style='color: " + getSeverityColor(severity) + "'>Alert Notification</h2>" +
                "<p>" + alertMessage + "</p>" +
                "<p><a href='http://localhost:5000/#alerts'>View in Dashboard</a></p>" +
                "</body></html>";
        sendEmail(to, subject, body);
    }

    private String getSeverityColor(String severity) {
        switch (severity.toUpperCase()) {
            case "CRITICAL": return "#dc3545";
            case "HIGH": return "#fd7e14";
            case "MEDIUM": return "#ffc107";
            default: return "#28a745";
        }
    }

    public boolean isEmailEnabled() {
        return emailEnabled && mailSender != null;
    }
}
