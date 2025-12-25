# Environmental Monitoring System - API Examples

This document provides practical examples for using the Environmental Monitoring System API.

## Table of Contents

1. [Authentication](#authentication)
2. [Sensors](#sensors)
3. [Sensor Data](#sensor-data)
4. [Alerts](#alerts)
5. [Alert Rules](#alert-rules)
6. [Data Aggregations](#data-aggregations)
7. [Reports](#reports)
8. [Anomalies](#anomalies)
9. [Correlations](#correlations)
10. [WebSocket](#websocket)

---

## Base URL

```
http://localhost:8080/api/v1
```

## Authentication

All endpoints except `/auth/*` require a JWT token in the Authorization header:

```
Authorization: Bearer <token>
```

### Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "usernameOrEmail": "admin",
    "password": "admin123"
  }'
```

**Response:**
```json
{
  "accessToken": "eyJhbGciOiJIUzM4NCJ9...",
  "refreshToken": "eyJhbGciOiJIUzM4NCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 86400000,
  "user": {
    "id": 1,
    "username": "admin",
    "email": "admin@example.com",
    "firstName": "Admin",
    "lastName": "User",
    "role": "ADMIN"
  }
}
```

### Register New User

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "newuser",
    "email": "newuser@example.com",
    "password": "SecurePass123",
    "firstName": "New",
    "lastName": "User"
  }'
```

### Refresh Token

```bash
curl -X POST http://localhost:8080/api/v1/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{
    "refreshToken": "eyJhbGciOiJIUzM4NCJ9..."
  }'
```

### Get Current User

```bash
curl -X GET http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer $TOKEN"
```

### Logout

```bash
curl -X POST http://localhost:8080/api/v1/auth/logout \
  -H "Authorization: Bearer $TOKEN"
```

---

## Sensors

### Create Sensor

```bash
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "name": "Air Quality Monitor - Downtown",
    "type": "AIR_QUALITY",
    "status": "ACTIVE",
    "locationLat": 40.7128,
    "locationLng": -74.0060,
    "description": "Monitors PM2.5, PM10, and O3 levels",
    "manufacturer": "EnviroSense",
    "model": "AQM-2000",
    "firmwareVersion": "v2.1.0",
    "installationDate": "2024-01-15"
  }'
```

**Response:**
```json
{
  "id": 1,
  "uuid": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Air Quality Monitor - Downtown",
  "type": "AIR_QUALITY",
  "status": "ACTIVE",
  "location": null,
  "locationLat": 40.7128,
  "locationLng": -74.0060,
  "description": "Monitors PM2.5, PM10, and O3 levels",
  "lastReadingAt": null,
  "createdAt": "2024-12-17T10:30:00",
  "updatedAt": "2024-12-17T10:30:00"
}
```

### List All Sensors

```bash
# Basic list
curl -X GET "http://localhost:8080/api/v1/sensors" \
  -H "Authorization: Bearer $TOKEN"

# With pagination
curl -X GET "http://localhost:8080/api/v1/sensors?page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"

# Filter by status
curl -X GET "http://localhost:8080/api/v1/sensors?status=ACTIVE" \
  -H "Authorization: Bearer $TOKEN"

# Filter by type
curl -X GET "http://localhost:8080/api/v1/sensors?type=AIR_QUALITY" \
  -H "Authorization: Bearer $TOKEN"
```

### Get Sensor by ID

```bash
curl -X GET http://localhost:8080/api/v1/sensors/1 \
  -H "Authorization: Bearer $TOKEN"
```

### Get Sensor by UUID

```bash
curl -X GET http://localhost:8080/api/v1/sensors/uuid/550e8400-e29b-41d4-a716-446655440000 \
  -H "Authorization: Bearer $TOKEN"
```

### Update Sensor

```bash
curl -X PUT http://localhost:8080/api/v1/sensors/1 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "name": "Air Quality Monitor - Downtown (Updated)",
    "type": "AIR_QUALITY",
    "status": "ACTIVE",
    "locationLat": 40.7128,
    "locationLng": -74.0060,
    "description": "Updated description"
  }'
```

### Update Sensor Status

```bash
curl -X PATCH "http://localhost:8080/api/v1/sensors/1/status?status=MAINTENANCE" \
  -H "Authorization: Bearer $TOKEN"
```

### Delete Sensor

```bash
curl -X DELETE http://localhost:8080/api/v1/sensors/1 \
  -H "Authorization: Bearer $TOKEN"
```

### Get Sensors for Map

```bash
curl -X GET http://localhost:8080/api/v1/sensors/map \
  -H "Authorization: Bearer $TOKEN"
```

### Get Sensors in Geographic Bounds

```bash
curl -X GET "http://localhost:8080/api/v1/sensors/bounds?minLat=40.0&maxLat=41.0&minLng=-75.0&maxLng=-73.0" \
  -H "Authorization: Bearer $TOKEN"
```

### Get Sensor Statistics

```bash
curl -X GET http://localhost:8080/api/v1/sensors/stats \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "totalSensors": 25,
  "activeSensors": 20,
  "inactiveSensors": 3,
  "maintenanceSensors": 2,
  "failedSensors": 0,
  "byType": {
    "AIR_QUALITY": 10,
    "WEATHER": 8,
    "WATER_QUALITY": 7
  }
}
```

---

## Sensor Data

### Submit Single Reading

```bash
curl -X POST http://localhost:8080/api/v1/sensors/1/data \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "metric": "temperature",
    "value": 23.5,
    "unit": "celsius",
    "timestamp": "2024-12-17T10:30:00",
    "qualityScore": 0.95
  }'
```

### Submit Batch Readings

```bash
curl -X POST http://localhost:8080/api/v1/sensors/1/data/batch \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "readings": [
      {
        "metric": "temperature",
        "value": 23.5,
        "unit": "celsius",
        "timestamp": "2024-12-17T10:30:00"
      },
      {
        "metric": "humidity",
        "value": 65.2,
        "unit": "percent",
        "timestamp": "2024-12-17T10:30:00"
      },
      {
        "metric": "pm25",
        "value": 12.3,
        "unit": "ug/m3",
        "timestamp": "2024-12-17T10:30:00"
      }
    ]
  }'
```

### Get Historical Data

```bash
# Basic query
curl -X GET "http://localhost:8080/api/v1/sensors/1/data?page=0&size=100" \
  -H "Authorization: Bearer $TOKEN"

# With date range
curl -X GET "http://localhost:8080/api/v1/sensors/1/data?startTime=2024-12-01T00:00:00&endTime=2024-12-17T23:59:59" \
  -H "Authorization: Bearer $TOKEN"

# Filter by metric
curl -X GET "http://localhost:8080/api/v1/sensors/1/data?metric=temperature" \
  -H "Authorization: Bearer $TOKEN"
```

### Get Latest Reading

```bash
curl -X GET http://localhost:8080/api/v1/sensors/1/data/latest \
  -H "Authorization: Bearer $TOKEN"
```

### Get Latest Reading by Metric

```bash
curl -X GET http://localhost:8080/api/v1/sensors/1/data/latest/temperature \
  -H "Authorization: Bearer $TOKEN"
```

### Get All Latest Readings

```bash
curl -X GET http://localhost:8080/api/v1/sensors/1/data/latest-all \
  -H "Authorization: Bearer $TOKEN"
```

### Get Available Metrics

```bash
curl -X GET http://localhost:8080/api/v1/sensors/1/metrics \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
["temperature", "humidity", "pm25", "pm10", "o3"]
```

### Get Statistics

```bash
curl -X GET "http://localhost:8080/api/v1/sensors/1/data/stats?metric=temperature&startTime=2024-12-01T00:00:00&endTime=2024-12-17T23:59:59" \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "count": 1440,
  "min": 18.2,
  "max": 28.7,
  "avg": 23.4,
  "sum": 33696.0,
  "stdDev": 2.8
}
```

---

## Alerts

### Get All Alerts

```bash
# All alerts
curl -X GET http://localhost:8080/api/v1/alerts \
  -H "Authorization: Bearer $TOKEN"

# Filter by status
curl -X GET "http://localhost:8080/api/v1/alerts?status=ACTIVE" \
  -H "Authorization: Bearer $TOKEN"

# Filter by severity
curl -X GET "http://localhost:8080/api/v1/alerts?severity=CRITICAL" \
  -H "Authorization: Bearer $TOKEN"
```

### Get Active Alerts

```bash
curl -X GET http://localhost:8080/api/v1/alerts/active \
  -H "Authorization: Bearer $TOKEN"
```

### Get Alerts by Sensor

```bash
curl -X GET http://localhost:8080/api/v1/alerts/sensor/1 \
  -H "Authorization: Bearer $TOKEN"
```

### Acknowledge Alert

```bash
curl -X PATCH http://localhost:8080/api/v1/alerts/1/acknowledge \
  -H "Authorization: Bearer $TOKEN"
```

### Resolve Alert

```bash
curl -X PATCH http://localhost:8080/api/v1/alerts/1/resolve \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "resolutionNotes": "Issue resolved by recalibrating sensor"
  }'
```

### Get Alert Statistics

```bash
curl -X GET http://localhost:8080/api/v1/alerts/stats \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "total": 45,
  "active": 5,
  "acknowledged": 12,
  "resolved": 28,
  "bySeverity": {
    "CRITICAL": 3,
    "HIGH": 10,
    "MEDIUM": 20,
    "LOW": 12
  }
}
```

---

## Alert Rules

### Create Alert Rule

```bash
curl -X POST http://localhost:8080/api/v1/alerts/rules \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "name": "High Temperature Warning",
    "sensorId": 1,
    "metricType": "temperature",
    "comparisonOperator": "GREATER_THAN",
    "thresholdValue": 35.0,
    "severity": "HIGH",
    "cooldownMinutes": 15,
    "enabled": true,
    "description": "Alert when temperature exceeds 35 degrees"
  }'
```

### List Alert Rules

```bash
curl -X GET http://localhost:8080/api/v1/alerts/rules \
  -H "Authorization: Bearer $TOKEN"
```

### Get Alert Rule by ID

```bash
curl -X GET http://localhost:8080/api/v1/alerts/rules/1 \
  -H "Authorization: Bearer $TOKEN"
```

### Update Alert Rule

```bash
curl -X PUT http://localhost:8080/api/v1/alerts/rules/1 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "name": "High Temperature Warning (Updated)",
    "sensorId": 1,
    "metricType": "temperature",
    "comparisonOperator": "GREATER_THAN",
    "thresholdValue": 38.0,
    "severity": "CRITICAL",
    "cooldownMinutes": 10,
    "enabled": true
  }'
```

### Toggle Alert Rule

```bash
curl -X PATCH http://localhost:8080/api/v1/alerts/rules/1/toggle \
  -H "Authorization: Bearer $TOKEN"
```

### Delete Alert Rule

```bash
curl -X DELETE http://localhost:8080/api/v1/alerts/rules/1 \
  -H "Authorization: Bearer $TOKEN"
```

---

## Data Aggregations

### Get Aggregations by Sensor

```bash
curl -X GET "http://localhost:8080/api/v1/aggregations/sensor/1?periodType=DAILY&page=0&size=30" \
  -H "Authorization: Bearer $TOKEN"
```

### Get Aggregations by Time Range

```bash
curl -X GET "http://localhost:8080/api/v1/aggregations/sensor/1/range?periodType=HOURLY&startTime=2024-12-01T00:00:00&endTime=2024-12-17T23:59:59" \
  -H "Authorization: Bearer $TOKEN"
```

### Get Latest Aggregations

```bash
curl -X GET "http://localhost:8080/api/v1/aggregations/sensor/1/latest?periodType=DAILY&metric=temperature" \
  -H "Authorization: Bearer $TOKEN"
```

### Get Summary with Moving Averages

```bash
curl -X GET "http://localhost:8080/api/v1/aggregations/sensor/1/summary?metric=temperature&periodType=DAILY" \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "sensorId": 1,
  "metric": "temperature",
  "periodType": "DAILY",
  "latestAggregation": {
    "periodStart": "2024-12-17T00:00:00",
    "periodEnd": "2024-12-17T23:59:59",
    "minValue": 18.2,
    "maxValue": 28.7,
    "avgValue": 23.4,
    "stdDeviation": 2.8,
    "sampleCount": 1440
  },
  "movingAverages": {
    "sma5": 23.1,
    "sma10": 22.8,
    "sma20": 22.5,
    "ema5": 23.2,
    "ema10": 22.9
  },
  "trend": "STABLE"
}
```

### Trigger Manual Aggregation

```bash
curl -X POST "http://localhost:8080/api/v1/aggregations/trigger?sensorId=1&periodType=HOURLY" \
  -H "Authorization: Bearer $TOKEN"
```

### Compare Multiple Sensors

```bash
curl -X GET "http://localhost:8080/api/v1/aggregations/compare?sensorIds=1,2,3&metric=temperature&periodType=DAILY" \
  -H "Authorization: Bearer $TOKEN"
```

---

## Reports

### Generate Report

```bash
curl -X POST http://localhost:8080/api/v1/reports \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "name": "Weekly Air Quality Report",
    "reportType": "SENSOR_SUMMARY",
    "format": "PDF",
    "sensorId": 1,
    "periodStart": "2024-12-10T00:00:00",
    "periodEnd": "2024-12-17T23:59:59",
    "includeStatistics": true,
    "includeCharts": true,
    "includeAlerts": true
  }'
```

### Generate Quick Report

```bash
curl -X POST "http://localhost:8080/api/v1/reports/quick/SENSOR_SUMMARY?format=PDF" \
  -H "Authorization: Bearer $TOKEN"
```

### List Reports

```bash
# All reports
curl -X GET http://localhost:8080/api/v1/reports \
  -H "Authorization: Bearer $TOKEN"

# Filter by status
curl -X GET "http://localhost:8080/api/v1/reports?status=COMPLETED" \
  -H "Authorization: Bearer $TOKEN"
```

### Get My Reports

```bash
curl -X GET http://localhost:8080/api/v1/reports/my \
  -H "Authorization: Bearer $TOKEN"
```

### Get Report by ID

```bash
curl -X GET http://localhost:8080/api/v1/reports/1 \
  -H "Authorization: Bearer $TOKEN"
```

### Download Report

```bash
curl -X GET http://localhost:8080/api/v1/reports/1/download \
  -H "Authorization: Bearer $TOKEN" \
  -o report.pdf
```

### Delete Report

```bash
curl -X DELETE http://localhost:8080/api/v1/reports/1 \
  -H "Authorization: Bearer $TOKEN"
```

### Get Report Types

```bash
curl -X GET http://localhost:8080/api/v1/reports/types \
  -H "Authorization: Bearer $TOKEN"
```

### Get Report Formats

```bash
curl -X GET http://localhost:8080/api/v1/reports/formats \
  -H "Authorization: Bearer $TOKEN"
```

---

## Anomalies

### Get All Anomalies

```bash
curl -X GET http://localhost:8080/api/v1/anomalies \
  -H "Authorization: Bearer $TOKEN"
```

### Get Anomalies by Sensor

```bash
curl -X GET http://localhost:8080/api/v1/anomalies/sensor/1 \
  -H "Authorization: Bearer $TOKEN"
```

### Acknowledge Anomaly

```bash
curl -X PUT http://localhost:8080/api/v1/anomalies/1/acknowledge \
  -H "Authorization: Bearer $TOKEN"
```

### Get Anomaly Statistics

```bash
curl -X GET http://localhost:8080/api/v1/anomalies/stats \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "total24h": 15,
  "byType": {
    "SPIKE": 3,
    "DROP": 2,
    "OUTLIER_HIGH": 5,
    "OUTLIER_LOW": 3,
    "FLATLINE": 2
  }
}
```

---

## Correlations

### Calculate Correlation Matrix

```bash
curl -X GET "http://localhost:8080/api/v1/correlations?sensorIds=1,2,3&metric=temperature&startTime=2024-12-01T00:00:00&endTime=2024-12-17T23:59:59" \
  -H "Authorization: Bearer $TOKEN"
```

**Response:**
```json
{
  "sensorIds": [1, 2, 3],
  "metric": "temperature",
  "correlationMatrix": [
    [1.0, 0.85, 0.72],
    [0.85, 1.0, 0.68],
    [0.72, 0.68, 1.0]
  ],
  "sampleCount": 1440
}
```

---

## WebSocket

### Connect to WebSocket

```javascript
// Using SockJS and STOMP
const socket = new SockJS('http://localhost:8080/ws');
const stompClient = Stomp.over(socket);

stompClient.connect({}, function(frame) {
    console.log('Connected: ' + frame);

    // Subscribe to sensor data
    stompClient.subscribe('/topic/sensor-data', function(message) {
        const data = JSON.parse(message.body);
        console.log('Received:', data);
    });

    // Subscribe to alerts
    stompClient.subscribe('/topic/alerts', function(message) {
        const alert = JSON.parse(message.body);
        console.log('Alert:', alert);
    });

    // Subscribe to specific sensor
    stompClient.subscribe('/topic/sensor/1', function(message) {
        const data = JSON.parse(message.body);
        console.log('Sensor 1 data:', data);
    });
});
```

### Available Topics

| Topic | Description |
|-------|-------------|
| `/topic/sensor-data` | All sensor data updates |
| `/topic/sensor/{id}` | Specific sensor updates |
| `/topic/location/{id}` | Location-specific updates |
| `/topic/metric/{type}` | Metric-specific updates |
| `/topic/alerts` | Alert notifications |
| `/topic/anomalies` | Anomaly detections |
| `/topic/sensor-status` | Sensor status changes |

### Send Data via WebSocket

```javascript
stompClient.send('/app/sensor-data', {}, JSON.stringify({
    sensorId: 1,
    metric: 'temperature',
    value: 23.5,
    unit: 'celsius',
    timestamp: new Date().toISOString()
}));
```

---

## Error Responses

All endpoints return consistent error responses:

```json
{
  "timestamp": "2024-12-17T10:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/sensors",
  "details": [
    "name: must not be blank",
    "type: must not be null"
  ]
}
```

### Common HTTP Status Codes

| Code | Meaning |
|------|---------|
| 200 | Success |
| 201 | Created |
| 204 | No Content |
| 400 | Bad Request |
| 401 | Unauthorized |
| 403 | Forbidden |
| 404 | Not Found |
| 409 | Conflict |
| 500 | Server Error |

---

## Rate Limiting

API requests are rate limited:

| Endpoint | Limit |
|----------|-------|
| `/auth/login` | 5 req/min |
| `/sensors/*/data` | 100 req/min |
| `/reports` | 10 req/hour |
| Other endpoints | 1000 req/min |

Exceeded limits return `429 Too Many Requests`.

---

*Last Updated: December 2024*
