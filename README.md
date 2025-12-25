# Environmental Monitoring System

A production-ready, scalable web application for real-time environmental monitoring that collects, processes, stores, and visualizes environmental data from multiple sensor sources.

## Table of Contents

- [Features](#features)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [Documentation](#documentation)
- [Prerequisites](#prerequisites)
- [Installation](#installation)
- [Configuration](#configuration)
- [Running the Application](#running-the-application)
- [API Documentation](#api-documentation)
- [Development](#development)
- [Testing](#testing)
- [Deployment](#deployment)
- [Contributing](#contributing)
- [License](#license)

## Features

### Core Capabilities
- **Real-time Data Monitoring**: WebSocket-based live sensor data streaming
- **Multi-Sensor Support**: Air quality, weather, water quality, soil conditions, noise levels, UV radiation
- **Interactive Dashboard**: Real-time charts and visualizations with Chart.js
- **Map Visualization**: Geographic sensor locations with Leaflet maps
- **Alert System**: Configurable threshold-based alerting with multiple severity levels
- **Historical Data Analysis**: Time-series data queries with aggregations
- **Reporting**: Generate PDF and CSV reports
- **User Authentication**: JWT-based authentication with role-based access control
- **RESTful API**: Comprehensive API for sensor management and data access

### Technical Features
- Responsive design (mobile, tablet, desktop)
- Dark/Light theme support
- Progressive Web App (PWA) capabilities
- Database connection pooling and caching (Redis)
- Time-series data optimization
- Automated data aggregation
- WebSocket real-time updates
- API rate limiting
- Comprehensive error handling

## Technology Stack

### Backend
- **Java 17+** - Core programming language
- **Spring Boot 3.2.0** - Application framework
- **Spring Web** - RESTful API development
- **Spring Data JPA** - Database access layer
- **Spring Security** - Authentication and authorization
- **WebSocket** - Real-time communication
- **PostgreSQL** - Primary database
- **Redis** - Caching layer
- **Flyway** - Database migrations
- **JWT** - Token-based authentication
- **Maven** - Dependency management
- **JUnit 5 & Mockito** - Testing framework

### Frontend
- **HTML5** - Structure
- **CSS3** - Styling (Grid, Flexbox)
- **JavaScript ES6+** - Client-side logic
- **Chart.js** - Data visualization
- **Leaflet** - Map integration
- **Fetch API** - HTTP requests
- **WebSocket API** - Real-time updates

### DevOps (Planned)
- Docker & Docker Compose
- Kubernetes
- Jenkins/GitHub Actions
- Prometheus & Grafana
- ELK Stack

## Project Structure

```
Environmental Monitoring System/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/environmental/monitoring/
│   │   │   │   ├── config/          # Configuration classes
│   │   │   │   ├── controller/      # REST controllers
│   │   │   │   ├── dto/             # Data Transfer Objects
│   │   │   │   ├── model/           # Entity models
│   │   │   │   ├── repository/      # Data repositories
│   │   │   │   ├── service/         # Business logic
│   │   │   │   ├── exception/       # Custom exceptions
│   │   │   │   ├── security/        # Security configuration
│   │   │   │   └── websocket/       # WebSocket handlers
│   │   │   └── resources/
│   │   │       ├── db/migration/    # Flyway migrations
│   │   │       ├── application.properties
│   │   │       └── application-test.properties
│   │   └── test/                    # Test files
│   └── pom.xml                      # Maven configuration
│
├── frontend/
│   ├── index.html                   # Main HTML file
│   ├── css/
│   │   ├── variables.css            # CSS variables
│   │   ├── reset.css                # CSS reset
│   │   ├── styles.css               # Main styles
│   │   ├── dashboard.css            # Dashboard styles
│   │   ├── components.css           # Reusable components
│   │   └── responsive.css           # Responsive design
│   ├── js/
│   │   ├── config.js                # Configuration
│   │   ├── app.js                   # Main application
│   │   └── modules/
│   │       ├── DataService.js       # API communication
│   │       ├── WebSocketClient.js   # WebSocket handler
│   │       ├── ChartManager.js      # Chart management
│   │       ├── MapController.js     # Map functionality
│   │       ├── NotificationSystem.js # Notifications
│   │       └── StateManager.js      # State management
│   └── assets/                      # Images and icons
│
├── docs/                            # Documentation
│   ├── DATABASE_SCHEMA.md           # Database schema reference
│   ├── ARCHITECTURE.md              # System architecture
│   ├── USER_MANUAL.md               # End-user guide
│   ├── ADMINISTRATOR_GUIDE.md       # Admin guide
│   └── TROUBLESHOOTING.md           # Problem resolution
├── PROJECT_PROGRESS.md              # Development progress tracker
├── DEPLOYMENT.md                    # Deployment guide
└── README.md                        # This file
```

## Documentation

Comprehensive documentation is available in the `docs/` folder:

| Document | Description |
|----------|-------------|
| [Database Schema](docs/DATABASE_SCHEMA.md) | Complete database schema with ERD, tables, and indexes |
| [Architecture](docs/ARCHITECTURE.md) | System architecture, data flows, and deployment diagrams |
| [User Manual](docs/USER_MANUAL.md) | End-user guide for all dashboard features |
| [Administrator Guide](docs/ADMINISTRATOR_GUIDE.md) | Installation, configuration, and maintenance |
| [Troubleshooting](docs/TROUBLESHOOTING.md) | Common issues and solutions |
| [API Examples](docs/API_EXAMPLES.md) | Comprehensive API usage examples with curl |
| [Deployment Guide](DEPLOYMENT.md) | Docker, Kubernetes, and CI/CD setup |

### Quick Links

- **API Documentation**: [Swagger UI](http://localhost:8080/swagger-ui.html) (when running)
- **Project Progress**: [PROJECT_PROGRESS.md](project_progress.md)

## Prerequisites

Before you begin, ensure you have the following installed:

- **Java 17 or higher** - [Download](https://adoptium.net/)
- **Maven 3.6+** - [Download](https://maven.apache.org/download.cgi)
- **PostgreSQL 14+** - [Download](https://www.postgresql.org/download/)
- **Redis 6+** - [Download](https://redis.io/download) (Optional for caching)
- **Node.js 16+** (for frontend development tools) - [Download](https://nodejs.org/)
- **Git** - [Download](https://git-scm.com/downloads)

## Installation

### 1. Clone the Repository

```bash
git clone <repository-url>
cd Environmental\ Monitoring\ System
```

### 2. Database Setup

Create a PostgreSQL database:

```sql
CREATE DATABASE environmental_monitoring;
CREATE USER postgres WITH PASSWORD 'postgres';
GRANT ALL PRIVILEGES ON DATABASE environmental_monitoring TO postgres;
```

### 3. Configure Application

Edit `backend/src/main/resources/application.properties`:

```properties
# Database Configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/environmental_monitoring
spring.datasource.username=postgres
spring.datasource.password=your_password

# JWT Secret (Change in production!)
jwt.secret=your-very-secure-secret-key-min-256-bits

# Redis (Optional)
spring.data.redis.host=localhost
spring.data.redis.port=6379
```

### 4. Build Backend

```bash
cd backend
mvn clean install
```

### 5. Run Database Migrations

Flyway will automatically run migrations on application startup.

## Configuration

### Environment Variables

You can override properties using environment variables:

```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/environmental_monitoring
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=your_password
export JWT_SECRET=your-secret-key
```

### Frontend Configuration

Edit `frontend/js/config.js` to match your backend URL:

```javascript
export const CONFIG = {
    API_BASE_URL: 'http://localhost:8080/api/v1',
    WS_BASE_URL: 'ws://localhost:8080',
    // ... other settings
};
```

## Running the Application

### Backend

```bash
cd backend
mvn spring-boot:run
```

The backend will start on `http://localhost:8080`

### Frontend

For development, use a simple HTTP server:

```bash
cd frontend
# Using Python
python -m http.server 3000

# OR using Node.js
npx http-server -p 3000
```

The frontend will be available at `http://localhost:3000`

### Access the Application

1. Open your browser and navigate to `http://localhost:3000`
2. Default admin credentials:
   - Username: `admin`
   - Password: `admin123`

## API Documentation

Once the application is running, access the API documentation:

- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/api-docs`

### Key Endpoints

#### Sensors
```
POST   /api/v1/sensors          - Create new sensor
GET    /api/v1/sensors          - List all sensors
GET    /api/v1/sensors/{id}     - Get sensor details
PUT    /api/v1/sensors/{id}     - Update sensor
DELETE /api/v1/sensors/{id}     - Delete sensor
```

#### Sensor Data
```
POST   /api/v1/data             - Submit sensor reading
GET    /api/v1/data/historical  - Query historical data
GET    /api/v1/data/aggregate   - Get aggregated statistics
WS     /api/v1/data/realtime    - WebSocket for live data
```

#### Alerts
```
GET    /api/v1/alerts           - Get active alerts
POST   /api/v1/alerts/rules     - Create alert rule
PUT    /api/v1/alerts/{id}      - Update alert status
```

## Development

### Running Tests

```bash
# Backend tests
cd backend
mvn test

# With coverage report
mvn test jacoco:report
```

Coverage reports will be generated in `backend/target/site/jacoco/index.html`

### Code Style

The project follows standard Java and JavaScript conventions:
- Use meaningful variable names
- Write comprehensive comments
- Follow SOLID principles
- Write tests for new features

### Adding New Features

1. Create a new branch: `git checkout -b feature/your-feature-name`
2. Implement your feature
3. Write tests
4. Update documentation
5. Submit a pull request

## Testing

### Manual Testing

1. **Create Sensor**: Use the "Add Sensor" button
2. **Submit Data**: POST to `/api/v1/data` endpoint
3. **View Real-time Updates**: Open dashboard and watch for live updates
4. **Test Alerts**: Configure alert rules and trigger thresholds

### Load Testing

```bash
# Using Apache Bench
ab -n 1000 -c 100 http://localhost:8080/api/v1/sensors

# Using JMeter
jmeter -n -t load-test.jmx -l results.jtl
```

## Deployment

### Docker Deployment

```bash
# Build Docker image
docker build -t environmental-monitoring .

# Run with Docker Compose
docker-compose up -d
```

### Production Checklist

- [ ] Change JWT secret key
- [ ] Use strong database passwords
- [ ] Enable HTTPS
- [ ] Configure CORS properly
- [ ] Set up monitoring and logging
- [ ] Enable rate limiting
- [ ] Configure backup strategy
- [ ] Set up CI/CD pipeline
- [ ] Configure environment-specific properties

## Monitoring

### Health Checks

- **Application Health**: `http://localhost:8080/actuator/health`
- **Metrics**: `http://localhost:8080/actuator/metrics`
- **Prometheus**: `http://localhost:8080/actuator/prometheus`

### Logging

Logs are written to:
- Console output (default)
- `logs/environmental-monitoring.log` (file)

Configure log levels in `application.properties`:

```properties
logging.level.root=INFO
logging.level.com.environmental.monitoring=DEBUG
```

## Troubleshooting

### Common Issues

**Database Connection Failed**
- Verify PostgreSQL is running
- Check database credentials
- Ensure database exists

**WebSocket Connection Failed**
- Check CORS configuration
- Verify WebSocket URL in frontend config
- Check firewall settings

**Charts Not Loading**
- Check browser console for errors
- Verify Chart.js is loaded
- Ensure API returns valid data

## Contributing

1. Fork the repository
2. Create your feature branch
3. Commit your changes
4. Push to the branch
5. Create a Pull Request

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Support

For support, please:
- Check the documentation
- Search existing issues
- Create a new issue with detailed information

## Acknowledgments

- Spring Boot team for the excellent framework
- Chart.js for visualization capabilities
- Leaflet for map functionality
- All contributors to this project

---

## Project Status

| Phase | Status | Progress |
|-------|--------|----------|
| Phase 1: Foundation | Complete | 100% |
| Phase 2: Core Functionality | Complete | 100% |
| Phase 3: Advanced Features | Complete | 100% |
| Phase 4: Polish & Deployment | In Progress | 85% |

**Overall Progress**: 95%

### Recent Updates (v1.0.0)
- Complete REST API with 50+ endpoints
- Real-time WebSocket data streaming
- JWT authentication with role-based access
- Interactive dashboard with Chart.js
- Sensor map with heat maps (Leaflet)
- Alert system with configurable rules
- Anomaly detection (Z-score, IQR)
- Report generation (PDF, CSV, JSON)
- Docker and Kubernetes deployment
- CI/CD pipeline (GitHub Actions)
- Comprehensive test suite (111 tests)
- Full documentation suite

For detailed progress tracking, see [project_progress.md](project_progress.md)
