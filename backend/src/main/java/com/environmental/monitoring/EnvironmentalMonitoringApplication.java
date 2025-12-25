package com.environmental.monitoring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Main application class for Environmental Monitoring System
 *
 * This application provides real-time environmental monitoring capabilities
 * with sensor data management, alerting, and visualization features.
 *
 * @author Environmental Monitoring Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableCaching
@EnableScheduling
@EnableAsync
public class EnvironmentalMonitoringApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnvironmentalMonitoringApplication.class, args);
    }
}
