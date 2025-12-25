import http from 'k6/http';
import { check, sleep, group } from 'k6';
import { Rate, Trend, Counter } from 'k6/metrics';

// Custom metrics
const errorRate = new Rate('error_rate');
const loginDuration = new Trend('login_duration');
const sensorsDuration = new Trend('sensors_duration');
const dataDuration = new Trend('data_duration');
const alertsDuration = new Trend('alerts_duration');
const successfulRequests = new Counter('successful_requests');
const failedRequests = new Counter('failed_requests');

// Test configuration
export const options = {
  stages: [
    { duration: '30s', target: 10 },   // Ramp up to 10 users
    { duration: '1m', target: 50 },    // Ramp up to 50 users
    { duration: '2m', target: 100 },   // Ramp up to 100 users
    { duration: '2m', target: 100 },   // Stay at 100 users
    { duration: '1m', target: 50 },    // Ramp down to 50 users
    { duration: '30s', target: 0 },    // Ramp down to 0 users
  ],
  thresholds: {
    http_req_duration: ['p(95)<500', 'p(99)<1000'],  // 95% under 500ms, 99% under 1s
    error_rate: ['rate<0.01'],                        // Error rate under 1%
    http_req_failed: ['rate<0.01'],                  // Failed requests under 1%
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080/api/v1';
const AUTH_USER = __ENV.AUTH_USER || 'admin';
const AUTH_PASS = __ENV.AUTH_PASS || 'admin123';

// Shared data between VUs
let authToken = '';

// Setup function - runs once per test
export function setup() {
  // Login to get auth token
  const loginRes = http.post(`${BASE_URL}/auth/login`, JSON.stringify({
    username: AUTH_USER,
    password: AUTH_PASS,
  }), {
    headers: { 'Content-Type': 'application/json' },
  });

  check(loginRes, {
    'login successful': (r) => r.status === 200,
    'has access token': (r) => r.json('accessToken') !== undefined,
  });

  if (loginRes.status === 200) {
    return { token: loginRes.json('accessToken') };
  }

  return { token: '' };
}

export default function (data) {
  const headers = {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${data.token}`,
  };

  group('Authentication', () => {
    const start = Date.now();
    const loginRes = http.post(`${BASE_URL}/auth/login`, JSON.stringify({
      username: AUTH_USER,
      password: AUTH_PASS,
    }), {
      headers: { 'Content-Type': 'application/json' },
    });

    loginDuration.add(Date.now() - start);

    const success = check(loginRes, {
      'login status 200': (r) => r.status === 200,
      'login has token': (r) => r.json('accessToken') !== undefined,
    });

    if (success) {
      successfulRequests.add(1);
      errorRate.add(0);
    } else {
      failedRequests.add(1);
      errorRate.add(1);
    }
  });

  sleep(0.5);

  group('Sensors API', () => {
    // Get all sensors
    const start = Date.now();
    const sensorsRes = http.get(`${BASE_URL}/sensors?page=0&size=20`, { headers });
    sensorsDuration.add(Date.now() - start);

    const success = check(sensorsRes, {
      'sensors list status 200': (r) => r.status === 200,
      'sensors has content': (r) => r.json('content') !== undefined,
    });

    if (success) {
      successfulRequests.add(1);
      errorRate.add(0);
    } else {
      failedRequests.add(1);
      errorRate.add(1);
    }

    // Get sensor stats
    const statsRes = http.get(`${BASE_URL}/sensors/stats`, { headers });
    check(statsRes, {
      'stats status 200': (r) => r.status === 200,
    });

    // Get sensors for map
    const mapRes = http.get(`${BASE_URL}/sensors/map`, { headers });
    check(mapRes, {
      'map sensors status 200': (r) => r.status === 200,
    });
  });

  sleep(0.5);

  group('Sensor Data API', () => {
    const start = Date.now();

    // Get historical data
    const now = new Date();
    const oneHourAgo = new Date(now.getTime() - 3600000);
    const historicalRes = http.get(
      `${BASE_URL}/data/historical?startTime=${oneHourAgo.toISOString()}&endTime=${now.toISOString()}&page=0&size=50`,
      { headers }
    );
    dataDuration.add(Date.now() - start);

    check(historicalRes, {
      'historical data status 200': (r) => r.status === 200 || r.status === 204,
    });

    // Submit sensor data (only if we have sensors)
    const sensorsRes = http.get(`${BASE_URL}/sensors?page=0&size=1`, { headers });
    if (sensorsRes.status === 200) {
      const sensors = sensorsRes.json('content');
      if (sensors && sensors.length > 0) {
        const sensorId = sensors[0].id;
        const dataPayload = {
          sensorId: sensorId,
          metricType: 'temperature',
          value: 20 + Math.random() * 15,  // Random temp between 20-35
          unit: 'celsius',
        };

        const submitRes = http.post(`${BASE_URL}/data`, JSON.stringify(dataPayload), { headers });
        check(submitRes, {
          'submit data status 201': (r) => r.status === 201,
        });
      }
    }
  });

  sleep(0.5);

  group('Alerts API', () => {
    const start = Date.now();

    // Get active alerts
    const activeAlertsRes = http.get(`${BASE_URL}/alerts/active`, { headers });
    alertsDuration.add(Date.now() - start);

    check(activeAlertsRes, {
      'active alerts status 200': (r) => r.status === 200,
    });

    // Get all alerts with pagination
    const alertsRes = http.get(`${BASE_URL}/alerts?page=0&size=20`, { headers });
    check(alertsRes, {
      'alerts list status 200': (r) => r.status === 200,
    });

    // Get alert stats
    const statsRes = http.get(`${BASE_URL}/alerts/stats`, { headers });
    check(statsRes, {
      'alert stats status 200': (r) => r.status === 200,
    });

    // Get alert rules
    const rulesRes = http.get(`${BASE_URL}/alerts/rules`, { headers });
    check(rulesRes, {
      'alert rules status 200': (r) => r.status === 200,
    });
  });

  sleep(0.5);

  group('Aggregations API', () => {
    // Get aggregation stats
    const statsRes = http.get(`${BASE_URL}/aggregations/stats`, { headers });
    check(statsRes, {
      'aggregation stats status 200': (r) => r.status === 200,
    });
  });

  sleep(0.5);

  group('Reports API', () => {
    // Get reports list
    const reportsRes = http.get(`${BASE_URL}/reports?page=0&size=10`, { headers });
    check(reportsRes, {
      'reports list status 200': (r) => r.status === 200,
    });

    // Get report types
    const typesRes = http.get(`${BASE_URL}/reports/types`, { headers });
    check(typesRes, {
      'report types status 200': (r) => r.status === 200,
    });

    // Get report formats
    const formatsRes = http.get(`${BASE_URL}/reports/formats`, { headers });
    check(formatsRes, {
      'report formats status 200': (r) => r.status === 200,
    });
  });

  sleep(1);
}

// Teardown function - runs once after all VUs finish
export function teardown(data) {
  console.log('Load test completed');
}

export function handleSummary(data) {
  return {
    'stdout': textSummary(data, { indent: '  ', enableColors: true }),
    'load-test-results.json': JSON.stringify(data, null, 2),
  };
}

// Helper function for text summary
function textSummary(data, options) {
  const metrics = data.metrics;
  let summary = '\n===== LOAD TEST SUMMARY =====\n\n';

  summary += 'HTTP Request Duration:\n';
  if (metrics.http_req_duration) {
    summary += `  - Avg: ${metrics.http_req_duration.values.avg.toFixed(2)}ms\n`;
    summary += `  - Min: ${metrics.http_req_duration.values.min.toFixed(2)}ms\n`;
    summary += `  - Max: ${metrics.http_req_duration.values.max.toFixed(2)}ms\n`;
    summary += `  - P95: ${metrics.http_req_duration.values['p(95)'].toFixed(2)}ms\n`;
    summary += `  - P99: ${metrics.http_req_duration.values['p(99)'].toFixed(2)}ms\n`;
  }

  summary += '\nRequest Counts:\n';
  if (metrics.http_reqs) {
    summary += `  - Total: ${metrics.http_reqs.values.count}\n`;
    summary += `  - Rate: ${metrics.http_reqs.values.rate.toFixed(2)}/s\n`;
  }

  summary += '\nError Rate:\n';
  if (metrics.error_rate) {
    summary += `  - Rate: ${(metrics.error_rate.values.rate * 100).toFixed(2)}%\n`;
  }

  summary += '\nThresholds:\n';
  for (const [name, threshold] of Object.entries(data.thresholds || {})) {
    summary += `  - ${name}: ${threshold.ok ? 'PASSED' : 'FAILED'}\n`;
  }

  summary += '\n=============================\n';
  return summary;
}
