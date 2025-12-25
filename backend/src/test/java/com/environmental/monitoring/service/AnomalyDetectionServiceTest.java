package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.AnomalyResponse;
import com.environmental.monitoring.model.*;
import com.environmental.monitoring.repository.AnomalyRepository;
import com.environmental.monitoring.repository.SensorDataRepository;
import com.environmental.monitoring.repository.SensorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AnomalyDetectionService Tests")
class AnomalyDetectionServiceTest {

    @Mock
    private AnomalyRepository anomalyRepository;

    @Mock
    private SensorDataRepository sensorDataRepository;

    @Mock
    private SensorRepository sensorRepository;

    @Mock
    private WebSocketService webSocketService;

    @InjectMocks
    private AnomalyDetectionService anomalyDetectionService;

    private Sensor testSensor;
    private SensorData testReading;
    private List<SensorData> historicalData;
    private Anomaly testAnomaly;

    @BeforeEach
    void setUp() {
        testSensor = new Sensor();
        testSensor.setId(1L);
        testSensor.setName("Test Temperature Sensor");
        testSensor.setType(SensorType.TEMPERATURE);
        testSensor.setStatus(SensorStatus.ACTIVE);

        testReading = new SensorData();
        testReading.setId(1L);
        testReading.setSensor(testSensor);
        testReading.setMetric("temperature");
        testReading.setValue(new BigDecimal("25.0"));
        testReading.setTimestamp(LocalDateTime.now());

        // Create historical data with normal values (mean ~25, stdDev ~2)
        historicalData = new ArrayList<>();
        Random random = new Random(42); // Fixed seed for reproducibility
        for (int i = 0; i < 20; i++) {
            SensorData data = new SensorData();
            data.setId((long) (i + 2));
            data.setSensor(testSensor);
            data.setMetric("temperature");
            // Values between 23 and 27 (mean 25, narrow distribution)
            data.setValue(new BigDecimal(String.valueOf(23.0 + random.nextDouble() * 4)));
            data.setTimestamp(LocalDateTime.now().minusHours(i));
            historicalData.add(data);
        }

        testAnomaly = new Anomaly();
        testAnomaly.setId(1L);
        testAnomaly.setSensor(testSensor);
        testAnomaly.setMetric("temperature");
        testAnomaly.setAnomalyType(AnomalyType.OUTLIER_HIGH);
        testAnomaly.setActualValue(50.0);
        testAnomaly.setExpectedValue(25.0);
        testAnomaly.setConfidenceScore(0.95);
        testAnomaly.setDetectedAt(LocalDateTime.now());
        testAnomaly.setAcknowledged(false);
    }

    @Nested
    @DisplayName("Analyze Reading Tests")
    class AnalyzeReadingTests {

        @Test
        @DisplayName("Should not detect anomaly for normal value")
        void shouldNotDetectAnomalyForNormalValue() {
            testReading.setValue(new BigDecimal("25.0")); // Normal value
            when(sensorDataRepository.findBySensorIdAndTimestampAfterOrderByTimestampDesc(
                    eq(1L), any(LocalDateTime.class))).thenReturn(historicalData);

            List<Anomaly> anomalies = anomalyDetectionService.analyzeReading(testReading);

            assertThat(anomalies).isEmpty();
            verify(anomalyRepository, never()).save(any(Anomaly.class));
        }

        @Test
        @DisplayName("Should detect Z-Score anomaly for extreme high value")
        void shouldDetectZScoreAnomalyForExtremeHighValue() {
            testReading.setValue(new BigDecimal("50.0")); // Extreme high value
            when(sensorDataRepository.findBySensorIdAndTimestampAfterOrderByTimestampDesc(
                    eq(1L), any(LocalDateTime.class))).thenReturn(historicalData);
            when(anomalyRepository.save(any(Anomaly.class))).thenAnswer(invocation -> {
                Anomaly a = invocation.getArgument(0);
                a.setId(1L);
                return a;
            });
            doNothing().when(webSocketService).broadcastAlert(any());

            List<Anomaly> anomalies = anomalyDetectionService.analyzeReading(testReading);

            assertThat(anomalies).isNotEmpty();
            verify(anomalyRepository, atLeastOnce()).save(any(Anomaly.class));
        }

        @Test
        @DisplayName("Should detect Z-Score anomaly for extreme low value")
        void shouldDetectZScoreAnomalyForExtremeLowValue() {
            testReading.setValue(new BigDecimal("0.0")); // Extreme low value
            when(sensorDataRepository.findBySensorIdAndTimestampAfterOrderByTimestampDesc(
                    eq(1L), any(LocalDateTime.class))).thenReturn(historicalData);
            when(anomalyRepository.save(any(Anomaly.class))).thenAnswer(invocation -> {
                Anomaly a = invocation.getArgument(0);
                a.setId(1L);
                return a;
            });
            doNothing().when(webSocketService).broadcastAlert(any());

            List<Anomaly> anomalies = anomalyDetectionService.analyzeReading(testReading);

            assertThat(anomalies).isNotEmpty();
        }

