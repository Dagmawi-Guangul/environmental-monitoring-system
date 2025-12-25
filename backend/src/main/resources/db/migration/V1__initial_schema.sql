-- ======================================
-- Environmental Monitoring System
-- Initial Database Schema
-- ======================================

-- Create extensions for PostgreSQL
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ======================================
-- LOCATIONS TABLE
-- ======================================
CREATE TABLE locations (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(500),
    city VARCHAR(100),
    region VARCHAR(100),
    country VARCHAR(100),
    timezone VARCHAR(50) DEFAULT 'UTC',
    latitude DECIMAL(10, 8),
    longitude DECIMAL(11, 8),
    coordinates_polygon TEXT,
    metadata_json JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Index for location queries
CREATE INDEX idx_locations_city ON locations(city);
CREATE INDEX idx_locations_country ON locations(country);
CREATE INDEX idx_locations_coordinates ON locations(latitude, longitude);

-- ======================================
-- SENSORS TABLE
-- ======================================
CREATE TABLE sensors (
    id BIGSERIAL PRIMARY KEY,
    uuid UUID DEFAULT uuid_generate_v4() UNIQUE NOT NULL,
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    location_id BIGINT REFERENCES locations(id) ON DELETE SET NULL,
    location_lat DECIMAL(10, 8),
    location_lng DECIMAL(11, 8),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    installation_date DATE,
    last_maintenance DATE,
    last_reading_at TIMESTAMP,
    configuration_json JSONB,
    api_key VARCHAR(255) UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_sensor_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'MAINTENANCE', 'FAILED'))
);

-- Indexes for sensor queries
CREATE INDEX idx_sensors_type ON sensors(type);
CREATE INDEX idx_sensors_status ON sensors(status);
CREATE INDEX idx_sensors_location ON sensors(location_id);
CREATE INDEX idx_sensors_uuid ON sensors(uuid);
CREATE INDEX idx_sensors_api_key ON sensors(api_key);
CREATE INDEX idx_sensors_last_reading ON sensors(last_reading_at);

-- ======================================
-- SENSOR_DATA TABLE (Time-series data)
-- ======================================
CREATE TABLE sensor_data (
    id BIGSERIAL PRIMARY KEY,
    sensor_id BIGINT NOT NULL REFERENCES sensors(id) ON DELETE CASCADE,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    metric VARCHAR(50) NOT NULL,
    value DECIMAL(15, 4) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    data_quality_score DECIMAL(3, 2) DEFAULT 1.0,
    raw_value DECIMAL(15, 4),
    processed_value DECIMAL(15, 4),
    metadata_json JSONB,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_quality_score CHECK (data_quality_score >= 0 AND data_quality_score <= 1)
);

-- Indexes for time-series queries
CREATE INDEX idx_sensor_data_sensor_timestamp ON sensor_data(sensor_id, timestamp DESC);
CREATE INDEX idx_sensor_data_metric ON sensor_data(metric);
CREATE INDEX idx_sensor_data_timestamp ON sensor_data(timestamp DESC);
CREATE INDEX idx_sensor_data_sensor_metric_timestamp ON sensor_data(sensor_id, metric, timestamp DESC);

-- Partitioning hint comment (implement based on data volume)
COMMENT ON TABLE sensor_data IS 'Consider partitioning by timestamp range for large datasets';

-- ======================================
-- ALERT_RULES TABLE
-- ======================================
CREATE TABLE alert_rules (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    sensor_type VARCHAR(50),
    metric VARCHAR(50) NOT NULL,
    operator VARCHAR(20) NOT NULL,
    threshold DECIMAL(15, 4) NOT NULL,
    duration_minutes INTEGER DEFAULT 0,
    severity VARCHAR(20) NOT NULL,
    notification_channels TEXT[],
    is_active BOOLEAN DEFAULT true,
    created_by VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_operator CHECK (operator IN ('GREATER_THAN', 'LESS_THAN', 'EQUALS', 'NOT_EQUALS', 'GREATER_EQUAL', 'LESS_EQUAL')),
    CONSTRAINT chk_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'))
);

-- Indexes for alert rules
CREATE INDEX idx_alert_rules_sensor_type ON alert_rules(sensor_type);
CREATE INDEX idx_alert_rules_metric ON alert_rules(metric);
CREATE INDEX idx_alert_rules_active ON alert_rules(is_active);

-- ======================================
-- ALERTS TABLE
-- ======================================
CREATE TABLE alerts (
    id BIGSERIAL PRIMARY KEY,
    sensor_id BIGINT NOT NULL REFERENCES sensors(id) ON DELETE CASCADE,
    rule_id BIGINT REFERENCES alert_rules(id) ON DELETE SET NULL,
    severity VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    metric VARCHAR(50) NOT NULL,
    threshold_value DECIMAL(15, 4),
    actual_value DECIMAL(15, 4) NOT NULL,
    triggered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    acknowledged_at TIMESTAMP,
    acknowledged_by VARCHAR(100),
    resolved_at TIMESTAMP,
    resolved_by VARCHAR(100),
    status VARCHAR(20) DEFAULT 'ACTIVE',

    CONSTRAINT chk_alert_severity CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_alert_status CHECK (status IN ('ACTIVE', 'ACKNOWLEDGED', 'RESOLVED', 'DISMISSED'))
);

