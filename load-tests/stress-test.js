import http from 'k6/http';
import { check, sleep, group } from 'k6';
import { Rate, Trend, Counter } from 'k6/metrics';

// Custom metrics
const errorRate = new Rate('error_rate');
const requestDuration = new Trend('request_duration');
const successfulRequests = new Counter('successful_requests');
const failedRequests = new Counter('failed_requests');

// Stress test configuration - push system to limits
export const options = {
  stages: [
    { duration: '2m', target: 100 },    // Ramp up to 100 users
    { duration: '5m', target: 100 },    // Stay at 100 users
    { duration: '2m', target: 200 },    // Ramp up to 200 users
    { duration: '5m', target: 200 },    // Stay at 200 users
    { duration: '2m', target: 500 },    // Ramp up to 500 users (stress)
    { duration: '5m', target: 500 },    // Stay at 500 users
    { duration: '2m', target: 1000 },   // Ramp up to 1000 users (extreme stress)
    { duration: '5m', target: 1000 },   // Stay at 1000 users
    { duration: '5m', target: 0 },      // Ramp down
  ],
  thresholds: {
    http_req_duration: ['p(99)<2000'],  // 99% of requests under 2s
    http_req_failed: ['rate<0.10'],     // Failed requests under 10% (stress test allows higher)
    error_rate: ['rate<0.10'],          // Error rate under 10%
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080/api/v1';
const AUTH_USER = __ENV.AUTH_USER || 'admin';
const AUTH_PASS = __ENV.AUTH_PASS || 'admin123';

export function setup() {
  const loginRes = http.post(`${BASE_URL}/auth/login`, JSON.stringify({
    username: AUTH_USER,
    password: AUTH_PASS,
  }), {
    headers: { 'Content-Type': 'application/json' },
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

  // Randomly select an API endpoint to stress
  const endpoints = [
    { method: 'GET', url: '/sensors?page=0&size=20', name: 'Get Sensors' },
    { method: 'GET', url: '/sensors/stats', name: 'Get Sensor Stats' },
    { method: 'GET', url: '/sensors/map', name: 'Get Map Sensors' },
    { method: 'GET', url: '/alerts/active', name: 'Get Active Alerts' },
    { method: 'GET', url: '/alerts?page=0&size=20', name: 'Get Alerts' },
    { method: 'GET', url: '/alerts/stats', name: 'Get Alert Stats' },
    { method: 'GET', url: '/aggregations/stats', name: 'Get Aggregation Stats' },
    { method: 'GET', url: '/reports?page=0&size=10', name: 'Get Reports' },
  ];

  const endpoint = endpoints[Math.floor(Math.random() * endpoints.length)];

  group(endpoint.name, () => {
    const start = Date.now();
    let res;

    if (endpoint.method === 'GET') {
      res = http.get(`${BASE_URL}${endpoint.url}`, { headers });
    } else if (endpoint.method === 'POST') {
      res = http.post(`${BASE_URL}${endpoint.url}`, endpoint.body ? JSON.stringify(endpoint.body) : null, { headers });
    }

    requestDuration.add(Date.now() - start);

    const success = check(res, {
      [`${endpoint.name} status OK`]: (r) => r.status >= 200 && r.status < 400,
      [`${endpoint.name} response time < 2s`]: (r) => r.timings.duration < 2000,
    });

    if (success) {
      successfulRequests.add(1);
      errorRate.add(0);
    } else {
      failedRequests.add(1);
      errorRate.add(1);
      console.log(`Failed: ${endpoint.name} - Status: ${res.status}`);
    }
  });

  // Short sleep between requests
  sleep(0.1 + Math.random() * 0.5);
}

export function teardown(data) {
  console.log('Stress test completed');
}

export function handleSummary(data) {
  const summary = {
    test_type: 'stress_test',
    timestamp: new Date().toISOString(),
    metrics: {
      http_reqs: data.metrics.http_reqs?.values || {},
      http_req_duration: data.metrics.http_req_duration?.values || {},
      http_req_failed: data.metrics.http_req_failed?.values || {},
      error_rate: data.metrics.error_rate?.values || {},
    },
    thresholds: data.thresholds || {},
  };

  return {
    'stress-test-results.json': JSON.stringify(summary, null, 2),
    stdout: generateTextSummary(data),
  };
}

function generateTextSummary(data) {
  let summary = '\n===== STRESS TEST SUMMARY =====\n\n';

  const httpDuration = data.metrics.http_req_duration?.values;
  if (httpDuration) {
    summary += 'Response Times:\n';
    summary += `  Avg: ${httpDuration.avg?.toFixed(2) || 'N/A'}ms\n`;
    summary += `  P95: ${httpDuration['p(95)']?.toFixed(2) || 'N/A'}ms\n`;
    summary += `  P99: ${httpDuration['p(99)']?.toFixed(2) || 'N/A'}ms\n`;
    summary += `  Max: ${httpDuration.max?.toFixed(2) || 'N/A'}ms\n\n`;
  }

  const httpReqs = data.metrics.http_reqs?.values;
  if (httpReqs) {
    summary += 'Request Rate:\n';
    summary += `  Total: ${httpReqs.count || 0}\n`;
    summary += `  Rate: ${httpReqs.rate?.toFixed(2) || 'N/A'}/s\n\n`;
  }

  const errorRate = data.metrics.error_rate?.values;
  if (errorRate) {
    summary += 'Error Rate:\n';
    summary += `  Rate: ${((errorRate.rate || 0) * 100).toFixed(2)}%\n\n`;
  }

  summary += 'Threshold Results:\n';
  for (const [name, result] of Object.entries(data.thresholds || {})) {
    summary += `  ${name}: ${result.ok ? 'PASSED' : 'FAILED'}\n`;
  }

  summary += '\n================================\n';
  return summary;
}
