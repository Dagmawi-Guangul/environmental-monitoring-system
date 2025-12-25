# Environmental Monitoring System - Database Schema

## Overview

The Environmental Monitoring System uses a relational database with 9 main entity tables and supporting enumerations. The schema is designed to support:

- Multi-sensor environmental monitoring
- Real-time data collection and storage
- Alert management and rule-based notifications
- Statistical data aggregation
- Report generation
- Anomaly detection
- User authentication and authorization

## Entity Relationship Diagram

```
                                    +-------------+
                                    |    users    |
                                    +-------------+
                                          |
                                          | (created_by)
                                          v
+-------------+     +-------------+     +-------------+     +-------------+
|  locations  |<----|   sensors   |---->| alert_rules |     |   reports   |
+-------------+     +-------------+     +-------------+     +-------------+
                          |                   |                   |
          +---------------+-------------------+-------------------+
          |               |                   |
          v               v                   v
    +-------------+ +-------------+     +-------------+
    | sensor_data | |   alerts    |     |  anomalies  |
    +-------------+ +-------------+     +-------------+
          |
          v
    +-------------------+
    | data_aggregations |
    +-------------------+
```

## Tables

### 1. users

Stores user account information for authentication and authorization.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| username | VARCHAR(50) | NO | Unique username (3-50 chars) |
| email | VARCHAR(100) | NO | Unique email address |
| password | VARCHAR(255) | NO | BCrypt hashed password |
| first_name | VARCHAR(50) | YES | User's first name |
| last_name | VARCHAR(50) | YES | User's last name |
| role | VARCHAR(20) | NO | User role (ADMIN, OPERATOR, VIEWER) |
| enabled | BOOLEAN | NO | Account enabled status |
| account_non_locked | BOOLEAN | NO | Account lock status |
| failed_login_attempts | INTEGER | YES | Failed login counter |
| lock_time | TIMESTAMP | YES | Account lock timestamp |
| last_login_at | TIMESTAMP | YES | Last successful login |
| created_at | TIMESTAMP | YES | Record creation time |
| updated_at | TIMESTAMP | YES | Record update time |

**Indexes:**
- `idx_users_email` (UNIQUE) - email
- `idx_users_username` (UNIQUE) - username

---

### 2. locations

Stores physical locations where sensors are deployed.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| name | VARCHAR(255) | NO | Location name |
| address | VARCHAR(500) | YES | Street address |
| city | VARCHAR(100) | YES | City name |
| region | VARCHAR(100) | YES | State/Region |
| country | VARCHAR(100) | YES | Country name |
| timezone | VARCHAR(50) | YES | Timezone (default: UTC) |
| latitude | DECIMAL(10,8) | YES | GPS latitude coordinate |
| longitude | DECIMAL(11,8) | YES | GPS longitude coordinate |
| coordinates_polygon | TEXT | YES | Geofence polygon (JSON) |
| metadata_json | JSON | YES | Additional metadata |
| created_at | TIMESTAMP | YES | Record creation time |
| updated_at | TIMESTAMP | YES | Record update time |

---

### 3. sensors

Stores sensor device information and configuration.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| uuid | UUID | NO | Unique sensor identifier |
| name | VARCHAR(255) | NO | Sensor name |
| type | VARCHAR(50) | NO | Sensor type (enum) |
| location_id | BIGINT | YES | FK to locations |
| location_lat | DECIMAL(10,8) | YES | Sensor latitude |
| location_lng | DECIMAL(11,8) | YES | Sensor longitude |
| status | VARCHAR(20) | YES | Sensor status (enum) |
| installation_date | DATE | YES | Installation date |
| last_maintenance | DATE | YES | Last maintenance date |
| last_reading_at | TIMESTAMP | YES | Last data reading time |
| configuration_json | JSON | YES | Sensor configuration |
| api_key | VARCHAR(255) | YES | Unique API key for sensor |
| created_at | TIMESTAMP | YES | Record creation time |
| updated_at | TIMESTAMP | YES | Record update time |

**Indexes:**
- UNIQUE - uuid
- UNIQUE - api_key

**Foreign Keys:**
- `location_id` -> `locations(id)`

---

### 4. sensor_data

