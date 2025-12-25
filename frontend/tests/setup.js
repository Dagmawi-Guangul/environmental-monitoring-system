/**
 * Jest Test Setup
 * Configures the test environment with browser-like globals
 */

// Mock localStorage
const localStorageMock = (() => {
  let store = {};
  return {
    getItem: jest.fn((key) => store[key] || null),
    setItem: jest.fn((key, value) => {
      store[key] = String(value);
    }),
    removeItem: jest.fn((key) => {
      delete store[key];
    }),
    clear: jest.fn(() => {
      store = {};
    }),
    get length() {
      return Object.keys(store).length;
    },
    key: jest.fn((index) => Object.keys(store)[index] || null),
  };
})();

Object.defineProperty(window, 'localStorage', {
  value: localStorageMock,
});

// Mock sessionStorage
Object.defineProperty(window, 'sessionStorage', {
  value: localStorageMock,
});

// Mock fetch
global.fetch = jest.fn(() =>
  Promise.resolve({
    ok: true,
    json: () => Promise.resolve({}),
    text: () => Promise.resolve(''),
  })
);

// Mock WebSocket
class MockWebSocket {
  constructor(url) {
    this.url = url;
    this.readyState = 0;
    this.onopen = null;
    this.onclose = null;
    this.onmessage = null;
    this.onerror = null;
  }

  send(data) {
    // Mock send
  }

  close() {
    this.readyState = 3;
    if (this.onclose) {
      this.onclose({ code: 1000, reason: 'Normal closure' });
    }
  }

  // Simulate connection
  simulateOpen() {
    this.readyState = 1;
    if (this.onopen) {
      this.onopen({});
    }
  }

  simulateMessage(data) {
    if (this.onmessage) {
      this.onmessage({ data });
    }
  }

  simulateError(error) {
    if (this.onerror) {
      this.onerror(error);
    }
  }
}

global.WebSocket = MockWebSocket;

// Mock SockJS
global.SockJS = jest.fn(() => new MockWebSocket('mock-url'));

// Mock Stomp
global.Stomp = {
  over: jest.fn(() => ({
    connect: jest.fn((headers, onConnect, onError) => {
      setTimeout(() => onConnect({ body: '{}' }), 0);
    }),
    disconnect: jest.fn(),
    subscribe: jest.fn(() => ({ id: 'sub-1' })),
    send: jest.fn(),
  })),
};

// Mock Notification API
class MockNotification {
  constructor(title, options = {}) {
    this.title = title;
    this.body = options.body || '';
    this.tag = options.tag || '';
    this.data = options.data || {};
    this.onclick = null;
    this.onclose = null;
  }

  close() {
    if (this.onclose) {
      this.onclose();
    }
  }

  static permission = 'granted';
  static requestPermission = jest.fn(() => Promise.resolve('granted'));
}

global.Notification = MockNotification;

// Mock navigator.serviceWorker
Object.defineProperty(navigator, 'serviceWorker', {
  value: {
    register: jest.fn(() => Promise.resolve({ scope: '/' })),
    ready: Promise.resolve({ active: { state: 'activated' } }),
    controller: null,
    addEventListener: jest.fn(),
    getRegistration: jest.fn(() => Promise.resolve(null)),
  },
  writable: true,
});

// Mock Chart.js
global.Chart = jest.fn().mockImplementation(() => ({
  destroy: jest.fn(),
  update: jest.fn(),
  data: { labels: [], datasets: [] },
  options: {},
}));

// Mock Leaflet
global.L = {
  map: jest.fn(() => ({
    setView: jest.fn().mockReturnThis(),
    addLayer: jest.fn().mockReturnThis(),
    removeLayer: jest.fn().mockReturnThis(),
    fitBounds: jest.fn().mockReturnThis(),
    on: jest.fn().mockReturnThis(),
  })),
  tileLayer: jest.fn(() => ({
    addTo: jest.fn().mockReturnThis(),
  })),
  marker: jest.fn(() => ({
    addTo: jest.fn().mockReturnThis(),
    bindPopup: jest.fn().mockReturnThis(),
    setLatLng: jest.fn().mockReturnThis(),
  })),
  layerGroup: jest.fn(() => ({
    addTo: jest.fn().mockReturnThis(),
    clearLayers: jest.fn().mockReturnThis(),
    addLayer: jest.fn().mockReturnThis(),
  })),
  markerClusterGroup: jest.fn(() => ({
    addTo: jest.fn().mockReturnThis(),
    clearLayers: jest.fn().mockReturnThis(),
    addLayer: jest.fn().mockReturnThis(),
  })),
  heatLayer: jest.fn(() => ({
    addTo: jest.fn().mockReturnThis(),
    setLatLngs: jest.fn().mockReturnThis(),
  })),
  icon: jest.fn(() => ({})),
  divIcon: jest.fn(() => ({})),
  latLngBounds: jest.fn(() => ({
    extend: jest.fn().mockReturnThis(),
    isValid: jest.fn(() => true),
  })),
};

// Reset mocks before each test
beforeEach(() => {
  jest.clearAllMocks();
  localStorageMock.clear();
  fetch.mockClear();
});

// Console error suppression for expected errors
const originalError = console.error;
beforeAll(() => {
  console.error = (...args) => {
    if (
      typeof args[0] === 'string' &&
      (args[0].includes('Warning:') || args[0].includes('Test error'))
    ) {
      return;
    }
    originalError.call(console, ...args);
  };
});

afterAll(() => {
  console.error = originalError;
});
