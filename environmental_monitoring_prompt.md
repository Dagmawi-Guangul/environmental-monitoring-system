# Environmental Monitoring System - Complete Project Development Prompt

## Project Overview
Build a production-ready, scalable web application for real-time environmental monitoring that collects, processes, stores, and visualizes environmental data from multiple sensor sources. The system should demonstrate enterprise-level full-stack development skills with robust API design, database optimization, and responsive user interface.

## Core Requirements

### 1. System Architecture
Design and implement a three-tier architecture with:
- **Backend**: Java-based RESTful API server using Spring Boot framework
- **Database**: Relational database (PostgreSQL/MySQL) with optimized schema for time-series data
- **Frontend**: Responsive single-page application using HTML5, CSS3, and modern JavaScript (ES6+)
- **Communication**: JSON-based REST API with proper HTTP status codes and error handling

### 2. Environmental Data Types to Monitor
Implement support for the following sensor data:
- **Air Quality**: PM2.5, PM10, CO2, NO2, O3 levels
- **Weather Conditions**: Temperature, humidity, atmospheric pressure, wind speed/direction
- **Water Quality**: pH levels, dissolved oxygen, turbidity, temperature
- **Soil Conditions**: Moisture content, pH, temperature, nutrient levels
- **Noise Levels**: Decibel measurements with frequency analysis
- **UV Index and Solar Radiation**

### 3. Backend Requirements (Java)

#### Core Technologies:
- Spring Boot 3.x with Spring Web, Spring Data JPA, Spring Security
- Maven or Gradle for dependency management
- Java 17+ with modern features (records, pattern matching)
- WebSocket support for real-time data streaming

#### Specific Implementation Tasks:
1. **Data Ingestion Service**
   - Create REST endpoints for sensor data submission (POST /api/v1/sensors/data)
   - Implement batch processing for bulk sensor updates
   - Add data validation and sanitization layers
   - Support multiple data formats (JSON, CSV import)

2. **Data Processing Pipeline**
   - Implement moving averages and trend calculations
   - Create alert system for threshold violations
   - Add anomaly detection using statistical methods
   - Schedule periodic data aggregation jobs (hourly, daily, monthly)

3. **API Endpoints to Implement**
   ```
   POST   /api/v1/sensors                 - Register new sensor
   GET    /api/v1/sensors                 - List all sensors with pagination
   GET    /api/v1/sensors/{id}           - Get sensor details
   PUT    /api/v1/sensors/{id}           - Update sensor configuration
   DELETE /api/v1/sensors/{id}           - Remove sensor
   
   POST   /api/v1/data                   - Submit sensor reading
   GET    /api/v1/data/realtime          - WebSocket endpoint for live data
   GET    /api/v1/data/historical        - Query historical data with filters
   GET    /api/v1/data/aggregate         - Get aggregated statistics
   
   GET    /api/v1/alerts                 - Get active alerts
   POST   /api/v1/alerts/rules           - Create alert rule
   GET    /api/v1/reports/generate       - Generate environmental report
   ```

4. **Security Requirements**
   - Implement JWT-based authentication
   - Add rate limiting for API endpoints
   - Create role-based access control (Admin, Operator, Viewer)
   - Implement API key authentication for sensor devices

### 4. Database Design (SQL)

#### Required Tables:
```sql
-- Core tables structure
sensors (
    id, uuid, name, type, location_lat, location_lng, 
    status, installation_date, last_maintenance, 
    configuration_json, created_at, updated_at
)

sensor_data (
    id, sensor_id, timestamp, value, unit, 
    data_quality_score, raw_value, processed_value,
    created_at
)

locations (
    id, name, address, city, region, country,
    timezone, coordinates_polygon, metadata_json
)

alerts (
    id, sensor_id, rule_id, severity, message,
    threshold_value, actual_value, triggered_at,
    acknowledged_at, resolved_at
)

alert_rules (
    id, name, sensor_type, metric, operator,
    threshold, duration_minutes, severity,
    notification_channels, is_active
)

data_aggregations (
    id, sensor_id, period_type, period_start,
    min_value, max_value, avg_value, std_deviation,
    sample_count, created_at
)
```