Stores time-series sensor readings.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| sensor_id | BIGINT | NO | FK to sensors |
| recorded_at | TIMESTAMP | NO | Reading timestamp |
| metric | VARCHAR(50) | NO | Metric name (e.g., temperature) |
| sensor_value | DECIMAL(15,4) | NO | Processed reading value |
| unit | VARCHAR(20) | NO | Unit of measurement |
| data_quality_score | DECIMAL(3,2) | YES | Quality score (0.0-1.0) |
| raw_value | DECIMAL(15,4) | YES | Original raw value |
| processed_value | DECIMAL(15,4) | YES | Calibrated value |
| metadata_json | JSON | YES | Additional reading metadata |
| created_at | TIMESTAMP | YES | Record creation time |

**Indexes:**
- `idx_sensor_data_sensor_timestamp` - (sensor_id, recorded_at DESC)
- `idx_sensor_data_metric` - metric
- `idx_sensor_data_timestamp` - (recorded_at DESC)

**Foreign Keys:**
- `sensor_id` -> `sensors(id)`

---

### 5. alert_rules

Stores configurable alert conditions.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| name | VARCHAR(255) | NO | Rule name |
| description | VARCHAR(500) | YES | Rule description |
| sensor_id | BIGINT | YES | FK to sensors (optional) |
| sensor_type | VARCHAR(50) | YES | Apply to sensor type |
| metric_type | VARCHAR(50) | NO | Metric to monitor |
| comparison_operator | VARCHAR(30) | NO | Comparison operator (enum) |
| threshold_value | DECIMAL(15,6) | NO | Primary threshold |
| threshold_value_secondary | DECIMAL(15,6) | YES | Secondary threshold |
| severity | VARCHAR(20) | NO | Alert severity (enum) |
| cooldown_minutes | INTEGER | YES | Cooldown between alerts |
| consecutive_readings | INTEGER | YES | Required consecutive triggers |
| enabled | BOOLEAN | NO | Rule enabled status |
| notification_email | VARCHAR(255) | YES | Email notification address |
| notification_webhook | VARCHAR(500) | YES | Webhook URL |
| last_triggered_at | TIMESTAMP | YES | Last trigger time |
| trigger_count | INTEGER | YES | Total trigger count |
| created_by | VARCHAR(255) | YES | Creator username |
| created_at | TIMESTAMP | YES | Record creation time |
| updated_at | TIMESTAMP | YES | Record update time |

**Indexes:**
- `idx_alert_rule_sensor` - sensor_id
- `idx_alert_rule_enabled` - enabled
- `idx_alert_rule_metric` - metric_type

**Foreign Keys:**
- `sensor_id` -> `sensors(id)`

---

### 6. alerts

Stores triggered alert instances.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| sensor_id | BIGINT | NO | FK to sensors |
| alert_rule_id | BIGINT | YES | FK to alert_rules |
| message | VARCHAR(500) | NO | Alert message |
| severity | VARCHAR(20) | NO | Alert severity (enum) |
| status | VARCHAR(20) | YES | Alert status (enum) |
| metric_type | VARCHAR(50) | YES | Related metric |
| actual_value | DECIMAL(15,6) | YES | Actual sensor value |
| threshold_value | DECIMAL(15,6) | YES | Threshold that was exceeded |
| triggered_at | TIMESTAMP | NO | Alert trigger time |
| acknowledged_at | TIMESTAMP | YES | Acknowledgment time |
| acknowledged_by | VARCHAR(255) | YES | Acknowledging user |
| resolved_at | TIMESTAMP | YES | Resolution time |
| resolved_by | VARCHAR(255) | YES | Resolving user |
| resolution_notes | VARCHAR(1000) | YES | Resolution notes |
| created_at | TIMESTAMP | YES | Record creation time |
| updated_at | TIMESTAMP | YES | Record update time |

**Indexes:**
- `idx_alert_sensor` - sensor_id
- `idx_alert_status` - status
- `idx_alert_severity` - severity
- `idx_alert_triggered_at` - triggered_at

**Foreign Keys:**
- `sensor_id` -> `sensors(id)`
- `alert_rule_id` -> `alert_rules(id)`

---

### 7. data_aggregations

