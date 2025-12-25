# Environmental Monitoring System - Deployment Checklist

## Pre-Deployment Checklist

### 1. Code Quality & Testing
- [ ] All unit tests passing (backend: 125+ tests, frontend: 191+ tests)
- [ ] All integration tests passing
- [ ] Cypress E2E tests passing (auth, sensors, dashboard, alerts, reports, accessibility)
- [ ] Code review completed
- [ ] No critical/high security vulnerabilities (run `mvn dependency-check:check`)
- [ ] Static code analysis passed (SonarQube/PMD/SpotBugs)

### 2. Environment Configuration
- [ ] Production environment variables configured
- [ ] Database credentials secured (not in source control)
- [ ] JWT secret key generated and secured
- [ ] API keys and secrets stored in vault/secrets manager
- [ ] SSL/TLS certificates obtained and configured

### 3. Database Preparation
- [ ] Production database created
- [ ] Database user with appropriate permissions created
- [ ] Database backup strategy in place
- [ ] Flyway migrations tested on staging
- [ ] Connection pool settings optimized for production

### 4. Infrastructure
- [ ] Server/container resources provisioned
- [ ] Load balancer configured (if applicable)
- [ ] Firewall rules configured
- [ ] DNS records updated
- [ ] CDN configured for static assets (if applicable)

---

## Deployment Steps

### Step 1: Database Migration
```bash
# Backup existing database (if upgrading)
pg_dump -h localhost -U postgres environmental_monitoring > backup_$(date +%Y%m%d).sql

# Run Flyway migrations
./mvnw flyway:migrate -Dflyway.url=jdbc:postgresql://prod-db:5432/environmental_monitoring
```

### Step 2: Build Application
```bash
# Backend
cd backend
./mvnw clean package -DskipTests -Pprod

# Frontend (copy static files)
cd ../frontend
# Static files are served directly, no build step required
```

### Step 3: Deploy Backend
```bash
# Using Docker
docker build -t environmental-monitoring-backend:latest .
docker push registry.example.com/environmental-monitoring-backend:latest

# Or using JAR directly
java -jar target/environmental-monitoring-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=prod \
  --server.port=8080
```

### Step 4: Deploy Frontend
```bash
# Copy frontend files to web server
rsync -avz frontend/ webserver:/var/www/environmental-monitoring/

# Or using Nginx Docker container
docker build -t environmental-monitoring-frontend:latest -f frontend/Dockerfile .
```

### Step 5: Deploy Monitoring Stack
```bash
cd monitoring
docker-compose -f docker-compose.monitoring.yml up -d
```

### Step 6: Verify Deployment
```bash
# Check backend health
curl -f http://localhost:8080/actuator/health

# Check frontend
curl -f http://localhost:5000/

# Check monitoring
curl -f http://localhost:9090/-/healthy  # Prometheus
curl -f http://localhost:3000/api/health  # Grafana
```

---

## Post-Deployment Checklist

### 1. Smoke Tests
- [ ] User can access login page
- [ ] User can log in with valid credentials
- [ ] Dashboard loads with sensor data
- [ ] Real-time updates working (WebSocket)
- [ ] Alert notifications functioning
- [ ] Report generation working

### 2. Monitoring Verification
- [ ] Prometheus scraping metrics
- [ ] Grafana dashboards displaying data
- [ ] Alertmanager receiving alerts
- [ ] Log aggregation working (Loki)

### 3. Performance Baseline
- [ ] Response times within acceptable range (<500ms p95)
- [ ] No memory leaks detected
- [ ] Database connection pool healthy
- [ ] CPU/Memory usage normal

### 4. Security Verification
- [ ] HTTPS working correctly
- [ ] CORS configured properly
- [ ] Rate limiting active
- [ ] Security headers present (CSP, HSTS, etc.)
- [ ] Authentication/Authorization working

### 5. Documentation
- [ ] Deployment documented
- [ ] Runbook updated
- [ ] On-call team notified
- [ ] Release notes published

---

## Rollback Procedure

### If Critical Issues Detected:

1. **Stop new deployments**
   ```bash
   docker stop environmental-monitoring-backend
   ```

2. **Restore previous version**
   ```bash
   docker run -d --name environmental-monitoring-backend \
     registry.example.com/environmental-monitoring-backend:previous-version
   ```

3. **Rollback database (if needed)**
   ```bash
   psql -h localhost -U postgres environmental_monitoring < backup_YYYYMMDD.sql
   ```

4. **Notify stakeholders**
   - Post in #deployments channel
   - Update status page
   - Create incident report

---

## Production Environment Variables

```bash
# Database
SPRING_DATASOURCE_URL=jdbc:postgresql://prod-db:5432/environmental_monitoring
SPRING_DATASOURCE_USERNAME=ems_app
SPRING_DATASOURCE_PASSWORD=${DB_PASSWORD}

# JWT
JWT_SECRET=${JWT_SECRET_KEY}
JWT_EXPIRATION=86400000

# Server
SERVER_PORT=8080
SPRING_PROFILES_ACTIVE=prod

# Monitoring
MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE=health,info,metrics,prometheus

# Logging
LOGGING_LEVEL_ROOT=INFO
LOGGING_FILE_NAME=/var/log/ems/application.log
```

---

## Health Check Endpoints

| Endpoint | Expected Status | Description |
|----------|-----------------|-------------|
| `/actuator/health` | 200 OK | Application health |
| `/actuator/health/db` | 200 OK | Database connectivity |
| `/actuator/health/diskSpace` | 200 OK | Disk space |
| `/actuator/info` | 200 OK | Application info |
| `/actuator/prometheus` | 200 OK | Metrics export |

---

## Contact Information

- **On-Call Engineer**: [Your pager/phone]
- **DevOps Team**: devops@company.com
- **Database Admin**: dba@company.com
- **Security Team**: security@company.com

---

## Approval Sign-off

| Role | Name | Date | Signature |
|------|------|------|-----------|
| Developer | | | |
| QA Lead | | | |
| DevOps | | | |
| Manager | | | |

---

*Last Updated: December 2024*
*Version: 1.0*
