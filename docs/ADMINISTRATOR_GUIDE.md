# Environmental Monitoring System - Administrator Guide

## Table of Contents

1. [System Requirements](#system-requirements)
2. [Installation](#installation)
3. [Configuration](#configuration)
4. [User Management](#user-management)
5. [Security](#security)
6. [Database Administration](#database-administration)
7. [Monitoring & Logging](#monitoring--logging)
8. [Backup & Recovery](#backup--recovery)
9. [Performance Tuning](#performance-tuning)
10. [Scheduled Tasks](#scheduled-tasks)
11. [API Management](#api-management)
12. [Troubleshooting](#troubleshooting)

---

## System Requirements

### Hardware Requirements

**Minimum (Development/Testing):**
- CPU: 2 cores
- RAM: 4 GB
- Storage: 20 GB SSD
- Network: 100 Mbps

**Recommended (Production):**
- CPU: 4+ cores
- RAM: 8-16 GB
- Storage: 100+ GB SSD
- Network: 1 Gbps

### Software Requirements

- **Operating System**: Linux (Ubuntu 22.04+), Windows Server 2019+, or macOS
- **Java**: OpenJDK 17 or higher
- **Database**: PostgreSQL 14+ (production) or H2 (development)
- **Container Runtime**: Docker 20.10+ (optional)
- **Kubernetes**: 1.25+ (for container orchestration)

---

## Installation

### Option 1: Local Development

```bash
# Clone the repository
git clone <repository-url>
cd environmental-monitoring-system

# Start backend with H2 database
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2

# Start frontend (separate terminal)
cd frontend
python -m http.server 5000
```

### Option 2: Docker Compose

```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f

# Stop services
docker-compose down
```

### Option 3: Kubernetes

```bash
# Apply all manifests
kubectl apply -k k8s/

# Check deployment status
kubectl get pods -n environmental-monitoring

# View logs
kubectl logs -f deployment/backend -n environmental-monitoring
```

See [DEPLOYMENT.md](../DEPLOYMENT.md) for detailed deployment instructions.

---

## Configuration

### Application Profiles

| Profile | Purpose | Database | Usage |
|---------|---------|----------|-------|
| `default` | Development | H2 In-Memory | `./mvnw spring-boot:run` |
| `h2` | Development with console | H2 In-Memory | `-Dspring-boot.run.profiles=h2` |
| `test` | Unit/Integration tests | H2 In-Memory | Automatic for tests |
| `prod` | Production | PostgreSQL | `-Dspring-boot.run.profiles=prod` |
| `docker` | Docker containers | PostgreSQL | Used in docker-compose |

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_PROFILES_ACTIVE` | Active profile | `default` |
| `SERVER_PORT` | Application port | `8080` |
| `DB_HOST` | Database host | `localhost` |
| `DB_PORT` | Database port | `5432` |
| `DB_NAME` | Database name | `environmental_monitoring` |
| `DB_USER` | Database user | `envmonitor` |
| `DB_PASSWORD` | Database password | - |
| `JWT_SECRET` | JWT signing key (Base64) | - |
| `JWT_EXPIRATION` | Token expiration (ms) | `86400000` |
| `MAIL_HOST` | SMTP server | `localhost` |
| `MAIL_PORT` | SMTP port | `587` |
| `MAIL_USER` | SMTP username | - |
| `MAIL_PASSWORD` | SMTP password | - |
| `REPORTS_STORAGE_PATH` | Report file storage | `./reports` |

### Key Configuration Files

**Backend:**
```
backend/src/main/resources/
├── application.properties       # Default configuration
├── application-h2.properties    # H2 development
├── application-test.properties  # Test configuration
├── application-prod.properties  # Production (create this)
└── application-docker.properties # Docker configuration
```

### Production Configuration

Create `application-prod.properties`:

```properties
# Server
server.port=${SERVER_PORT:8080}

# Database
spring.datasource.url=jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect
spring.jpa.hibernate.ddl-auto=validate

# Connection Pool
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.idle-timeout=300000
spring.datasource.hikari.connection-timeout=20000

# JWT Security
jwt.secret=${JWT_SECRET}
jwt.expiration=${JWT_EXPIRATION:86400000}

# Logging
logging.level.root=INFO
logging.level.com.environmental.monitoring=INFO
logging.file.name=/var/log/envmonitor/application.log

# Actuator
management.endpoints.web.exposure.include=health,info,metrics,prometheus
management.endpoint.health.show-details=when-authorized
```

---

## User Management

### Default Users

The system creates default users on first startup (H2 profile):

| Username | Password | Role | Description |
|----------|----------|------|-------------|
| admin | admin123 | ADMIN | Full system access |
| operator | operator123 | OPERATOR | Sensor management |
| viewer | viewer123 | VIEWER | Read-only access |

**Important:** Change default passwords immediately in production!

### User Roles & Permissions

**ADMIN:**
- All system permissions
- User management
- System configuration
- Database access

**OPERATOR:**
- Create/Edit/Delete sensors
- Submit sensor data
- Manage alerts and rules
- Generate reports
- View all data

**VIEWER:**
- View dashboard and sensors
- View alerts (read-only)
- View historical data
- View reports

### Creating Users via API

```bash
# Login as admin
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"usernameOrEmail":"admin","password":"admin123"}' | jq -r '.accessToken')

# Create new user
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "username": "newuser",
    "email": "newuser@example.com",
    "password": "securepassword123",
    "firstName": "New",
    "lastName": "User"
  }'
```

### Password Requirements

- Minimum 8 characters
- At least one uppercase letter
- At least one lowercase letter
- At least one digit
- No spaces allowed

### Account Locking

Accounts are automatically locked after 5 failed login attempts:
- Lock duration: 15 minutes
- Admin can manually unlock via database
- Lockout resets after successful login

**Unlock Account (SQL):**
```sql
UPDATE users
SET account_non_locked = true,
    failed_login_attempts = 0,
    lock_time = NULL
WHERE username = 'locked_user';
```

---

## Security

### JWT Token Configuration

Tokens are signed using HS384 algorithm:

```properties
# Token expiration: 24 hours (in milliseconds)
jwt.expiration=86400000

# Secret key (Base64 encoded, minimum 256 bits)
jwt.secret=your-base64-encoded-secret-key-here
```

**Generate a secure secret:**
```bash
openssl rand -base64 64
```

### HTTPS Configuration

For production, configure HTTPS:

```properties
# SSL Configuration
server.ssl.enabled=true
server.ssl.key-store=classpath:keystore.p12
server.ssl.key-store-password=${SSL_KEYSTORE_PASSWORD}
server.ssl.key-store-type=PKCS12
server.ssl.key-alias=envmonitor
```

**Generate self-signed certificate (testing only):**
```bash
keytool -genkeypair -alias envmonitor -keyalg RSA -keysize 2048 \
  -storetype PKCS12 -keystore keystore.p12 -validity 365
```

### CORS Configuration

Configure allowed origins in `CorsConfig.java`:

```java
registry.addMapping("/api/**")
    .allowedOrigins("https://your-domain.com")
    .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH")
    .allowCredentials(true);
```

### Rate Limiting

Implement rate limiting at the reverse proxy level (Nginx):

```nginx
limit_req_zone $binary_remote_addr zone=api:10m rate=10r/s;

location /api/ {
    limit_req zone=api burst=20 nodelay;
    proxy_pass http://backend:8080;
}
```

### Security Headers

Configure security headers in Nginx:

```nginx
add_header X-Frame-Options "SAMEORIGIN" always;
add_header X-Content-Type-Options "nosniff" always;
add_header X-XSS-Protection "1; mode=block" always;
add_header Content-Security-Policy "default-src 'self';" always;
add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
```

---

## Database Administration

### PostgreSQL Setup

```bash
# Create database and user
sudo -u postgres psql

CREATE DATABASE environmental_monitoring;
CREATE USER envmonitor WITH ENCRYPTED PASSWORD 'your_password';
GRANT ALL PRIVILEGES ON DATABASE environmental_monitoring TO envmonitor;
\c environmental_monitoring
GRANT ALL ON SCHEMA public TO envmonitor;
```

### Database Migrations

Migrations are managed by Hibernate's auto DDL (development) or manually (production):

**Development (auto-update):**
```properties
spring.jpa.hibernate.ddl-auto=update
```

**Production (validate only):**
```properties
spring.jpa.hibernate.ddl-auto=validate
```

Run migrations manually using the schema in `docs/DATABASE_SCHEMA.md`.

### Connection Pooling (HikariCP)

```properties
spring.datasource.hikari.maximum-pool-size=20
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.idle-timeout=300000
spring.datasource.hikari.max-lifetime=1800000
spring.datasource.hikari.connection-timeout=20000
spring.datasource.hikari.leak-detection-threshold=60000
```

### Database Maintenance

**Vacuum and Analyze (PostgreSQL):**
```sql
VACUUM ANALYZE sensor_data;
VACUUM ANALYZE alerts;
```

**Index Maintenance:**
```sql
REINDEX TABLE sensor_data;
REINDEX TABLE data_aggregations;
```

**Data Cleanup (older than 90 days):**
```sql
DELETE FROM sensor_data
WHERE recorded_at < NOW() - INTERVAL '90 days';

DELETE FROM alerts
WHERE triggered_at < NOW() - INTERVAL '90 days'
AND status = 'RESOLVED';
```

---

## Monitoring & Logging

### Health Endpoints

| Endpoint | Description |
|----------|-------------|
| `/actuator/health` | Application health |
| `/actuator/info` | Application info |
| `/actuator/metrics` | Metrics overview |
| `/actuator/prometheus` | Prometheus metrics |

**Health Check Example:**
```bash
curl http://localhost:8080/actuator/health
```

### Logging Configuration

**Log Levels:**
```properties
logging.level.root=INFO
logging.level.com.environmental.monitoring=DEBUG
logging.level.org.springframework.security=WARN
logging.level.org.hibernate.SQL=DEBUG
```

**Log File Configuration:**
```properties
logging.file.name=/var/log/envmonitor/application.log
logging.file.max-size=100MB
logging.file.max-history=30
logging.pattern.file=%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n
```

### Prometheus Metrics

Key metrics to monitor:

| Metric | Description |
|--------|-------------|
| `jvm_memory_used_bytes` | JVM memory usage |
| `http_server_requests_seconds` | HTTP request duration |
| `hikaricp_connections_active` | Active DB connections |
| `logback_events_total` | Log events by level |

### Grafana Dashboard

Import the provided Grafana dashboard for visualization:
- JVM metrics
- HTTP request rates
- Database connection pool
- Application-specific metrics

---

## Backup & Recovery

### Database Backup

**Full Backup (pg_dump):**
```bash
pg_dump -h localhost -U envmonitor -d environmental_monitoring \
  -F c -f backup_$(date +%Y%m%d_%H%M%S).dump
```

**Automated Daily Backup (cron):**
```bash
0 2 * * * /usr/bin/pg_dump -h localhost -U envmonitor -d environmental_monitoring -F c -f /backups/daily_$(date +\%Y\%m\%d).dump
```

### Database Restore

```bash
pg_restore -h localhost -U envmonitor -d environmental_monitoring \
  -c backup_20231215_020000.dump
```

### Report Files Backup

Reports are stored in the configured path. Include in backup:

```bash
tar -czf reports_backup_$(date +%Y%m%d).tar.gz /path/to/reports/
```

### Configuration Backup

Backup configuration files:
```bash
tar -czf config_backup.tar.gz \
  application*.properties \
  docker-compose.yml \
  k8s/
```

---

## Performance Tuning

### JVM Configuration

```bash
# Production JVM settings
JAVA_OPTS="-Xms2g -Xmx4g \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=200 \
  -XX:+HeapDumpOnOutOfMemoryError \
  -XX:HeapDumpPath=/var/log/envmonitor/heapdump.hprof"
```

### Database Optimization

**PostgreSQL Configuration (postgresql.conf):**
```ini
# Memory
shared_buffers = 256MB
effective_cache_size = 1GB
work_mem = 16MB
maintenance_work_mem = 128MB

# Connections
max_connections = 100

# Write-Ahead Log
wal_buffers = 16MB
checkpoint_completion_target = 0.9

# Query Planning
random_page_cost = 1.1
effective_io_concurrency = 200
```

### Query Optimization

Monitor slow queries:
```sql
-- Enable slow query logging
ALTER SYSTEM SET log_min_duration_statement = 1000;
SELECT pg_reload_conf();
```

### Caching

Enable caching for frequently accessed data:

```properties
spring.cache.type=caffeine
spring.cache.caffeine.spec=maximumSize=1000,expireAfterWrite=300s
```

---

## Scheduled Tasks

### System Scheduled Jobs

| Task | Schedule | Description |
|------|----------|-------------|
| Hourly Aggregation | `0 0 * * * *` | Compute hourly stats |
| Daily Aggregation | `0 5 0 * * *` | Compute daily stats |
| Weekly Aggregation | `0 10 0 * * MON` | Compute weekly stats |
| Monthly Aggregation | `0 15 0 1 * *` | Compute monthly stats |
| Flatline Detection | Every 5 minutes | Detect stuck sensors |
| Data Cleanup | `0 0 2 * * *` | Remove old aggregations |
| Report Cleanup | Daily | Remove expired reports |
| Daily Report | `0 0 6 * * *` | Generate daily report |
| Weekly Report | `0 0 7 * * MON` | Generate weekly report |

### Disabling Scheduled Tasks

```properties
# Disable all scheduling
spring.task.scheduling.enabled=false

# Or disable specific tasks in application.properties
app.scheduling.aggregation.enabled=false
```

---

## API Management

### API Documentation

- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/api-docs`

### Rate Limiting

Recommended limits:
| Endpoint | Rate Limit |
|----------|------------|
| Authentication | 5 req/min |
| Data submission | 100 req/min |
| Report generation | 10 req/hour |
| General API | 1000 req/min |

### API Versioning

Current API version: `v1`
Base path: `/api/v1/`

---

## Troubleshooting

### Common Issues

**Application Won't Start**
```bash
# Check logs
tail -f /var/log/envmonitor/application.log

# Check port availability
netstat -tlnp | grep 8080

# Verify database connection
psql -h localhost -U envmonitor -d environmental_monitoring -c "SELECT 1"
```

**Out of Memory**
```bash
# Increase heap size
JAVA_OPTS="-Xmx4g"

# Enable heap dump on OOM
JAVA_OPTS="-XX:+HeapDumpOnOutOfMemoryError"
```

**Database Connection Issues**
```bash
# Test connection
pg_isready -h localhost -p 5432

# Check connection pool
curl http://localhost:8080/actuator/metrics/hikaricp.connections
```

**WebSocket Not Connecting**
- Verify CORS settings allow WebSocket upgrade
- Check firewall allows WebSocket connections
- Ensure reverse proxy supports WebSocket

### Log Analysis

**Find Errors:**
```bash
grep -i "error\|exception" /var/log/envmonitor/application.log | tail -100
```

**Monitor in Real-time:**
```bash
tail -f /var/log/envmonitor/application.log | grep -i error
```

### Health Check Script

```bash
#!/bin/bash
HEALTH_URL="http://localhost:8080/actuator/health"
RESPONSE=$(curl -s -o /dev/null -w "%{http_code}" $HEALTH_URL)

if [ "$RESPONSE" = "200" ]; then
    echo "Application is healthy"
    exit 0
else
    echo "Application is unhealthy (HTTP $RESPONSE)"
    exit 1
fi
```

### Support Escalation

When escalating issues, include:
1. Application logs (last 500 lines)
2. System metrics (CPU, memory, disk)
3. Database status
4. Stack trace (if available)
5. Steps to reproduce

---

*Last Updated: December 2024*
*Version: 1.0.0*
