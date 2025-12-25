import http from 'k6/http';
import ws from 'k6/ws';
import { check, sleep } from 'k6';
import { Rate, Counter } from 'k6/metrics';

// Custom metrics
const wsConnectErrors = new Rate('ws_connect_errors');
const wsMessages = new Counter('ws_messages_received');
const wsSendErrors = new Rate('ws_send_errors');

// Test configuration for WebSocket load testing
export const options = {
  stages: [
    { duration: '20s', target: 50 },    // Ramp up to 50 connections
    { duration: '1m', target: 100 },    // Ramp up to 100 connections
    { duration: '2m', target: 200 },    // Ramp up to 200 connections
    { duration: '2m', target: 200 },    // Stay at 200 connections
    { duration: '30s', target: 0 },     // Ramp down
  ],
  thresholds: {
    ws_connect_errors: ['rate<0.05'],   // Connection errors under 5%
    ws_send_errors: ['rate<0.01'],      // Send errors under 1%
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const WS_URL = __ENV.WS_URL || 'ws://localhost:8080/ws';
const AUTH_USER = __ENV.AUTH_USER || 'admin';
const AUTH_PASS = __ENV.AUTH_PASS || 'admin123';

export function setup() {
  // Login to get auth token
  const loginRes = http.post(`${BASE_URL}/api/v1/auth/login`, JSON.stringify({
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
  // Note: k6 WebSocket support for STOMP over SockJS requires special handling
  // This is a simplified WebSocket test - full STOMP testing may require custom extension

  const url = `${WS_URL}/websocket`;

  const res = ws.connect(url, {}, function (socket) {
    socket.on('open', function () {
      console.log('WebSocket connected');
      wsConnectErrors.add(0);

      // Subscribe to topics using STOMP-like messages
      const connectFrame = 'CONNECT\naccept-version:1.2\nhost:localhost\n\n\x00';
      socket.send(connectFrame);

      // Subscribe to sensor data topic
      const subscribeFrame = 'SUBSCRIBE\nid:sub-0\ndestination:/topic/sensor-data\n\n\x00';
      socket.send(subscribeFrame);

      // Subscribe to alerts topic
      const subscribeAlerts = 'SUBSCRIBE\nid:sub-1\ndestination:/topic/alerts\n\n\x00';
      socket.send(subscribeAlerts);
    });

    socket.on('message', function (message) {
      wsMessages.add(1);
      console.log('Received message:', message.substring(0, 100));
    });

    socket.on('error', function (e) {
      console.log('WebSocket error:', e);
      wsSendErrors.add(1);
    });

    socket.on('close', function () {
      console.log('WebSocket closed');
    });

    // Keep connection alive for test duration
    socket.setTimeout(function () {
      // Send heartbeat/ping
      const heartbeat = '\n';
      socket.send(heartbeat);
    }, 25000);

    // Close after some time
    socket.setTimeout(function () {
      socket.close();
    }, 60000);
  });

  check(res, {
    'WebSocket connection successful': (r) => r && r.status === 101,
  });

  if (!res || res.status !== 101) {
    wsConnectErrors.add(1);
  }

  sleep(1);
}

export function teardown(data) {
  console.log('WebSocket load test completed');
}
