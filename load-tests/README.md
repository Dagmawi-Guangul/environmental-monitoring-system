# Load Testing with k6

This directory contains load testing scripts for the Environmental Monitoring System API.

## Prerequisites

1. **Install k6**:
   - Windows: `choco install k6` or download from https://k6.io/docs/getting-started/installation/
   - macOS: `brew install k6`
   - Linux: See https://k6.io/docs/getting-started/installation/

2. **Start the backend server**:
   ```bash
   cd backend
   ./mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=h2
   ```

## Available Tests

### 1. API Load Test (`api-load-test.js`)

Standard load test that exercises all major API endpoints.

```bash
# Run with default settings
k6 run api-load-test.js

# Run with custom base URL
k6 run -e BASE_URL=http://your-server:8080/api/v1 api-load-test.js

# Run with custom credentials
k6 run -e AUTH_USER=admin -e AUTH_PASS=admin123 api-load-test.js
```

**Test Profile:**
- Ramps up to 100 concurrent users
- Duration: ~7 minutes
- Exercises: Auth, Sensors, Data, Alerts, Aggregations, Reports APIs

**Thresholds:**
- 95th percentile response time < 500ms
- 99th percentile response time < 1000ms
- Error rate < 1%

### 2. Stress Test (`stress-test.js`)

Pushes the system to its limits to find breaking points.

```bash
# Run stress test
k6 run stress-test.js

# Run with more VUs
k6 run --vus 200 --duration 10m stress-test.js
```

**Test Profile:**
- Ramps up to 1000 concurrent users
- Duration: ~33 minutes
- Random endpoint selection for realistic load distribution

**Thresholds:**
- 99th percentile response time < 2000ms
- Error rate < 10%

### 3. WebSocket Load Test (`websocket-load-test.js`)

Tests WebSocket connection handling and message throughput.

```bash
# Run WebSocket test
k6 run websocket-load-test.js

# Run with custom WebSocket URL
k6 run -e WS_URL=ws://your-server:8080/ws websocket-load-test.js
```

**Test Profile:**
- Ramps up to 200 concurrent WebSocket connections
- Duration: ~6 minutes
- Tests STOMP protocol over WebSocket

**Thresholds:**
- Connection error rate < 5%
- Send error rate < 1%

## Configuration Options

| Environment Variable | Default | Description |
|---------------------|---------|-------------|
| `BASE_URL` | `http://localhost:8080/api/v1` | API base URL |
| `WS_URL` | `ws://localhost:8080/ws` | WebSocket URL |
| `AUTH_USER` | `admin` | Username for authentication |
| `AUTH_PASS` | `admin123` | Password for authentication |

## Running with Docker

If using Docker Compose:

```bash
# Start services
docker-compose up -d

# Wait for services to be ready
sleep 30

# Run load test
k6 run -e BASE_URL=http://localhost:8080/api/v1 api-load-test.js
```

## Output Formats

### JSON Output
```bash
k6 run --out json=results.json api-load-test.js
```

### HTML Report (using k6 reporter)
```bash
k6 run --out json=results.json api-load-test.js
# Then convert using k6-reporter or similar tool
```

### InfluxDB Output (for Grafana dashboards)
```bash
k6 run --out influxdb=http://localhost:8086/k6 api-load-test.js
```

## Understanding Results

### Key Metrics

| Metric | Description | Target |
|--------|-------------|--------|
| `http_req_duration` | Response time | p95 < 500ms |
| `http_req_failed` | Failed request rate | < 1% |
| `http_reqs` | Requests per second | Monitor for throughput |
| `vus` | Virtual users | Configured in stages |

### Threshold Failures

If thresholds fail, consider:
1. Checking database query performance
2. Adding caching (Redis)
3. Scaling horizontally (more instances)
4. Optimizing slow endpoints
5. Increasing connection pool sizes

## Sample Results Interpretation

```
     ✓ login status 200
     ✓ sensors list status 200
     ✓ alerts status 200

     checks.........................: 100.00% ✓ 5000  ✗ 0
     http_req_duration..............: avg=45.2ms  min=12ms  max=234ms  p(95)=89ms   p(99)=156ms
     http_reqs......................: 5000    166.67/s
```

This indicates:
- All checks passed
- Average response time of 45.2ms
- 95th percentile at 89ms (under 500ms threshold)
- Throughput of ~167 requests/second

## Troubleshooting

### Connection Refused
- Ensure backend is running on the correct port
- Check firewall settings
- Verify BASE_URL environment variable

### Authentication Failures
- Verify user credentials exist in the database
- Check if H2 database is being used (in-memory, data may reset)
- Ensure JWT secret is configured

### High Error Rates
- Check backend logs for exceptions
- Monitor database connection pool exhaustion
- Look for memory/CPU bottlenecks

## CI/CD Integration

Add to GitHub Actions:

```yaml
- name: Run Load Tests
  uses: grafana/k6-action@v0.3.0
  with:
    filename: load-tests/api-load-test.js
  env:
    BASE_URL: http://localhost:8080/api/v1
```
