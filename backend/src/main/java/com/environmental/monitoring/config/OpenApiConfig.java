package com.environmental.monitoring.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private String serverPort;

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(apiInfo())
                .externalDocs(externalDocumentation())
                .servers(servers())
                .tags(tags())
                .components(securityComponents())
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }

    private Info apiInfo() {
        return new Info()
                .title("Environmental Monitoring System API")
                .version("1.0.0")
                .description("""
                        # Environmental Monitoring System REST API

                        A comprehensive REST API for managing environmental sensors, collecting real-time data,
                        monitoring environmental conditions, and handling alerts.

                        ## Features
                        - **Sensor Management**: CRUD operations for sensors with geolocation support
                        - **Data Collection**: Real-time and batch sensor data ingestion
                        - **Alerts & Rules**: Automated alert triggering based on configurable rules
                        - **Data Aggregation**: Hourly, daily, weekly, and monthly data aggregations
                        - **Reports**: PDF, CSV, and JSON report generation
                        - **Analytics**: Statistical analysis and correlation calculations
                        - **WebSocket**: Real-time data streaming via STOMP over WebSocket

                        ## Authentication
                        All endpoints except `/api/v1/auth/login` and `/api/v1/auth/register` require JWT authentication.
                        Include the access token in the `Authorization` header:
                        ```
                        Authorization: Bearer <access_token>
                        ```

                        ## Rate Limiting
                        API endpoints are rate-limited to prevent abuse. Default limits:
                        - 100 requests per minute for authenticated users
                        - 20 requests per minute for unauthenticated endpoints

                        ## Error Responses
                        All errors follow a consistent format:
                        ```json
                        {
                            "status": 400,
                            "error": "Bad Request",
                            "message": "Descriptive error message",
                            "timestamp": "2024-01-15T10:30:00Z",
                            "path": "/api/v1/sensors"
                        }
                        ```
                        """)
                .contact(new Contact()
                        .name("Environmental Monitoring Team")
                        .email("support@environmental-monitoring.com")
                        .url("https://github.com/environmental-monitoring"))
                .license(new License()
                        .name("MIT License")
                        .url("https://opensource.org/licenses/MIT"));
    }

    private ExternalDocumentation externalDocumentation() {
        return new ExternalDocumentation()
                .description("Environmental Monitoring System Documentation")
                .url("https://github.com/environmental-monitoring/docs");
    }

    private List<Server> servers() {
        return Arrays.asList(
                new Server()
                        .url("http://localhost:" + serverPort)
                        .description("Local Development Server"),
                new Server()
                        .url("https://api.environmental-monitoring.com")
                        .description("Production Server")
        );
    }

    private List<Tag> tags() {
        return Arrays.asList(
                new Tag()
                        .name("Authentication")
                        .description("User authentication and authorization endpoints"),
                new Tag()
                        .name("Sensors")
                        .description("Sensor management - create, read, update, delete sensors"),
                new Tag()
                        .name("Sensor Data")
                        .description("Sensor data ingestion and retrieval"),
                new Tag()
                        .name("Alerts")
                        .description("Alert management and alert rules configuration"),
                new Tag()
                        .name("Aggregations")
                        .description("Data aggregation and statistical analysis"),
                new Tag()
                        .name("Reports")
                        .description("Report generation and management"),
                new Tag()
                        .name("Anomalies")
                        .description("Anomaly detection and analysis"),
                new Tag()
                        .name("Correlation")
                        .description("Correlation analysis between sensors")
        );
    }

    private Components securityComponents() {
        return new Components()
                .addSecuritySchemes(SECURITY_SCHEME_NAME,
                        new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT Authentication. Obtain token from `/api/v1/auth/login`"));
    }
}
