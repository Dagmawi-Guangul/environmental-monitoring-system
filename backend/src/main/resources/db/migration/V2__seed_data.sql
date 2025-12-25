-- ======================================
-- Seed Data for Development/Testing
-- ======================================

-- Insert sample locations
INSERT INTO locations (name, address, city, region, country, latitude, longitude, timezone) VALUES
('Downtown Monitoring Station', '123 Main St', 'San Francisco', 'California', 'USA', 37.7749, -122.4194, 'America/Los_Angeles'),
('Industrial Area Monitor', '456 Factory Rd', 'San Jose', 'California', 'USA', 37.3382, -121.8863, 'America/Los_Angeles'),
('Residential Zone Sensor', '789 Oak Ave', 'Oakland', 'California', 'USA', 37.8044, -122.2712, 'America/Los_Angeles'),
('Waterfront Station', '321 Bay St', 'San Francisco', 'California', 'USA', 37.8080, -122.4177, 'America/Los_Angeles'),
('Park Environmental Monitor', '555 Green Park Dr', 'Berkeley', 'California', 'USA', 37.8715, -122.2730, 'America/Los_Angeles');

-- Insert sample sensors
INSERT INTO sensors (uuid, name, type, location_id, location_lat, location_lng, status, installation_date, api_key) VALUES
(uuid_generate_v4(), 'Air Quality Sensor 001', 'AIR_QUALITY', 1, 37.7749, -122.4194, 'ACTIVE', '2024-01-15', 'AQS001-API-KEY-123456'),
(uuid_generate_v4(), 'Weather Station Alpha', 'WEATHER', 1, 37.7749, -122.4194, 'ACTIVE', '2024-01-15', 'WS001-API-KEY-789012'),
(uuid_generate_v4(), 'Water Quality Monitor 001', 'WATER_QUALITY', 4, 37.8080, -122.4177, 'ACTIVE', '2024-02-01', 'WQM001-API-KEY-345678'),
(uuid_generate_v4(), 'Soil Sensor Beta', 'SOIL', 5, 37.8715, -122.2730, 'ACTIVE', '2024-02-10', 'SS001-API-KEY-901234'),
(uuid_generate_v4(), 'Noise Monitor 001', 'NOISE', 2, 37.3382, -121.8863, 'ACTIVE', '2024-01-20', 'NM001-API-KEY-567890'),
(uuid_generate_v4(), 'UV Radiation Sensor', 'UV_RADIATION', 5, 37.8715, -122.2730, 'ACTIVE', '2024-03-01', 'UV001-API-KEY-234567'),
(uuid_generate_v4(), 'Air Quality Sensor 002', 'AIR_QUALITY', 2, 37.3382, -121.8863, 'ACTIVE', '2024-01-25', 'AQS002-API-KEY-890123'),
(uuid_generate_v4(), 'Weather Station Beta', 'WEATHER', 3, 37.8044, -122.2712, 'MAINTENANCE', '2024-01-30', 'WS002-API-KEY-456789');

-- Insert sample alert rules
INSERT INTO alert_rules (name, sensor_type, metric, operator, threshold, duration_minutes, severity, notification_channels, is_active) VALUES
('High PM2.5 Alert', 'AIR_QUALITY', 'pm25', 'GREATER_THAN', 35.0, 15, 'HIGH', ARRAY['EMAIL', 'SMS'], true),
('Low Temperature Warning', 'WEATHER', 'temperature', 'LESS_THAN', 0.0, 30, 'MEDIUM', ARRAY['EMAIL'], true),
('High Temperature Warning', 'WEATHER', 'temperature', 'GREATER_THAN', 40.0, 30, 'HIGH', ARRAY['EMAIL', 'SMS'], true),
('Critical CO2 Level', 'AIR_QUALITY', 'co2', 'GREATER_THAN', 1000.0, 10, 'CRITICAL', ARRAY['EMAIL', 'SMS', 'PUSH'], true),
('Low Water pH Alert', 'WATER_QUALITY', 'ph', 'LESS_THAN', 6.5, 20, 'MEDIUM', ARRAY['EMAIL'], true),
('High Water pH Alert', 'WATER_QUALITY', 'ph', 'GREATER_THAN', 8.5, 20, 'MEDIUM', ARRAY['EMAIL'], true),
('High Noise Level', 'NOISE', 'decibels', 'GREATER_THAN', 85.0, 5, 'HIGH', ARRAY['EMAIL', 'SMS'], true),
('Low Soil Moisture', 'SOIL', 'moisture', 'LESS_THAN', 20.0, 60, 'LOW', ARRAY['EMAIL'], true),
('Extreme UV Index', 'UV_RADIATION', 'uv_index', 'GREATER_THAN', 8.0, 0, 'HIGH', ARRAY['EMAIL', 'PUSH'], true);

-- Insert additional test users
INSERT INTO users (username, email, password_hash, first_name, last_name, role, is_active) VALUES
('operator1', 'operator@environmental-monitoring.com', '$2a$10$N.zmdr9k7uOCQqxEzxqBXe1QAJXMWRlXvJxzH3YYvZqpgEL7pQqeK', 'John', 'Operator', 'OPERATOR', true),
('viewer1', 'viewer@environmental-monitoring.com', '$2a$10$N.zmdr9k7uOCQqxEzxqBXe1QAJXMWRlXvJxzH3YYvZqpgEL7pQqeK', 'Jane', 'Viewer', 'VIEWER', true);

-- Note: All passwords are 'password123' for testing purposes
-- In production, users should set their own passwords upon first login
