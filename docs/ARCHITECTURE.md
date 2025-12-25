# Environmental Monitoring System - Architecture Documentation

## System Overview

The Environmental Monitoring System is a full-stack application designed for real-time environmental data collection, analysis, and alerting. It follows a modern microservices-ready architecture with clear separation of concerns.

## High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                              PRESENTATION LAYER                              │
├─────────────────────────────────────────────────────────────────────────────┤
│  ┌────────────────────┐  ┌────────────────────┐  ┌────────────────────────┐ │
│  │   Web Dashboard    │  │   Mobile Clients   │  │    External Systems    │ │
│  │   (Vanilla JS)     │  │   (Future)         │  │    (API Consumers)     │ │
│  └─────────┬──────────┘  └─────────┬──────────┘  └───────────┬────────────┘ │
│            │                       │                          │              │
│            └───────────────────────┴──────────────────────────┘              │
│                                    │                                         │
│                          ┌─────────▼─────────┐                              │
│                          │    Nginx Proxy    │                              │
│                          └─────────┬─────────┘                              │
└────────────────────────────────────┼────────────────────────────────────────┘
                                     │
┌────────────────────────────────────┼────────────────────────────────────────┐
│                              API LAYER                                       │
├────────────────────────────────────┼────────────────────────────────────────┤
│                          ┌─────────▼─────────┐                              │
│                          │  Spring Boot API  │                              │
│                          │   (Port 8080)     │                              │
│                          └─────────┬─────────┘                              │
│                                    │                                         │
│  ┌─────────────────────────────────┼─────────────────────────────────────┐  │
│  │                          REST Endpoints                                │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌────────────┐ │  │
│  │  │ /api/v1/auth │  │/api/v1/sensor│  │/api/v1/alerts│  │/api/v1/data│ │  │
│  │  └──────────────┘  └──────────────┘  └──────────────┘  └────────────┘ │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐                 │  │
│  │  │/api/v1/report│  │/api/v1/stats │  │/api/v1/anomal│                 │  │
│  │  └──────────────┘  └──────────────┘  └──────────────┘                 │  │
│  └───────────────────────────────────────────────────────────────────────┘  │
│                                    │                                         │
│                          ┌─────────▼─────────┐                              │
│                          │ WebSocket /ws/*   │                              │
│                          │ (Real-time data)  │                              │
│                          └───────────────────┘                              │
└─────────────────────────────────────────────────────────────────────────────┘
                                     │
┌────────────────────────────────────┼────────────────────────────────────────┐
│                            SERVICE LAYER                                     │
├────────────────────────────────────┼────────────────────────────────────────┤
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────┐           │
│  │AuthService  │ │SensorService│ │AlertService │ │ReportService│           │
│  └─────────────┘ └─────────────┘ └─────────────┘ └─────────────┘           │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────┐           │
│  │SensorData   │ │DataAggregat │ │AnomalyDetect│ │Correlation  │           │
│  │Service      │ │ionService   │ │ionService   │ │Service      │           │
│  └─────────────┘ └─────────────┘ └─────────────┘ └─────────────┘           │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────────────────────┐           │
│  │EmailService │ │WebSocket    │ │ScheduledReportService      │           │
│  │             │ │Service      │ │(Async Report Generation)   │           │
│  └─────────────┘ └─────────────┘ └─────────────────────────────┘           │
└─────────────────────────────────────────────────────────────────────────────┘
                                     │
┌────────────────────────────────────┼────────────────────────────────────────┐
│                         DATA ACCESS LAYER                                    │
├────────────────────────────────────┼────────────────────────────────────────┤
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────┐           │
│  │UserRepo     │ │SensorRepo   │ │AlertRepo    │ │ReportRepo   │           │
│  └─────────────┘ └─────────────┘ └─────────────┘ └─────────────┘           │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────┐           │
│  │SensorData   │ │DataAggregat │ │AnomalyRepo  │ │LocationRepo │           │
│  │Repository   │ │ionRepo      │ │             │ │             │           │
│  └─────────────┘ └─────────────┘ └─────────────┘ └─────────────┘           │
└─────────────────────────────────────────────────────────────────────────────┘
                                     │
┌────────────────────────────────────┼────────────────────────────────────────┐
│                         PERSISTENCE LAYER                                    │
├────────────────────────────────────┼────────────────────────────────────────┤
│                          ┌─────────▼─────────┐                              │
│                          │    PostgreSQL     │                              │
│                          │    (or H2 dev)    │                              │
│                          └───────────────────┘                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

## Technology Stack

### Backend
| Component | Technology | Version |
|-----------|------------|---------|
| Framework | Spring Boot | 3.2.0 |
| Language | Java | 17 |
| Build Tool | Maven | 3.9+ |
| ORM | Spring Data JPA / Hibernate | 6.4.x |
| Security | Spring Security + JWT | 6.2.x |
| WebSocket | Spring WebSocket + STOMP | - |
| PDF Generation | OpenPDF | 1.3.30 |
| API Docs | SpringDoc OpenAPI | 2.3.0 |
| Testing | JUnit 5 + Mockito + AssertJ | - |

### Frontend
| Component | Technology |
|-----------|------------|
| Framework | Vanilla JavaScript (ES6+) |
| Charts | Chart.js |
| Maps | Leaflet.js |
| CSS | Custom CSS with Variables |
| Build | None (static files) |

### Infrastructure
| Component | Technology |
|-----------|------------|
| Container | Docker |
| Orchestration | Kubernetes |
| Web Server | Nginx |
| Database (Dev) | H2 In-Memory |
| Database (Prod) | PostgreSQL |

## Package Structure

```
com.environmental.monitoring
├── config/                 # Configuration classes
│   ├── CacheConfig.java
│   ├── CorsConfig.java
│   ├── DataInitializer.java
│   ├── JpaConfig.java
│   ├── OpenApiConfig.java
│   ├── SecurityConfig.java
│   └── WebSocketConfig.java
│
├── controller/             # REST API controllers
│   ├── AlertController.java
│   ├── AnomalyController.java
│   ├── AuthController.java
│   ├── CorrelationController.java
│   ├── DataAggregationController.java
│   ├── ReportController.java
│   ├── SensorController.java
│   ├── SensorDataController.java
│   └── WebSocketController.java
│
├── dto/                    # Data Transfer Objects
│   ├── auth/
│   │   ├── LoginRequest.java
│   │   ├── RegisterRequest.java
│   │   ├── AuthResponse.java
│   │   └── UserResponse.java
│   ├── AlertRequest.java
│   ├── AlertResponse.java
│   ├── AnomalyResponse.java
│   ├── CorrelationResult.java
│   ├── PageResponse.java
│   ├── ReportRequest.java
│   ├── ReportResponse.java
│   ├── SensorDataRequest.java
│   ├── SensorDataResponse.java
│   ├── SensorRequest.java
│   └── SensorResponse.java
│
├── exception/              # Custom exceptions
│   ├── DuplicateResourceException.java
│   ├── GlobalExceptionHandler.java
│   └── ResourceNotFoundException.java
│
├── model/                  # JPA Entity models
│   ├── Alert.java
│   ├── AlertRule.java
│   ├── Anomaly.java
│   ├── DataAggregation.java
│   ├── Location.java
│   ├── Report.java
│   ├── Sensor.java
│   ├── SensorData.java
│   ├── User.java
│   └── [Enums]
│
├── repository/             # Spring Data JPA repositories
│   ├── AlertRepository.java
│   ├── AlertRuleRepository.java
│   ├── AnomalyRepository.java
│   ├── DataAggregationRepository.java
│   ├── LocationRepository.java
│   ├── ReportRepository.java
│   ├── SensorDataRepository.java
│   ├── SensorRepository.java
│   └── UserRepository.java
│
├── security/               # Security components
│   ├── CustomUserDetailsService.java
│   ├── JwtAuthenticationFilter.java
│   └── JwtTokenProvider.java
│
├── service/                # Business logic services
│   ├── AlertService.java
│   ├── AnomalyDetectionService.java
│   ├── AuthService.java
│   ├── CorrelationService.java
│   ├── DataAggregationService.java
│   ├── EmailService.java
│   ├── ReportService.java
│   ├── ScheduledReportService.java
│   ├── SensorDataService.java
│   ├── SensorService.java
│   └── WebSocketService.java
│
└── EnvironmentalMonitoringApplication.java
```

## Component Details

### Controllers

| Controller | Base Path | Description |
|------------|-----------|-------------|
| AuthController | `/api/v1/auth` | User authentication and registration |
| SensorController | `/api/v1/sensors` | Sensor CRUD operations |
| SensorDataController | `/api/v1/sensors/{id}/data` | Sensor data submission and retrieval |
| AlertController | `/api/v1/alerts` | Alert management and rules |
| ReportController | `/api/v1/reports` | Report generation and download |
| DataAggregationController | `/api/v1/stats` | Statistical aggregations |
| AnomalyController | `/api/v1/anomalies` | Anomaly detection results |
| CorrelationController | `/api/v1/correlations` | Data correlation analysis |
| WebSocketController | `/ws/*` | Real-time data streaming |

### Services

| Service | Responsibility |
|---------|----------------|
| AuthService | User authentication, JWT token management, account locking |
| SensorService | Sensor lifecycle management, status updates |
| SensorDataService | Data ingestion, validation, storage |
| AlertService | Alert rule evaluation, alert creation, notifications |
| AnomalyDetectionService | Statistical anomaly detection (Z-score, IQR) |
| DataAggregationService | Periodic data aggregation (hourly, daily, weekly, monthly) |
| CorrelationService | Pearson correlation calculation between metrics |
| ReportService | Report generation (PDF, CSV, JSON, Excel) |
| ScheduledReportService | Async report generation scheduling |
| EmailService | Email notification delivery |
| WebSocketService | Real-time data broadcasting via WebSocket |

## Security Architecture

```
┌──────────────────────────────────────────────────────────────────────────┐
│                           Security Flow                                   │
├──────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│   ┌─────────────┐                                                        │
│   │   Client    │                                                        │
│   └──────┬──────┘                                                        │
│          │                                                               │
│          ▼                                                               │
│   ┌──────────────────┐     ┌──────────────────┐                         │
│   │ CorsFilter       │────►│ JwtAuthFilter    │                         │
│   │ (CORS handling)  │     │ (Token validation)│                        │
│   └──────────────────┘     └────────┬─────────┘                         │
│                                      │                                   │
│                      ┌───────────────┼───────────────┐                  │
│                      ▼               ▼               ▼                  │
│               ┌────────────┐  ┌────────────┐  ┌────────────┐           │
│               │ /api/auth  │  │ /api/**    │  │   /ws/**   │           │
│               │ permitAll  │  │ authenticated│ │ permitAll  │           │
│               └────────────┘  └────────────┘  └────────────┘           │
│                                      │                                   │
│                                      ▼                                   │
│                           ┌──────────────────┐                          │
│                           │ @PreAuthorize    │                          │
│                           │ Role-based access│                          │
│                           └──────────────────┘                          │
│                                                                          │
└──────────────────────────────────────────────────────────────────────────┘
```

### JWT Token Structure
```json
{
  "sub": "username",
  "roles": ["ROLE_ADMIN"],
  "iat": 1234567890,
  "exp": 1234654290
}
```

### Role-Based Access Control
| Role | Permissions |
|------|-------------|
| VIEWER | Read sensors, data, reports |
| OPERATOR | VIEWER + Create/update sensors, submit data |
| ADMIN | OPERATOR + User management, system config |

## Data Flow

### Sensor Data Ingestion

```
┌──────────┐    POST /api/v1/sensors/{id}/data    ┌─────────────────────────┐
│  Sensor  │ ─────────────────────────────────────► │ SensorDataController   │
│  Device  │         (with API key)                │                         │
└──────────┘                                       └───────────┬─────────────┘
                                                               │
                                                               ▼
                                                   ┌─────────────────────────┐
                                                   │   SensorDataService     │
                                                   │   - Validate data       │
                                                   │   - Apply calibration   │
                                                   │   - Save to DB          │
                                                   └───────────┬─────────────┘
                                                               │
                  ┌────────────────────────────────────────────┼────────────────────────┐
                  │                                            │                        │
                  ▼                                            ▼                        ▼
      ┌─────────────────────┐               ┌─────────────────────┐      ┌─────────────────────┐
      │  AlertService       │               │ AnomalyDetection    │      │   WebSocketService  │
      │  - Evaluate rules   │               │ - Statistical check │      │   - Broadcast to    │
      │  - Create alerts    │               │ - Save anomalies    │      │     subscribers     │
      └─────────────────────┘               └─────────────────────┘      └─────────────────────┘
```

### Report Generation

```
┌──────────┐    POST /api/v1/reports              ┌─────────────────────────┐
│  Client  │ ─────────────────────────────────────► │   ReportController     │
└──────────┘                                       └───────────┬─────────────┘
                                                               │
                                                               ▼
                                                   ┌─────────────────────────┐
                                                   │     ReportService       │
                                                   │   - Create report record│
                                                   │   - Queue for async gen │
                                                   └───────────┬─────────────┘
                                                               │
                                                               ▼
                                                   ┌─────────────────────────┐
                                                   │ ScheduledReportService  │
                                                   │   @Async processing     │
                                                   └───────────┬─────────────┘
                                                               │
                  ┌────────────────────────────────────────────┼──────────────┐
                  │                                            │              │
                  ▼                                            ▼              ▼
      ┌─────────────────────┐               ┌─────────────────────┐  ┌───────────────┐
      │   PDF Generator     │               │   CSV Generator     │  │ Excel/JSON    │
      │   (OpenPDF)         │               │                     │  │               │
      └─────────────────────┘               └─────────────────────┘  └───────────────┘
                                                               │
                                                               ▼
                                                   ┌─────────────────────────┐
                                                   │     File Storage        │
                                                   │   (reports directory)   │
                                                   └─────────────────────────┘
```

## Real-time Communication

### WebSocket Topics

| Topic | Description |
|-------|-------------|
| `/topic/sensors` | Sensor status updates |
| `/topic/data` | New sensor readings |
| `/topic/alerts` | Alert notifications |
| `/topic/anomalies` | Anomaly detections |

### STOMP Configuration
```
WebSocket Endpoint: /ws
SockJS Fallback: Enabled
Broker: /topic
Application Prefix: /app
```

## Scheduled Tasks

| Task | Schedule | Description |
|------|----------|-------------|
| Data Aggregation | Every hour | Compute hourly aggregates |
| Flatline Detection | Every 5 min | Detect stuck sensors |
| Report Cleanup | Daily | Remove expired reports |
| Alert Expiration | Hourly | Expire old unresolved alerts |

## Deployment Architecture

### Docker Compose (Development)

```
┌─────────────────────────────────────────────────────────────┐
│                    Docker Network                            │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  ┌─────────────────┐    ┌─────────────────┐                │
│  │    nginx        │    │   backend       │                │
│  │    :80/:443     │───►│   :8080         │                │
│  │                 │    │   (Spring Boot) │                │
│  └────────┬────────┘    └────────┬────────┘                │
│           │                      │                          │
│           │                      ▼                          │
│           │             ┌─────────────────┐                │
│           │             │   postgres      │                │
│           │             │   :5432         │                │
│           │             └─────────────────┘                │
│           │                                                 │
│           └────────────►  Static Files                     │
│                           (Frontend)                        │
│                                                             │
└─────────────────────────────────────────────────────────────┘
```

### Kubernetes (Production)

```
┌──────────────────────────────────────────────────────────────────────────┐
│                         Kubernetes Cluster                                │
├──────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  ┌──────────────────┐                                                    │
│  │    Ingress       │                                                    │
│  │    Controller    │                                                    │
│  └────────┬─────────┘                                                    │
│           │                                                              │
│  ┌────────┴─────────────────────────────────────────────────────┐       │
│  │                                                               │       │
│  ▼                                                               ▼       │
│  ┌──────────────────┐                              ┌──────────────────┐ │
│  │  Frontend Service │                              │ Backend Service  │ │
│  │  (ClusterIP)      │                              │ (ClusterIP)      │ │
│  └────────┬─────────┘                              └────────┬─────────┘ │
│           │                                                  │           │
│           ▼                                                  ▼           │
│  ┌──────────────────┐                              ┌──────────────────┐ │
│  │ Frontend Deploy   │                              │ Backend Deploy   │ │
│  │ replicas: 2       │                              │ replicas: 3      │ │
│  └──────────────────┘                              └────────┬─────────┘ │
│                                                             │           │
│                                                             ▼           │
│                                                    ┌──────────────────┐ │
│                                                    │ PostgreSQL       │ │
│                                                    │ StatefulSet      │ │
│                                                    │ + PVC            │ │
│                                                    └──────────────────┘ │
│                                                                          │
│  ┌──────────────────┐   ┌──────────────────┐   ┌──────────────────┐    │
│  │   ConfigMap      │   │    Secrets       │   │       HPA        │    │
│  │ (app config)     │   │ (db, jwt keys)   │   │ (auto-scaling)   │    │
│  └──────────────────┘   └──────────────────┘   └──────────────────┘    │
│                                                                          │
└──────────────────────────────────────────────────────────────────────────┘
```

## Configuration

### Application Profiles

| Profile | Purpose | Database |
|---------|---------|----------|
| default | Development | H2 In-Memory |
| h2 | Development with console | H2 In-Memory |
| test | Unit/Integration tests | H2 In-Memory |
| prod | Production | PostgreSQL |

### Key Configuration Properties

```properties
# Server
server.port=8080

# JWT
jwt.secret=<base64-encoded-secret>
jwt.expiration=86400000

# Database (PostgreSQL)
spring.datasource.url=jdbc:postgresql://localhost:5432/environmental_monitoring
spring.jpa.hibernate.ddl-auto=update

# WebSocket
spring.websocket.allowed-origins=*

# Async
spring.async.core-pool-size=5
spring.async.max-pool-size=10

# Reports
reports.storage.path=./reports
```

## Monitoring and Observability

### Health Endpoints
- `GET /actuator/health` - Application health status
- `GET /actuator/info` - Application information
- `GET /actuator/metrics` - Application metrics

### Logging
- Framework: SLF4J with Logback
- Log Levels: INFO (production), DEBUG (development)
- Pattern: `%d{yyyy-MM-dd HH:mm:ss} - %logger{36} - %msg%n`

## Testing Strategy

| Test Type | Framework | Coverage |
|-----------|-----------|----------|
| Unit Tests | JUnit 5 + Mockito | Services, Utilities |
| Integration Tests | Spring Boot Test | Controllers, Repositories |
| API Tests | MockMvc | REST endpoints |
| Security Tests | Spring Security Test | Authentication, Authorization |

## Performance Considerations

1. **Database Connection Pool**: HikariCP with 10 connections
2. **Query Optimization**: Indexed columns, pagination for large results
3. **Caching**: Spring Cache abstraction for frequently accessed data
4. **Async Processing**: Reports generated asynchronously
5. **WebSocket**: STOMP for efficient real-time messaging

## Future Architecture Considerations

1. **Event Sourcing**: Consider for complete audit trail
2. **Message Queue**: Kafka/RabbitMQ for decoupled processing
3. **Time-Series DB**: InfluxDB/TimescaleDB for sensor data
4. **API Gateway**: Kong/Spring Cloud Gateway for routing
5. **Service Mesh**: Istio for microservices communication