#### Performance Optimizations:
- Implement time-series partitioning for sensor_data table
- Create appropriate indexes for common query patterns
- Add database connection pooling
- Implement caching strategy using Redis

### 5. Frontend Requirements (HTML/JavaScript)

#### Core Features:
1. **Real-time Dashboard**
   - Live data visualization with auto-refresh
   - Interactive charts using Chart.js or D3.js
   - Color-coded status indicators for sensor health
   - Animated transitions for data updates

2. **Interactive Map View**
   - Display sensor locations on map (Leaflet or Google Maps)
   - Click sensors for detailed popup information
   - Heat map overlay for data visualization
   - Clustering for dense sensor areas

3. **Data Visualization Components**
   - Time-series line charts with zoom/pan capabilities
   - Gauge charts for current readings
   - Historical comparison graphs
   - Statistical distribution histograms
   - Correlation matrix for multiple parameters

4. **User Interface Elements**
   - Responsive grid layout (mobile-first design)
   - Dark/light theme toggle
   - Export functionality (PDF, CSV, PNG)
   - Advanced filtering and search capabilities
   - Customizable dashboard widgets

#### JavaScript Implementation:
```javascript
// Example structure for frontend modules
modules = {
    DataService: "Handles API communication and caching",
    ChartManager: "Manages all chart instances and updates",
    WebSocketClient: "Maintains real-time connection",
    MapController: "Handles map interactions and overlays",
    NotificationSystem: "Manages alerts and user notifications",
    StateManager: "Centralized application state management"
}
```

### 6. JSON API Communication

#### Request/Response Formats:
```json
// Sensor data submission
{
    "sensorId": "uuid-here",
    "timestamp": "2024-01-15T14:30:00Z",
    "readings": [
        {
            "metric": "temperature",
            "value": 23.5,
            "unit": "celsius"
        },
        {
            "metric": "humidity",
            "value": 65,
            "unit": "percent"
        }
    ],
    "metadata": {
        "battery": 87,
        "signalStrength": -45
    }
}

// Aggregated data response
{
    "period": "2024-01-15",
    "sensorId": "uuid-here",
    "statistics": {
        "temperature": {
            "min": 18.2,
            "max": 26.8,
            "avg": 22.4,
            "samples": 288
        }
    },
    "alerts": []
}
```

### 7. Advanced Features to Implement

1. **Machine Learning Integration**
   - Predictive maintenance for sensors
   - Anomaly detection in environmental patterns
   - Forecast generation for next 24-48 hours

2. **Reporting System**
   - Automated daily/weekly/monthly reports
   - Custom report builder with drag-and-drop
   - Compliance reporting templates
   - Email scheduling for reports

3. **Mobile Responsiveness**
   - Progressive Web App (PWA) capabilities
   - Offline data viewing with service workers
   - Push notifications for critical alerts

4. **Data Export/Import**
   - Bulk data export in multiple formats
   - Historical data import wizard
   - API documentation with Swagger/OpenAPI
   - Webhook support for third-party integrations

### 8. Development Milestones

#### Phase 1: Foundation (Weeks 1-2)
- Set up project structure and development environment
- Initialize Spring Boot backend with basic configuration
- Create database schema and migration scripts
- Implement basic CRUD operations for sensors
- Build simple HTML frontend with basic styling

#### Phase 2: Core Functionality (Weeks 3-4)
- Implement data ingestion endpoints
- Add real-time WebSocket communication
- Create main dashboard with basic charts
- Implement authentication and authorization
- Add data validation and error handling

#### Phase 3: Advanced Features (Weeks 5-6)
- Build interactive map visualization
- Implement alert system with notifications
- Add data aggregation and statistics
- Create reporting functionality
- Optimize database queries and add caching

#### Phase 4: Polish & Deployment (Week 7-8)
- Comprehensive testing (unit, integration, e2e)
- Performance optimization and load testing
- Documentation and API reference
- Docker containerization
- CI/CD pipeline setup
- Production deployment configuration

### 9. Testing Requirements