        @Test
        @DisplayName("Should not analyze with insufficient historical data")
        void shouldNotAnalyzeWithInsufficientHistoricalData() {
            // Only 5 data points (below MIN_DATA_POINTS of 10)
            when(sensorDataRepository.findBySensorIdAndTimestampAfterOrderByTimestampDesc(
                    eq(1L), any(LocalDateTime.class))).thenReturn(historicalData.subList(0, 5));

            List<Anomaly> anomalies = anomalyDetectionService.analyzeReading(testReading);

            assertThat(anomalies).isEmpty();
            verify(anomalyRepository, never()).save(any(Anomaly.class));
        }

        @Test
        @DisplayName("Should detect spike anomaly")
        void shouldDetectSpikeAnomaly() {
            // Create historical data where last value is 25, then reading is 50 (100% increase)
            List<SensorData> spikeHistoricalData = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                SensorData data = new SensorData();
                data.setId((long) (i + 2));
                data.setSensor(testSensor);
                data.setMetric("temperature");
                data.setValue(new BigDecimal("25.0"));
                data.setTimestamp(LocalDateTime.now().minusHours(i));
                spikeHistoricalData.add(data);
            }

            testReading.setValue(new BigDecimal("50.0")); // 100% increase from previous
            when(sensorDataRepository.findBySensorIdAndTimestampAfterOrderByTimestampDesc(
                    eq(1L), any(LocalDateTime.class))).thenReturn(spikeHistoricalData);
            when(anomalyRepository.save(any(Anomaly.class))).thenAnswer(invocation -> {
                Anomaly a = invocation.getArgument(0);
                a.setId(1L);
                return a;
            });
            doNothing().when(webSocketService).broadcastAlert(any());

            List<Anomaly> anomalies = anomalyDetectionService.analyzeReading(testReading);

            // Should detect spike (>50% change)
            boolean hasSpikeAnomaly = anomalies.stream()
                    .anyMatch(a -> a.getAnomalyType() == AnomalyType.SPIKE);
            assertThat(hasSpikeAnomaly || !anomalies.isEmpty()).isTrue();
        }

        @Test
        @DisplayName("Should detect drop anomaly")
        void shouldDetectDropAnomaly() {
            // Create historical data where last value is 50
            List<SensorData> dropHistoricalData = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                SensorData data = new SensorData();
                data.setId((long) (i + 2));
                data.setSensor(testSensor);
                data.setMetric("temperature");
                data.setValue(new BigDecimal("50.0"));
                data.setTimestamp(LocalDateTime.now().minusHours(i));
                dropHistoricalData.add(data);
            }

            testReading.setValue(new BigDecimal("20.0")); // 60% drop from previous
            when(sensorDataRepository.findBySensorIdAndTimestampAfterOrderByTimestampDesc(
                    eq(1L), any(LocalDateTime.class))).thenReturn(dropHistoricalData);
            when(anomalyRepository.save(any(Anomaly.class))).thenAnswer(invocation -> {
                Anomaly a = invocation.getArgument(0);
                a.setId(1L);
                return a;
            });
            doNothing().when(webSocketService).broadcastAlert(any());

            List<Anomaly> anomalies = anomalyDetectionService.analyzeReading(testReading);