Stores pre-computed statistical aggregations.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| sensor_id | BIGINT | NO | FK to sensors |
| metric | VARCHAR(50) | NO | Metric name |
| period_type | VARCHAR(20) | NO | Aggregation period (enum) |
| period_start | TIMESTAMP | NO | Period start time |
| period_end | TIMESTAMP | NO | Period end time |
| min_value | DECIMAL(15,4) | YES | Minimum value |
| max_value | DECIMAL(15,4) | YES | Maximum value |
| avg_value | DECIMAL(15,4) | YES | Average value |
| std_deviation | DECIMAL(15,4) | YES | Standard deviation |
| sum_value | DECIMAL(20,4) | YES | Sum of values |
| sample_count | INTEGER | NO | Number of samples |
| first_value | DECIMAL(15,4) | YES | First value in period |
| last_value | DECIMAL(15,4) | YES | Last value in period |
| percentile_25 | DECIMAL(15,4) | YES | 25th percentile |
| percentile_50 | DECIMAL(15,4) | YES | Median (50th percentile) |
| percentile_75 | DECIMAL(15,4) | YES | 75th percentile |
| trend_slope | DECIMAL(15,8) | YES | Linear trend slope |
| unit | VARCHAR(20) | YES | Unit of measurement |
| created_at | TIMESTAMP | YES | Record creation time |

**Indexes:**
- `idx_aggregations_sensor_period` - (sensor_id, period_type, period_start DESC)
- `idx_aggregations_metric` - metric

**Constraints:**
- `uq_aggregation` (UNIQUE) - (sensor_id, metric, period_type, period_start)

**Foreign Keys:**
- `sensor_id` -> `sensors(id)`

---

### 8. anomalies

Stores detected anomalies from sensor data.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| sensor_id | BIGINT | NO | FK to sensors |
| metric | VARCHAR(255) | NO | Metric name |
| anomaly_type | VARCHAR(255) | NO | Anomaly type (enum) |
| actual_value | DOUBLE | NO | Actual observed value |
| expected_value | DOUBLE | YES | Expected/predicted value |
| lower_bound | DOUBLE | YES | Lower acceptable bound |
| upper_bound | DOUBLE | YES | Upper acceptable bound |
| z_score | DOUBLE | YES | Statistical z-score |
| deviation_percent | DOUBLE | YES | Deviation percentage |
| confidence_score | DOUBLE | YES | Detection confidence (0-1) |
| detected_at | TIMESTAMP | NO | Detection timestamp |
| data_timestamp | TIMESTAMP | NO | Original data timestamp |
| description | TEXT | YES | Anomaly description |
| is_acknowledged | BOOLEAN | YES | Acknowledgment status |
| acknowledged_by | VARCHAR(255) | YES | Acknowledging user |
| acknowledged_at | TIMESTAMP | YES | Acknowledgment time |

**Indexes:**
- `idx_anomaly_sensor` - sensor_id
- `idx_anomaly_detected` - detected_at
- `idx_anomaly_type` - anomaly_type

**Foreign Keys:**
- `sensor_id` -> `sensors(id)`

---

### 9. reports

Stores generated reports and their metadata.

| Column | Type | Nullable | Description |
|--------|------|----------|-------------|
| id | BIGINT | NO | Primary key, auto-generated |
| name | VARCHAR(200) | NO | Report name |
| description | VARCHAR(1000) | YES | Report description |
| report_type | VARCHAR(30) | NO | Report type (enum) |
| format | VARCHAR(20) | NO | Output format (enum) |
| status | VARCHAR(20) | NO | Generation status (enum) |
| sensor_id | BIGINT | YES | FK to sensors (optional) |
| period_start | TIMESTAMP | YES | Report period start |
| period_end | TIMESTAMP | YES | Report period end |
| file_path | VARCHAR(500) | YES | Generated file path |
| file_size | BIGINT | YES | File size in bytes |
| parameters | TEXT | YES | Report parameters (JSON) |
| error_message | VARCHAR(1000) | YES | Error message if failed |
| created_by | VARCHAR(100) | YES | Creator username |
| created_at | TIMESTAMP | YES | Record creation time |
| completed_at | TIMESTAMP | YES | Generation completion time |
| expires_at | TIMESTAMP | YES | Report expiration time |
| download_count | INTEGER | YES | Download counter |
| last_downloaded_at | TIMESTAMP | YES | Last download time |

**Indexes:**
- `idx_reports_user` - created_by
- `idx_reports_status` - status
- `idx_reports_type` - report_type
- `idx_reports_created` - (created_at DESC)

