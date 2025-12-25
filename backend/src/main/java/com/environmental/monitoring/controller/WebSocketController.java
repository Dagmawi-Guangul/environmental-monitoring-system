package com.environmental.monitoring.controller;

import com.environmental.monitoring.dto.SensorDataMessage;
import com.environmental.monitoring.dto.SensorDataRequest;
import com.environmental.monitoring.dto.SensorDataResponse;
import com.environmental.monitoring.service.SensorDataService;
import com.environmental.monitoring.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.stereotype.Controller;

import java.util.HashMap;
import java.util.Map;

@Controller
public class WebSocketController {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketController.class);

    private final SensorDataService sensorDataService;
    private final WebSocketService webSocketService;

    public WebSocketController(SensorDataService sensorDataService, WebSocketService webSocketService) {
        this.sensorDataService = sensorDataService;
        this.webSocketService = webSocketService;
    }

    /**
     * Handle incoming sensor data via WebSocket
     * Client sends to: /app/sensor-data
     * Response goes to: /topic/sensor-data
     */
    @MessageMapping("/sensor-data")
    @SendTo("/topic/sensor-data")
    public SensorDataMessage handleSensorData(SensorDataRequest request) {
        logger.info("Received sensor data via WebSocket for sensor ID: {}", request.getSensorId());

        try {
            SensorDataResponse response = sensorDataService.submitReading(request);

            return SensorDataMessage.builder()
                    .sensorId(response.getSensorId())
                    .sensorUuid(response.getSensorUuid() != null ? response.getSensorUuid().toString() : null)
                    .sensorName(response.getSensorName())
                    .metric(response.getMetric())
                    .value(response.getValue())
                    .unit(response.getUnit())
                    .dataQualityScore(response.getDataQualityScore())
                    .timestamp(response.getTimestamp())
                    .build();
        } catch (Exception e) {
            logger.error("Error processing sensor data via WebSocket", e);
            throw e;
        }
    }

    /**
     * Handle subscription to sensor-specific data
     * Client subscribes to: /app/subscribe/sensor/{sensorId}
     */
    @SubscribeMapping("/subscribe/sensor/{sensorId}")
    public Map<String, Object> subscribeSensor(@DestinationVariable Long sensorId) {
        logger.info("Client subscribed to sensor ID: {}", sensorId);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "subscribed");
        response.put("sensorId", sensorId);
        response.put("message", "Successfully subscribed to sensor " + sensorId);

        return response;
    }

    /**
     * Handle subscription to location-specific data
     * Client subscribes to: /app/subscribe/location/{locationId}
     */
    @SubscribeMapping("/subscribe/location/{locationId}")
    public Map<String, Object> subscribeLocation(@DestinationVariable Long locationId) {
        logger.info("Client subscribed to location ID: {}", locationId);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "subscribed");
        response.put("locationId", locationId);
        response.put("message", "Successfully subscribed to location " + locationId);

        return response;
    }

    /**
     * Handle subscription to metric-specific data
     * Client subscribes to: /app/subscribe/metric/{metricType}
     */
    @SubscribeMapping("/subscribe/metric/{metricType}")
    public Map<String, Object> subscribeMetric(@DestinationVariable String metricType) {
        logger.info("Client subscribed to metric type: {}", metricType);

        Map<String, Object> response = new HashMap<>();
        response.put("status", "subscribed");
        response.put("metricType", metricType);
        response.put("message", "Successfully subscribed to metric " + metricType);

        return response;
    }

    /**
     * Ping endpoint for connection testing
     * Client sends to: /app/ping
     * Response goes to: /topic/pong
     */
    @MessageMapping("/ping")
    @SendTo("/topic/pong")
    public Map<String, Object> ping() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "pong");
        response.put("timestamp", System.currentTimeMillis());
        return response;
    }
}