1. **Backend Testing**
   - Unit tests for all service methods (80% coverage minimum)
   - Integration tests for API endpoints
   - Database transaction testing
   - Load testing for 1000+ concurrent connections
   - Security penetration testing

2. **Frontend Testing**
   - Component testing for UI elements
   - End-to-end testing with Selenium/Cypress
   - Cross-browser compatibility testing
   - Mobile responsiveness testing
   - Performance testing (Lighthouse scores > 90)

### 10. Deployment & DevOps

1. **Containerization**
   - Dockerize all components
   - Docker Compose for local development
   - Kubernetes manifests for production

2. **Monitoring & Logging**
   - Application metrics with Prometheus
   - Centralized logging with ELK stack
   - Health check endpoints
   - Performance monitoring dashboards

3. **Scalability Considerations**
   - Horizontal scaling for API servers
   - Database read replicas
   - CDN for static assets
   - Message queue for async processing

### 11. Documentation Requirements

1. **Technical Documentation**
   - API documentation with request/response examples
   - Database schema documentation
   - Architecture diagrams and flow charts
   - Deployment and configuration guides

2. **User Documentation**
   - User manual for dashboard features
   - Administrator guide for system configuration
   - Troubleshooting guide
   - Video tutorials for common tasks

### 12. Success Criteria

The project will be considered complete when:
- ✅ System handles 100+ sensors simultaneously
- ✅ Real-time updates occur within 2 seconds
- ✅ Historical data queries return within 500ms
- ✅ 99.9% uptime over 30-day period
- ✅ Mobile-responsive design works on all major devices
- ✅ All CRUD operations function correctly
- ✅ Alert system triggers within 10 seconds of threshold breach
- ✅ System passes security audit
- ✅ Documentation covers all major features
- ✅ Code coverage exceeds 80%

### 13. Technology Stack Summary

**Backend:**
- Java 17+, Spring Boot 3.x, Spring Security, Spring Data JPA
- PostgreSQL/MySQL, Redis, H2 (for testing)
- Maven/Gradle, JUnit 5, Mockito
- WebSocket, JWT, BCrypt

**Frontend:**
- HTML5, CSS3 (with CSS Grid/Flexbox)
- JavaScript ES6+, Fetch API, WebSocket API
- Chart.js/D3.js, Leaflet/Google Maps
- Bootstrap 5 or Tailwind CSS
- Service Workers for PWA

**DevOps:**
- Docker, Kubernetes, Jenkins/GitHub Actions
- Prometheus, Grafana, ELK Stack
- Nginx, Let's Encrypt
- AWS/GCP/Azure deployment

### 14. Sample Implementation Snippet

```java
// Example Spring Boot Controller
@RestController
@RequestMapping("/api/v1/data")
public class SensorDataController {
    
    @PostMapping
    public ResponseEntity<DataResponse> submitSensorData(
            @Valid @RequestBody SensorDataRequest request) {
        // Validate and process sensor data
        DataResponse response = sensorService.processSensorData(request);
        
        // Trigger real-time update via WebSocket
        webSocketService.broadcastUpdate(response);
        
        // Check for alert conditions
        alertService.evaluateThresholds(response);
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/historical")
    public ResponseEntity<Page<SensorData>> getHistoricalData(
            @RequestParam String sensorId,
            @RequestParam @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = ISO.DATE_TIME) LocalDateTime to,
            Pageable pageable) {
        
        return ResponseEntity.ok(
            sensorService.getHistoricalData(sensorId, from, to, pageable)
        );
    }
}
```

## Final Notes

This Environmental Monitoring System project will demonstrate:
- Full-stack development expertise
- System design and architecture skills
- Database optimization capabilities
- Real-time data processing knowledge
- Security best practices implementation
- Modern web development techniques
- DevOps and deployment proficiency

Focus on creating a production-ready system that could be deployed in real-world scenarios for environmental agencies, smart cities, or industrial monitoring applications. The modular design should allow for easy extension with new sensor types and data visualization methods.

Remember to commit code frequently, write comprehensive tests, and maintain clear documentation throughout the development process. This project should serve as a strong portfolio piece demonstrating enterprise-level software engineering capabilities.