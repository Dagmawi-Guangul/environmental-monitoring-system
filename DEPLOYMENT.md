# Environmental Monitoring System - Deployment Guide

## Table of Contents
- [Local Development](#local-development)
- [Docker Deployment](#docker-deployment)
- [Kubernetes Deployment](#kubernetes-deployment)
- [CI/CD Pipeline](#cicd-pipeline)
- [Configuration Reference](#configuration-reference)

---

## Local Development

### Prerequisites
- Java 17+
- Maven 3.9+
- Node.js 18+ (for frontend validation)
- PostgreSQL 15+ (optional, can use H2)
- Redis 7+ (optional)

### Quick Start with H2 (No External Database)

```bash
# Start backend with H2 in-memory database
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2

# In another terminal, start frontend
cd frontend
python -m http.server 5000
```

### Access Points
| Service | URL |
|---------|-----|
| Frontend | http://localhost:5000 |
| Backend API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| H2 Console | http://localhost:8080/h2-console |

### Default Users (H2 Profile)
| Username | Password | Role |
|----------|----------|------|
| admin | admin123 | ADMIN |
| operator | operator123 | OPERATOR |
| viewer | viewer123 | VIEWER |

---

## Docker Deployment

### Prerequisites
- Docker 24+
- Docker Compose 2.0+

### Quick Start

```bash
# Build and start all services
docker-compose up -d

# View logs
docker-compose logs -f

# Stop all services
docker-compose down

# Stop and remove volumes (clean slate)
docker-compose down -v
```

### Services Started
| Service | Container | Port | Description |
|---------|-----------|------|-------------|
| PostgreSQL | ems-postgres | 5432 | Primary database |
| Redis | ems-redis | 6379 | Cache layer |
| Backend | ems-backend | 8080 | Spring Boot API |
| Frontend | ems-frontend | 80 | Nginx + static files |

### Docker Images

**Backend (Multi-stage build):**
- Base: `eclipse-temurin:17-jre-alpine`
- Size: ~200MB
- Features: Health checks, non-root user, JVM optimization

**Frontend:**
- Base: `nginx:alpine`
- Size: ~25MB
- Features: API proxy, WebSocket support

### Build Images Manually

```bash
# Build backend
docker build -t ems-backend:latest ./backend

# Build frontend
docker build -t ems-frontend:latest ./frontend
```

### Environment Variables

```bash
# Backend environment variables
SPRING_PROFILES_ACTIVE=docker
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/environmental_monitoring
SPRING_DATASOURCE_USERNAME=ems_user
SPRING_DATASOURCE_PASSWORD=ems_password
SPRING_REDIS_HOST=redis
SPRING_REDIS_PORT=6379
JWT_SECRET=your-super-secret-jwt-key-change-in-production-min-32-chars
APP_REPORTS_PATH=/app/reports
```

---

## Kubernetes Deployment

### Prerequisites
- Kubernetes cluster 1.25+
- kubectl configured
- Nginx Ingress Controller (for ingress)
- Storage class named "standard" (or modify PVCs)

### Quick Deploy

```bash
# Deploy all resources using Kustomize
kubectl apply -k k8s/

# Check deployment status
kubectl get all -n environmental-monitoring

# Watch pods
kubectl get pods -n environmental-monitoring -w
```

### Kubernetes Resources

```
k8s/
├── namespace.yaml      # Namespace: environmental-monitoring
├── configmap.yaml      # Application configuration
├── secrets.yaml        # Passwords, JWT secret (change in production!)
├── postgres.yaml       # PostgreSQL StatefulSet
├── redis.yaml          # Redis StatefulSet
├── backend.yaml        # Backend Deployment + HPA
├── frontend.yaml       # Frontend Deployment + HPA
├── ingress.yaml        # Nginx Ingress
└── kustomization.yaml  # Kustomize configuration
```

### Key Features

| Feature | Description |
|---------|-------------|
| **Horizontal Pod Autoscaler** | Backend: 2-10 replicas, Frontend: 2-5 replicas |
| **Init Containers** | Wait for PostgreSQL and Redis before starting backend |
| **Health Probes** | Liveness, readiness, startup probes configured |
| **Persistent Storage** | PVCs for PostgreSQL (10Gi), Redis (1Gi), Reports (5Gi) |
| **Resource Limits** | CPU and memory constraints for all pods |
| **Rolling Updates** | Zero-downtime deployments with maxSurge=1, maxUnavailable=0 |

### Resource Allocation

| Service | CPU Request | CPU Limit | Memory Request | Memory Limit |
|---------|-------------|-----------|----------------|--------------|
| PostgreSQL | 250m | 500m | 256Mi | 512Mi |
| Redis | 100m | 250m | 64Mi | 128Mi |
| Backend | 250m | 1000m | 512Mi | 1Gi |
| Frontend | 50m | 200m | 64Mi | 128Mi |

### Scaling

```bash
# Manual scaling
kubectl scale deployment backend -n environmental-monitoring --replicas=5

# View HPA status
kubectl get hpa -n environmental-monitoring

# Describe HPA for details
kubectl describe hpa backend-hpa -n environmental-monitoring
```

### Accessing the Application

**Option 1: Port Forward (Development)**
```bash
# Forward frontend
kubectl port-forward svc/frontend-service 8080:80 -n environmental-monitoring

# Forward backend API
kubectl port-forward svc/backend-service 8081:8080 -n environmental-monitoring
```

**Option 2: Ingress (Production)**
- Configure `ingress.yaml` with your domain
- Point DNS to ingress controller IP
- Access via configured hostname (default: `ems.local`)

### Useful Commands

```bash
# View all resources
kubectl get all -n environmental-monitoring

# View logs
kubectl logs -f deployment/backend -n environmental-monitoring

# Execute shell in pod
kubectl exec -it deployment/backend -n environmental-monitoring -- sh

# View secrets (base64 encoded)
kubectl get secret ems-secrets -n environmental-monitoring -o yaml

# Delete all resources
kubectl delete -k k8s/
```

### Troubleshooting

```bash
# Check pod events
kubectl describe pod <pod-name> -n environmental-monitoring

# Check init container logs
kubectl logs <pod-name> -c wait-for-postgres -n environmental-monitoring

# Check PVC status
kubectl get pvc -n environmental-monitoring

# Check ingress status
kubectl describe ingress ems-ingress -n environmental-monitoring
```

---

## CI/CD Pipeline

### GitHub Actions Workflows

| Workflow | Trigger | Purpose |
|----------|---------|---------|
| `ci.yml` | Push/PR to main, develop | Build, test, security scan |
| `cd.yml` | Push to main, version tags | Build images, deploy |
| `pr-check.yml` | Pull requests | Validate PRs |

### CI Pipeline Features

- **Backend Tests**: JUnit 5 with H2 database
- **Code Coverage**: Uploaded to Codecov
- **Security Scan**: OWASP Dependency Check
- **Code Quality**: SpotBugs analysis
- **Artifacts**: JAR files retained for 7 days

### CD Pipeline Features

- **Docker Images**: Multi-platform (amd64, arm64)
- **Registry**: GitHub Container Registry (ghcr.io)
- **Staging**: Auto-deploy on `main` branch
- **Production**: Deploy on version tags (`v*`)
- **Releases**: Auto-created for version tags

### Required Secrets

Configure in GitHub repository settings:

| Secret | Description |
|--------|-------------|
| `KUBE_CONFIG_STAGING` | Base64 encoded kubeconfig for staging |
| `KUBE_CONFIG_PRODUCTION` | Base64 encoded kubeconfig for production |

### Deployment Flow

```
Push to main branch
    │
    ▼
CI Pipeline (test, build, scan)
    │
    ▼
CD Pipeline (build Docker images)
    │
    ▼
Push to ghcr.io
    │
    ▼
Deploy to Staging
    │
    ▼ (on version tag)
Deploy to Production
    │
    ▼
Create GitHub Release
```

### Creating a Release

```bash
# Tag a release
git tag -a v1.0.0 -m "Release v1.0.0"
git push origin v1.0.0

# This triggers:
# 1. CI pipeline
# 2. Docker image build with version tag
# 3. Staging deployment
# 4. Production deployment
# 5. GitHub release creation
```

### Dependabot

Automated dependency updates configured for:
- Maven dependencies (weekly, Mondays)
- GitHub Actions (weekly)
- Docker base images (weekly)

---

## Configuration Reference

### Application Profiles

| Profile | Database | Cache | Use Case |
|---------|----------|-------|----------|
| `default` | PostgreSQL | Redis | Production |
| `h2` | H2 (in-memory) | None | Development |
| `docker` | PostgreSQL | Redis | Docker/K8s |
| `test` | H2 (in-memory) | None | Testing |

### Key Configuration Files

| File | Purpose |
|------|---------|
| `application.properties` | Default configuration |
| `application-h2.properties` | H2 development profile |
| `application-docker.properties` | Docker/K8s profile |
| `application-test.properties` | Test profile |

### Health Endpoints

| Endpoint | Description |
|----------|-------------|
| `/actuator/health` | Overall health status |
| `/actuator/health/liveness` | Kubernetes liveness probe |
| `/actuator/health/readiness` | Kubernetes readiness probe |
| `/actuator/prometheus` | Prometheus metrics |
| `/actuator/info` | Application info |

### API Documentation

| URL | Description |
|-----|-------------|
| `/swagger-ui.html` | Swagger UI |
| `/api-docs` | OpenAPI JSON spec |

---

## Production Checklist

- [ ] Change all default passwords in `secrets.yaml`
- [ ] Set strong JWT secret (min 32 characters)
- [ ] Configure proper domain in `ingress.yaml`
- [ ] Set up TLS/SSL certificates
- [ ] Configure external PostgreSQL (managed service recommended)
- [ ] Configure external Redis (managed service recommended)
- [ ] Set up monitoring (Prometheus + Grafana)
- [ ] Configure log aggregation (ELK stack)
- [ ] Set up backup strategy for PostgreSQL
- [ ] Configure alerting for system health
- [ ] Review and adjust resource limits
- [ ] Set up network policies
- [ ] Enable pod security policies

---

*Last Updated: 2025-12-17*