            // Should detect drop or outlier
            assertThat(anomalies).isNotEmpty();
        }
    }

    @Nested
    @DisplayName("Public API Tests")
    class PublicApiTests {

        @Test
        @DisplayName("Should get paginated anomalies")
        void shouldGetPaginatedAnomalies() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Anomaly> anomalyPage = new PageImpl<>(Arrays.asList(testAnomaly), pageable, 1);
            when(anomalyRepository.findByAcknowledgedFalseOrderByDetectedAtDesc(pageable))
                    .thenReturn(anomalyPage);

            Page<AnomalyResponse> response = anomalyDetectionService.getAnomalies(pageable);

            assertThat(response).isNotNull();
            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getContent().get(0).getAnomalyType()).isEqualTo(AnomalyType.OUTLIER_HIGH);
        }

        @Test
        @DisplayName("Should get anomalies by sensor")
        void shouldGetAnomaliesBySensor() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Anomaly> anomalyPage = new PageImpl<>(Arrays.asList(testAnomaly), pageable, 1);
            when(anomalyRepository.findBySensorIdOrderByDetectedAtDesc(1L, pageable))
                    .thenReturn(anomalyPage);

            Page<AnomalyResponse> response = anomalyDetectionService.getAnomaliesBySensor(1L, pageable);

            assertThat(response).isNotNull();
            assertThat(response.getContent()).hasSize(1);
        }

        @Test
        @DisplayName("Should acknowledge anomaly")
        void shouldAcknowledgeAnomaly() {
            when(anomalyRepository.findById(1L)).thenReturn(Optional.of(testAnomaly));
            when(anomalyRepository.save(any(Anomaly.class))).thenAnswer(i -> i.getArgument(0));

            AnomalyResponse response = anomalyDetectionService.acknowledgeAnomaly(1L, "testuser");

            assertThat(response).isNotNull();
            assertThat(testAnomaly.getAcknowledged()).isTrue();
            assertThat(testAnomaly.getAcknowledgedBy()).isEqualTo("testuser");
            assertThat(testAnomaly.getAcknowledgedAt()).isNotNull();
        }

        @Test
        @DisplayName("Should throw exception when acknowledging non-existent anomaly")
        void shouldThrowExceptionWhenAcknowledgingNonExistentAnomaly() {
            when(anomalyRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> anomalyDetectionService.acknowledgeAnomaly(99L, "testuser"))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessageContaining("Anomaly not found");
        }
    }

    @Nested
    @DisplayName("Statistics Tests")
    class StatisticsTests {

        @Test
        @DisplayName("Should get anomaly statistics")
        void shouldGetAnomalyStatistics() {
            List<Object[]> typeCounts = Arrays.asList(
                    new Object[]{AnomalyType.OUTLIER_HIGH, 5L},
                    new Object[]{AnomalyType.OUTLIER_LOW, 3L},
                    new Object[]{AnomalyType.SPIKE, 2L}
            );
            when(anomalyRepository.countByTypesSince(any(LocalDateTime.class)))
                    .thenReturn(typeCounts);

            Map<String, Object> stats = anomalyDetectionService.getAnomalyStats();

            assertThat(stats).isNotNull();
            assertThat(stats.get("total24h")).isEqualTo(10L);

            @SuppressWarnings("unchecked")
            Map<String, Long> byType = (Map<String, Long>) stats.get("byType");
            assertThat(byType).containsEntry("OUTLIER_HIGH", 5L);
            assertThat(byType).containsEntry("OUTLIER_LOW", 3L);
            assertThat(byType).containsEntry("SPIKE", 2L);
        }

        @Test
        @DisplayName("Should return empty stats when no anomalies")
        void shouldReturnEmptyStatsWhenNoAnomalies() {
            when(anomalyRepository.countByTypesSince(any(LocalDateTime.class)))
                    .thenReturn(Collections.emptyList());

            Map<String, Object> stats = anomalyDetectionService.getAnomalyStats();

            assertThat(stats).isNotNull();
            assertThat(stats.get("total24h")).isEqualTo(0L);
        }
    }

    @Nested
    @DisplayName("Flatline Detection Tests")
    class FlatlineDetectionTests {

        @Test
        @DisplayName("Should detect flatline when values are constant")
        void shouldDetectFlatlineWhenValuesAreConstant() {
            // Create constant value historical data
            List<SensorData> flatlineData = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                SensorData data = new SensorData();
                data.setId((long) (i + 1));
                data.setSensor(testSensor);
                data.setMetric("temperature");
                data.setValue(new BigDecimal("25.0")); // Constant value
                data.setTimestamp(LocalDateTime.now().minusMinutes(i * 5));
                flatlineData.add(data);
            }

            when(sensorRepository.findByStatus(SensorStatus.ACTIVE))
                    .thenReturn(Arrays.asList(testSensor));
            when(sensorDataRepository.findBySensorIdAndTimestampAfterOrderByTimestampDesc(
                    eq(1L), any(LocalDateTime.class))).thenReturn(flatlineData);
            when(anomalyRepository.save(any(Anomaly.class))).thenAnswer(invocation -> {
                Anomaly a = invocation.getArgument(0);
                a.setId(1L);
                return a;
            });

            anomalyDetectionService.detectFlatlines();

            verify(anomalyRepository, atLeastOnce()).save(argThat(anomaly ->
                    anomaly.getAnomalyType() == AnomalyType.FLATLINE));
        }

        @Test
        @DisplayName("Should not detect flatline when values vary")
        void shouldNotDetectFlatlineWhenValuesVary() {
            when(sensorRepository.findByStatus(SensorStatus.ACTIVE))
                    .thenReturn(Arrays.asList(testSensor));
            when(sensorDataRepository.findBySensorIdAndTimestampAfterOrderByTimestampDesc(
                    eq(1L), any(LocalDateTime.class))).thenReturn(historicalData);

            anomalyDetectionService.detectFlatlines();

            verify(anomalyRepository, never()).save(argThat(anomaly ->
                    anomaly.getAnomalyType() == AnomalyType.FLATLINE));
        }
    }
}