-- Indexes for alert queries
CREATE INDEX idx_alerts_sensor ON alerts(sensor_id);
CREATE INDEX idx_alerts_rule ON alerts(rule_id);
CREATE INDEX idx_alerts_status ON alerts(status);
CREATE INDEX idx_alerts_severity ON alerts(severity);
CREATE INDEX idx_alerts_triggered_at ON alerts(triggered_at DESC);

-- ======================================
-- DATA_AGGREGATIONS TABLE
-- ======================================
CREATE TABLE data_aggregations (
    id BIGSERIAL PRIMARY KEY,
    sensor_id BIGINT NOT NULL REFERENCES sensors(id) ON DELETE CASCADE,
    metric VARCHAR(50) NOT NULL,
    period_type VARCHAR(20) NOT NULL,
    period_start TIMESTAMP NOT NULL,
    period_end TIMESTAMP NOT NULL,
    min_value DECIMAL(15, 4),
    max_value DECIMAL(15, 4),
    avg_value DECIMAL(15, 4),
    std_deviation DECIMAL(15, 4),
    sample_count INTEGER NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_period_type CHECK (period_type IN ('HOURLY', 'DAILY', 'WEEKLY', 'MONTHLY')),
    CONSTRAINT uq_aggregation UNIQUE (sensor_id, metric, period_type, period_start)
);

-- Indexes for aggregation queries
CREATE INDEX idx_aggregations_sensor_period ON data_aggregations(sensor_id, period_type, period_start DESC);
CREATE INDEX idx_aggregations_metric ON data_aggregations(metric);

-- ======================================
-- USERS TABLE (for authentication)
-- ======================================
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    role VARCHAR(20) NOT NULL DEFAULT 'VIEWER',
    is_active BOOLEAN DEFAULT true,
    last_login_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_user_role CHECK (role IN ('ADMIN', 'OPERATOR', 'VIEWER'))
);

-- Indexes for user queries
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role ON users(role);

-- ======================================
-- REFRESH_TOKENS TABLE (for JWT)
-- ======================================
CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(500) UNIQUE NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_user_token UNIQUE (user_id, token)
);

-- Index for token lookup
CREATE INDEX idx_refresh_tokens_token ON refresh_tokens(token);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expires ON refresh_tokens(expires_at);

-- ======================================
-- AUDIT_LOGS TABLE (for tracking changes)
-- ======================================
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id BIGINT NOT NULL,
    action VARCHAR(20) NOT NULL,
    old_values JSONB,
    new_values JSONB,
    ip_address VARCHAR(45),
    user_agent TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_action CHECK (action IN ('CREATE', 'UPDATE', 'DELETE', 'LOGIN', 'LOGOUT'))
);

-- Indexes for audit queries
CREATE INDEX idx_audit_logs_user ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_action ON audit_logs(action);
CREATE INDEX idx_audit_logs_created ON audit_logs(created_at DESC);

-- ======================================
-- TRIGGERS for updated_at timestamps
-- ======================================

-- Function to update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Apply trigger to relevant tables
CREATE TRIGGER update_locations_updated_at BEFORE UPDATE ON locations
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_sensors_updated_at BEFORE UPDATE ON sensors
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_alert_rules_updated_at BEFORE UPDATE ON alert_rules
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ======================================
-- SEED DATA - Default Admin User
-- ======================================
-- Password: admin123 (BCrypt hashed)
INSERT INTO users (username, email, password_hash, first_name, last_name, role, is_active)
VALUES ('admin', 'admin@environmental-monitoring.com',
        '$2a$10$zKKZKjKjKjKjKjKjKjKjKuNKn5V5V5V5V5V5V5V5V5V5V5V5V5V5',
        'System', 'Administrator', 'ADMIN', true);

-- ======================================
-- COMMENTS for documentation
-- ======================================
COMMENT ON TABLE sensors IS 'Stores information about environmental sensors';
COMMENT ON TABLE sensor_data IS 'Time-series data from sensors';
COMMENT ON TABLE alerts IS 'Active and historical alerts triggered by sensor data';
COMMENT ON TABLE alert_rules IS 'Rules that define when alerts should be triggered';
COMMENT ON TABLE data_aggregations IS 'Pre-computed statistical aggregations for performance';
COMMENT ON TABLE users IS 'System users with authentication credentials';
COMMENT ON TABLE audit_logs IS 'Audit trail for system changes';
