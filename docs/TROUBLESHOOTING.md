# Environmental Monitoring System - Troubleshooting Guide

## Table of Contents

1. [Quick Diagnostics](#quick-diagnostics)
2. [Startup Issues](#startup-issues)
3. [Authentication Problems](#authentication-problems)
4. [Database Issues](#database-issues)
5. [WebSocket Issues](#websocket-issues)
6. [Frontend Issues](#frontend-issues)
7. [Performance Problems](#performance-problems)
8. [Alert System Issues](#alert-system-issues)
9. [Report Generation Issues](#report-generation-issues)
10. [Docker & Kubernetes Issues](#docker--kubernetes-issues)
11. [Common Error Messages](#common-error-messages)
12. [Diagnostic Commands](#diagnostic-commands)

---

## Quick Diagnostics

### Health Check

```bash
# Check application health
curl -s http://localhost:8080/actuator/health | jq .

# Expected response:
# {"status":"UP","components":{"db":{"status":"UP"},"diskSpace":{"status":"UP"}}}
```

### Service Status

```bash
# Check if backend is running
curl -s http://localhost:8080/actuator/info

# Check if frontend is accessible
curl -s http://localhost:5000

# Check database connectivity
curl -s http://localhost:8080/actuator/health/db
```

### Log Quick Check

```bash
# Last 50 error lines
grep -i "error\|exception" /var/log/envmonitor/application.log | tail -50

# Recent startup log
grep -i "started\|failed" /var/log/envmonitor/application.log | tail -10
```

---

## Startup Issues

### Issue: Application Fails to Start

**Symptoms:**
- Application exits immediately
- "Port already in use" error
- "Bean creation exception"

**Solutions:**

1. **Port Conflict**
   ```bash
   # Find process using port 8080
   netstat -tlnp | grep 8080
   # or on Windows
   netstat -ano | findstr :8080

   # Kill the process
   kill -9 <PID>
   # or on Windows
   taskkill /F /PID <PID>
   ```

2. **Database Not Available**
   ```bash
   # Check if PostgreSQL is running
   systemctl status postgresql

   # Start PostgreSQL
   systemctl start postgresql

   # For H2 development, use h2 profile
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
   ```

3. **Missing Environment Variables**
   ```bash
   # Check required variables
   echo $DB_PASSWORD
   echo $JWT_SECRET

   # Set missing variables
   export DB_PASSWORD=your_password
   export JWT_SECRET=$(openssl rand -base64 64)
   ```

4. **Java Version Mismatch**
   ```bash
   # Check Java version (requires 17+)
   java -version

   # Set JAVA_HOME
   export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
   ```

### Issue: Application Starts but Crashes

**Symptoms:**
- Application starts then stops
- Out of memory errors

**Solutions:**

1. **Increase Heap Size**
   ```bash
   export JAVA_OPTS="-Xms512m -Xmx2g"
   ./mvnw spring-boot:run
   ```

2. **Check Disk Space**
   ```bash
   df -h
   # Clear temp files if needed
   rm -rf /tmp/tomcat.*
   ```

---

## Authentication Problems

### Issue: Cannot Login

**Symptoms:**
- "Invalid credentials" error
- Login page keeps reloading

**Solutions:**

1. **Verify Credentials**
   ```bash
   # Test with curl
   curl -X POST http://localhost:8080/api/v1/auth/login \
     -H "Content-Type: application/json" \
     -d '{"usernameOrEmail":"admin","password":"admin123"}'
   ```

2. **Check Account Status**
   ```sql
   -- Check if account is locked
   SELECT username, enabled, account_non_locked, failed_login_attempts
   FROM users WHERE username = 'admin';

   -- Unlock account
   UPDATE users SET account_non_locked = true,
                    failed_login_attempts = 0,
                    lock_time = NULL
   WHERE username = 'admin';
   ```

3. **Reset Password**
   ```sql
   -- Generate BCrypt hash for 'newpassword123'
   -- Use online BCrypt generator or Java code
   UPDATE users SET password = '$2a$10$...' WHERE username = 'admin';
   ```

### Issue: Token Expired / Invalid

**Symptoms:**
- "401 Unauthorized" errors
- "Token expired" message

**Solutions:**

1. **Clear Browser Storage**
   - Open Developer Tools (F12)
   - Go to Application > Local Storage
   - Delete all items
   - Refresh and login again

2. **Check JWT Configuration**
   ```properties
   # Increase token expiration (24 hours in ms)
   jwt.expiration=86400000
   ```

3. **Verify System Clock**
   ```bash
   # Sync system time
   timedatectl set-ntp true
   ```

---

## Database Issues

### Issue: Cannot Connect to Database

**Symptoms:**
- "Connection refused" error
- "Database does not exist"

**Solutions:**

1. **Verify Database is Running**
   ```bash
   # PostgreSQL
   pg_isready -h localhost -p 5432

   # Check service
   systemctl status postgresql
   ```

2. **Test Connection**
   ```bash
   psql -h localhost -U envmonitor -d environmental_monitoring
   # Enter password when prompted
   ```

3. **Check Configuration**
   ```properties
   # Verify in application.properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/environmental_monitoring
   spring.datasource.username=envmonitor
   spring.datasource.password=${DB_PASSWORD}
   ```

4. **Create Database if Missing**
   ```sql
   CREATE DATABASE environmental_monitoring;
   CREATE USER envmonitor WITH ENCRYPTED PASSWORD 'password';
   GRANT ALL PRIVILEGES ON DATABASE environmental_monitoring TO envmonitor;
   ```

### Issue: Connection Pool Exhausted

**Symptoms:**
- "Unable to acquire connection" error
- Slow queries
- Timeouts

**Solutions:**

1. **Check Connection Pool Status**
   ```bash
   curl http://localhost:8080/actuator/metrics/hikaricp.connections
   ```

2. **Increase Pool Size**
   ```properties
   spring.datasource.hikari.maximum-pool-size=30
   spring.datasource.hikari.minimum-idle=10
   ```

3. **Find Connection Leaks**
   ```properties
   # Enable leak detection
   spring.datasource.hikari.leak-detection-threshold=60000
   ```

### Issue: Slow Queries

**Symptoms:**
- Dashboard loads slowly
- API timeouts

**Solutions:**

1. **Enable Query Logging**
   ```properties
   spring.jpa.show-sql=true
   logging.level.org.hibernate.SQL=DEBUG
   logging.level.org.hibernate.type.descriptor.sql.BasicBinder=TRACE
   ```

2. **Check Missing Indexes**
   ```sql
   -- Find slow queries
   SELECT query, calls, mean_time
   FROM pg_stat_statements
   ORDER BY mean_time DESC LIMIT 10;
   ```

3. **Run Vacuum**
   ```sql
   VACUUM ANALYZE sensor_data;
   VACUUM ANALYZE alerts;
   ```

---

## WebSocket Issues

### Issue: WebSocket Not Connecting

**Symptoms:**
- Real-time updates not working
- Console shows "WebSocket connection failed"

**Solutions:**

1. **Check WebSocket Endpoint**
   ```javascript
   // In browser console
   var socket = new WebSocket('ws://localhost:8080/ws');
   socket.onopen = () => console.log('Connected');
   socket.onerror = (e) => console.log('Error:', e);
   ```

2. **Verify CORS Configuration**
   ```java
   // In WebSocketConfig.java
   registry.addEndpoint("/ws")
       .setAllowedOrigins("*")  // Or specific origins
       .withSockJS();
   ```

3. **Check Proxy Configuration (Nginx)**
   ```nginx
   location /ws {
       proxy_pass http://backend:8080;
       proxy_http_version 1.1;
       proxy_set_header Upgrade $http_upgrade;
       proxy_set_header Connection "upgrade";
       proxy_set_header Host $host;
       proxy_read_timeout 86400;
   }
   ```

4. **Firewall Check**
   ```bash
   # Allow WebSocket port
   ufw allow 8080/tcp
   ```

### Issue: WebSocket Disconnects Frequently

**Symptoms:**
- Connection drops after a few minutes
- "Connection lost" messages

**Solutions:**

1. **Increase Timeout**
   ```nginx
   # Nginx configuration
   proxy_read_timeout 86400;
   proxy_send_timeout 86400;
   ```

2. **Enable Heartbeat**
   ```javascript
   // SockJS automatically handles heartbeats
   // Verify server sends heartbeats every 25 seconds
   ```

---

## Frontend Issues

### Issue: Page Not Loading

**Symptoms:**
- Blank page
- "Cannot GET /" error

**Solutions:**

1. **Check Frontend Server**
   ```bash
   # Start frontend
   cd frontend
   python -m http.server 5000
   ```

2. **Check Network Tab**
   - Open Developer Tools (F12)
   - Go to Network tab
   - Look for failed requests (red)

3. **Clear Cache**
   - Chrome: Ctrl+Shift+Delete
   - Select "Cached images and files"
   - Clear data

### Issue: Charts Not Displaying

**Symptoms:**
- Empty chart areas
- "Chart.js not defined" error

**Solutions:**

1. **Check CDN Availability**
   ```html
   <!-- Verify Chart.js loads -->
   <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.0/dist/chart.umd.min.js"></script>
   ```

2. **Check Console Errors**
   - Open Developer Tools (F12)
   - Go to Console tab
   - Look for JavaScript errors

3. **Fallback to Local Files**
   - Download Chart.js locally
   - Update script src to local path

### Issue: Map Not Showing

**Symptoms:**
- Gray/empty map area
- "Leaflet is not defined"

**Solutions:**

1. **Check Leaflet CDN**
   ```html
   <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
   <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
   ```

2. **Check Coordinates**
   - Verify sensors have valid lat/lng
   - Lat: -90 to 90
   - Lng: -180 to 180

3. **Internet Connection**
   - Map tiles require internet
   - Check if external resources are blocked

---

## Performance Problems

### Issue: Slow Dashboard Loading

**Symptoms:**
- Dashboard takes >5 seconds to load
- API requests timeout

**Solutions:**

1. **Enable Caching**
   ```properties
   spring.cache.type=caffeine
   spring.cache.caffeine.spec=maximumSize=1000,expireAfterWrite=300s
   ```

2. **Optimize Database Queries**
   ```sql
   -- Add missing indexes
   CREATE INDEX idx_sensor_data_timestamp ON sensor_data(recorded_at DESC);
   CREATE INDEX idx_alerts_status ON alerts(status);
   ```

3. **Reduce Data Volume**
   - Use pagination for large datasets
   - Limit default time ranges

4. **Enable Compression**
   ```properties
   server.compression.enabled=true
   server.compression.mime-types=application/json,text/html,text/plain
   ```

### Issue: High Memory Usage

**Symptoms:**
- OutOfMemoryError
- Application becomes unresponsive

**Solutions:**

1. **Analyze Heap Dump**
   ```bash
   # Generate heap dump
   jmap -dump:format=b,file=heapdump.hprof <PID>

   # Analyze with Eclipse MAT or VisualVM
   ```

2. **Tune GC**
   ```bash
   JAVA_OPTS="-XX:+UseG1GC -XX:MaxGCPauseMillis=200"
   ```

3. **Limit Query Results**
   ```java
   // Use pagination
   Pageable pageable = PageRequest.of(0, 100);
   ```

---

## Alert System Issues

### Issue: Alerts Not Triggering

**Symptoms:**
- Rules exist but no alerts generated
- Data exceeds thresholds but no notifications

**Solutions:**

1. **Verify Rule is Enabled**
   ```sql
   SELECT * FROM alert_rules WHERE enabled = true;
   ```

2. **Check Cooldown Period**
   ```sql
   -- Rule might be in cooldown
   SELECT name, cooldown_minutes, last_triggered_at
   FROM alert_rules;
   ```

3. **Verify Data Submission**
   ```bash
   # Check if data is being received
   curl http://localhost:8080/api/v1/sensors/1/data/latest
   ```

4. **Check Alert Service Logs**
   ```bash
   grep -i "alert\|rule" /var/log/envmonitor/application.log | tail -50
   ```

### Issue: Too Many Alerts

**Symptoms:**
- Alert flood
- Same alert repeated many times

**Solutions:**

1. **Increase Cooldown**
   ```sql
   UPDATE alert_rules SET cooldown_minutes = 30 WHERE id = 1;
   ```

2. **Adjust Thresholds**
   - Review threshold values
   - Consider using consecutive readings

---

## Report Generation Issues

### Issue: Report Stuck in "Generating"

**Symptoms:**
- Report status never changes to "Completed"
- Download not available

**Solutions:**

1. **Check Async Executor**
   ```properties
   spring.task.execution.pool.core-size=5
   spring.task.execution.pool.max-size=10
   ```

2. **Check Report Storage Path**
   ```bash
   # Verify directory exists and is writable
   ls -la /path/to/reports/
   mkdir -p /path/to/reports
   chmod 755 /path/to/reports
   ```

3. **Check Logs for Errors**
   ```bash
   grep -i "report" /var/log/envmonitor/application.log | tail -100
   ```

### Issue: Report Download Fails

**Symptoms:**
- 404 error when downloading
- Empty file downloaded

**Solutions:**

1. **Verify File Exists**
   ```bash
   ls -la /path/to/reports/*.pdf
   ```

2. **Check File Permissions**
   ```bash
   chmod 644 /path/to/reports/*.pdf
   ```

---

## Docker & Kubernetes Issues

### Issue: Container Won't Start

**Symptoms:**
- Container exits immediately
- "Container exited with code 1"

**Solutions:**

1. **Check Logs**
   ```bash
   docker logs <container_id>
   docker-compose logs backend
   ```

2. **Verify Environment Variables**
   ```bash
   docker exec <container_id> env | grep DB
   ```

3. **Check Dependencies**
   ```bash
   # Ensure database is ready
   docker-compose up -d postgres
   sleep 10
   docker-compose up -d backend
   ```

### Issue: Kubernetes Pod CrashLoopBackOff

**Symptoms:**
- Pod status shows CrashLoopBackOff
- Pod restarts repeatedly

**Solutions:**

1. **Check Pod Logs**
   ```bash
   kubectl logs <pod-name> -n environmental-monitoring
   kubectl logs <pod-name> -n environmental-monitoring --previous
   ```

2. **Check Events**
   ```bash
   kubectl describe pod <pod-name> -n environmental-monitoring
   ```

3. **Verify ConfigMap and Secrets**
   ```bash
   kubectl get configmap -n environmental-monitoring
   kubectl get secrets -n environmental-monitoring
   ```

---

## Common Error Messages

### "Connection refused"
- **Cause**: Service not running or wrong port
- **Fix**: Start the service, verify port configuration

### "Access Denied"
- **Cause**: Missing permissions or invalid credentials
- **Fix**: Check user permissions, verify credentials

### "Entity not found"
- **Cause**: Requested resource doesn't exist
- **Fix**: Verify ID is correct, check if data exists

### "Invalid JWT token"
- **Cause**: Token expired or malformed
- **Fix**: Login again to get new token

### "Maximum pool size reached"
- **Cause**: Too many database connections
- **Fix**: Increase pool size, check for leaks

### "Request timeout"
- **Cause**: Operation took too long
- **Fix**: Optimize query, increase timeout

---

## Diagnostic Commands

### System Health

```bash
# Application health
curl -s http://localhost:8080/actuator/health | jq .

# Memory usage
curl -s http://localhost:8080/actuator/metrics/jvm.memory.used | jq .

# Active threads
curl -s http://localhost:8080/actuator/metrics/jvm.threads.live | jq .

# HTTP request stats
curl -s http://localhost:8080/actuator/metrics/http.server.requests | jq .
```

### Database

```bash
# Connection pool status
curl -s http://localhost:8080/actuator/metrics/hikaricp.connections.active | jq .

# Pending connections
curl -s http://localhost:8080/actuator/metrics/hikaricp.connections.pending | jq .
```

### Logs

```bash
# Recent errors
grep -i "error" /var/log/envmonitor/application.log | tail -20

# Exceptions with stack trace
grep -A 10 "Exception" /var/log/envmonitor/application.log | tail -50

# Slow queries (if SQL logging enabled)
grep "Executed in" /var/log/envmonitor/application.log | tail -20
```

---

## Getting Help

If you cannot resolve the issue:

1. **Collect Information**
   - Application version
   - Error message (exact text)
   - Steps to reproduce
   - Relevant log entries

2. **Check Documentation**
   - [User Manual](USER_MANUAL.md)
   - [Administrator Guide](ADMINISTRATOR_GUIDE.md)
   - [API Documentation](http://localhost:8080/swagger-ui.html)

3. **Report Issue**
   - Create GitHub issue with collected information
   - Include environment details (OS, Java version, browser)

---

*Last Updated: December 2024*
*Version: 1.0.0*