**Foreign Keys:**
- `sensor_id` -> `sensors(id)`

---

## Enumerations

### Role
User authorization roles.
- `ADMIN` - Full system access
- `OPERATOR` - Can manage sensors and data
- `VIEWER` - Read-only access

### SensorType
Types of environmental sensors.
- `AIR_QUALITY` - Air quality monitors
- `WEATHER` - Weather stations
- `WATER_QUALITY` - Water quality sensors
- `SOIL` - Soil monitoring sensors
- `NOISE` - Noise level sensors
- `UV` - UV radiation sensors
- `RADIATION` - Radiation detectors
- `PARTICULATE` - Particulate matter sensors
- `GAS` - Gas detection sensors
- `HUMIDITY` - Humidity sensors
- `TEMPERATURE` - Temperature sensors
- `PRESSURE` - Pressure sensors

### SensorStatus
Operational status of sensors.
- `ACTIVE` - Sensor is operational
- `INACTIVE` - Sensor is disabled
- `MAINTENANCE` - Under maintenance
- `FAILED` - Sensor has failed

### AlertSeverity
Severity levels for alerts.
- `LOW` - Informational
- `MEDIUM` - Warning level
- `HIGH` - Requires attention
- `CRITICAL` - Immediate action required

### AlertStatus
Lifecycle status of alerts.
- `ACTIVE` - Alert is active
- `ACKNOWLEDGED` - Alert acknowledged
- `RESOLVED` - Alert resolved
- `EXPIRED` - Alert expired

### ComparisonOperator
Operators for alert rule conditions.
- `GREATER_THAN` - Value > threshold
- `GREATER_THAN_OR_EQUAL` - Value >= threshold
- `LESS_THAN` - Value < threshold
- `LESS_THAN_OR_EQUAL` - Value <= threshold
- `EQUAL` - Value = threshold
- `NOT_EQUAL` - Value != threshold

### PeriodType
Time periods for data aggregation.
- `HOURLY` - Hourly aggregates
- `DAILY` - Daily aggregates
- `WEEKLY` - Weekly aggregates
- `MONTHLY` - Monthly aggregates

### AnomalyType
Types of detected anomalies.
- `SPIKE` - Sudden increase
- `DROP` - Sudden decrease
- `OUTLIER_HIGH` - High outlier value
- `OUTLIER_LOW` - Low outlier value
- `TREND_CHANGE` - Trend direction change
- `FLATLINE` - No variation (stuck sensor)
- `MISSING_DATA` - Data gaps detected

### ReportType
Types of generated reports.
- `SENSOR_SUMMARY` - Individual sensor summary
- `DATA_ANALYSIS` - Data analysis report
- `ALERT_SUMMARY` - Alert summary report
- `COMPLIANCE` - Compliance report
- `PERFORMANCE` - Performance metrics
- `CUSTOM` - Custom report

### ReportFormat
Output formats for reports.
- `PDF` - PDF document
- `CSV` - Comma-separated values
- `JSON` - JSON data
- `EXCEL` - Excel spreadsheet

### ReportStatus
Report generation status.
- `PENDING` - Queued for generation
- `GENERATING` - Currently generating
- `COMPLETED` - Successfully generated
- `FAILED` - Generation failed
- `EXPIRED` - Report expired

---

## Database Configuration

### H2 (Development/Testing)
```properties
spring.datasource.url=jdbc:h2:mem:envmonitordb
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
```

### PostgreSQL (Production)
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/environmental_monitoring
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
```

---

## Data Retention Considerations

1. **sensor_data**: High-volume table, consider partitioning by time
2. **data_aggregations**: Maintain aggregates, purge raw data per retention policy
3. **alerts**: Archive resolved alerts older than retention period
4. **reports**: Auto-expire and cleanup based on `expires_at`
5. **anomalies**: Archive acknowledged anomalies periodically

---

## Performance Recommendations

1. **Indexing**: All foreign keys and frequently queried columns are indexed
2. **Partitioning**: Consider table partitioning for `sensor_data` by month/quarter
3. **Connection Pooling**: Use HikariCP (Spring Boot default) with appropriate pool size
4. **Query Optimization**: Use projections for list queries to reduce data transfer
5. **Caching**: Enable second-level cache for read-heavy entities (Location, Sensor)
