package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.SensorDataMessage;
import com.environmental.monitoring.model.Sensor;
import com.environmental.monitoring.model.SensorData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class WebSocketService {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketService.class);

    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Broadcast sensor data to all subscribers
     * Clients subscribe to: /topic/sensor-data
     */
    public void broadcastSensorData(SensorData sensorData) {
        SensorDataMessage message = convertToMessage(sensorData);
        messagingTemplate.convertAndSend("/topic/sensor-data", message);
        logger.debug("Broadcast sensor data for sensor ID: {}", sensorData.getSensor().getId());
    }

    /**
     * Send sensor data to subscribers of a specific sensor
     * Clients subscribe to: /topic/sensor/{sensorId}
     */
    public void sendToSensor(SensorData sensorData) {
        SensorDataMessage message = convertToMessage(sensorData);
        String destination = "/topic/sensor/" + sensorData.getSensor().getId();
        messagingTemplate.convertAndSend(destination, message);
        logger.debug("Sent sensor data to {}", destination);
    }

    /**
     * Send sensor data to subscribers of a specific sensor UUID
     * Clients subscribe to: /topic/sensor/uuid/{uuid}
     */
    public void sendToSensorUuid(SensorData sensorData) {
        SensorDataMessage message = convertToMessage(sensorData);
        String destination = "/topic/sensor/uuid/" + sensorData.getSensor().getUuid().toString();
        messagingTemplate.convertAndSend(destination, message);
        logger.debug("Sent sensor data to {}", destination);
    }

    /**
     * Send sensor data to subscribers of a specific location
     * Clients subscribe to: /topic/location/{locationId}
     */
    public void sendToLocation(SensorData sensorData) {
        Sensor sensor = sensorData.getSensor();
        if (sensor.getLocation() != null) {
            SensorDataMessage message = convertToMessage(sensorData);
            String destination = "/topic/location/" + sensor.getLocation().getId();
            messagingTemplate.convertAndSend(destination, message);
            logger.debug("Sent sensor data to {}", destination);
        }
    }

    /**
     * Send sensor data to subscribers of a specific metric type
     * Clients subscribe to: /topic/metric/{metricType}
     */
    public void sendToMetric(SensorData sensorData) {
        SensorDataMessage message = convertToMessage(sensorData);
        String destination = "/topic/metric/" + sensorData.getMetric();
        messagingTemplate.convertAndSend(destination, message);
        logger.debug("Sent sensor data to {}", destination);
    }

    /**
     * Broadcast alert notification
     * Clients subscribe to: /topic/alerts
     */
    public void broadcastAlert(Object alert) {
        messagingTemplate.convertAndSend("/topic/alerts", alert);
        logger.info("Broadcast alert notification");
    }

    /**
     * Send notification to a specific user
     * Clients subscribe to: /user/queue/notifications
     */
    public void sendToUser(String userId, Object notification) {
        messagingTemplate.convertAndSendToUser(userId, "/queue/notifications", notification);
        logger.debug("Sent notification to user: {}", userId);
    }

    /**
     * Broadcast sensor status change
     * Clients subscribe to: /topic/sensor-status
     */
    public void broadcastSensorStatus(Sensor sensor) {
        SensorDataMessage message = SensorDataMessage.builder()
                .sensorId(sensor.getId())
                .sensorUuid(sensor.getUuid() != null ? sensor.getUuid().toString() : null)
                .sensorName(sensor.getName())
                .sensorStatus(sensor.getStatus() != null ? sensor.getStatus().name() : null)
                .sensorType(sensor.getType() != null ? sensor.getType().name() : null)
                .build();

        if (sensor.getLocation() != null) {
            message.setLatitude(sensor.getLocation().getLatitude());
            message.setLongitude(sensor.getLocation().getLongitude());
            message.setLocationName(sensor.getLocation().getName());
        }

        messagingTemplate.convertAndSend("/topic/sensor-status", message);
        logger.info("Broadcast sensor status change for sensor ID: {}", sensor.getId());
    }

    /**
     * Broadcast all incoming sensor data to multiple channels
     */
    public void broadcastAll(SensorData sensorData) {
        broadcastSensorData(sensorData);
        sendToSensor(sensorData);
        sendToSensorUuid(sensorData);
        sendToLocation(sensorData);
        sendToMetric(sensorData);
    }

    private SensorDataMessage convertToMessage(SensorData sensorData) {
        Sensor sensor = sensorData.getSensor();

        SensorDataMessage.Builder builder = SensorDataMessage.builder()
                .sensorId(sensor.getId())
                .sensorUuid(sensor.getUuid() != null ? sensor.getUuid().toString() : null)
                .sensorName(sensor.getName())
                .metric(sensorData.getMetric())
                .value(sensorData.getValue())
                .unit(sensorData.getUnit())
                .dataQualityScore(sensorData.getDataQualityScore())
                .timestamp(sensorData.getTimestamp())
                .sensorType(sensor.getType() != null ? sensor.getType().name() : null)
                .sensorStatus(sensor.getStatus() != null ? sensor.getStatus().name() : null);

        if (sensor.getLocation() != null) {
            builder.latitude(sensor.getLocation().getLatitude())
                   .longitude(sensor.getLocation().getLongitude())
                   .locationName(sensor.getLocation().getName());
        }

        return builder.build();
    }
}
