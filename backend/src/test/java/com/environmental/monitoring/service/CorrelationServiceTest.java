package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.CorrelationResult;
import com.environmental.monitoring.model.Sensor;
import com.environmental.monitoring.model.SensorData;
import com.environmental.monitoring.model.SensorStatus;
import com.environmental.monitoring.model.SensorType;
import com.environmental.monitoring.repository.SensorDataRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CorrelationService Tests")
class CorrelationServiceTest {

    @Mock
    private SensorDataRepository sensorDataRepository;

    @InjectMocks
    private CorrelationService correlationService;

    private Sensor testSensor;
    private List<SensorData> testSensorData;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    @BeforeEach
    void setUp() {
        testSensor = new Sensor();
        testSensor.setId(1L);
        testSensor.setName("Test Sensor");
        testSensor.setType(SensorType.WEATHER);
        testSensor.setStatus(SensorStatus.ACTIVE);

        startTime = LocalDateTime.now().minusDays(7);
        endTime = LocalDateTime.now();

        // Create test data with multiple metrics
        testSensorData = createTestSensorData();
    }

    private List<SensorData> createTestSensorData() {
        List<SensorData> data = new ArrayList<>();

        // Create correlated data: temperature and humidity (inverse correlation)
        // As temperature increases, humidity decreases
        for (int i = 0; i < 20; i++) {
            // Temperature data
            SensorData tempData = new SensorData();
            tempData.setId((long) (i * 2 + 1));
            tempData.setSensor(testSensor);
            tempData.setMetric("temperature");
            tempData.setValue(new BigDecimal(String.valueOf(20.0 + i))); // 20 to 39
            tempData.setTimestamp(LocalDateTime.now().minusHours(i));
            data.add(tempData);

            // Humidity data (inverse correlation with temperature)
            SensorData humidData = new SensorData();
            humidData.setId((long) (i * 2 + 2));
            humidData.setSensor(testSensor);
            humidData.setMetric("humidity");
            humidData.setValue(new BigDecimal(String.valueOf(80.0 - i))); // 80 to 61
            humidData.setTimestamp(LocalDateTime.now().minusHours(i));
            data.add(humidData);
        }

        return data;
    }

    @Nested
    @DisplayName("Correlation Matrix Tests")
    class CorrelationMatrixTests {

        @Test
        @DisplayName("Should calculate correlation matrix successfully")
        void shouldCalculateCorrelationMatrixSuccessfully() {
            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(testSensorData);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            assertThat(result).isNotNull();
            assertThat(result.getMetrics()).containsExactlyInAnyOrder("temperature", "humidity");
            assertThat(result.getSampleSize()).isEqualTo(40);
            assertThat(result.getMatrix()).isNotNull();
            assertThat(result.getMatrix().length).isEqualTo(2);
        }

        @Test
        @DisplayName("Should have diagonal values of 1.0 (self-correlation)")
        void shouldHaveDiagonalValuesOfOne() {
            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(testSensorData);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            double[][] matrix = result.getMatrix();
            for (int i = 0; i < matrix.length; i++) {
                assertThat(matrix[i][i]).isEqualTo(1.0);
            }
        }

        @Test
        @DisplayName("Should detect negative correlation between temperature and humidity")
        void shouldDetectNegativeCorrelation() {
            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(testSensorData);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            Map<String, Map<String, Double>> correlations = result.getCorrelations();

            // Temperature and humidity should be negatively correlated
            Double tempHumidCorr = correlations.get("temperature").get("humidity");
            assertThat(tempHumidCorr).isLessThan(0.0);
            assertThat(tempHumidCorr).isCloseTo(-1.0, within(0.1)); // Strong negative correlation
        }

        @Test
        @DisplayName("Should return empty result when no data")
        void shouldReturnEmptyResultWhenNoData() {
            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(new ArrayList<>());

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            assertThat(result).isNotNull();
            assertThat(result.getMetrics()).isEmpty();
            assertThat(result.getSampleSize()).isZero();
            assertThat(result.getMatrix()).isEmpty();
        }

        @Test
        @DisplayName("Should include period information in result")
        void shouldIncludePeriodInformation() {
            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(testSensorData);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            assertThat(result.getPeriodStart()).isNotNull();
            assertThat(result.getPeriodEnd()).isNotNull();
        }
    }

    @Nested
    @DisplayName("Sensor-Specific Correlation Tests")
    class SensorCorrelationTests {

        @Test
        @DisplayName("Should calculate correlation for specific sensor")
        void shouldCalculateCorrelationForSpecificSensor() {
            when(sensorDataRepository.findBySensorIdAndRecordedAtBetweenOrderByRecordedAtAsc(
                    eq(1L), any(), any())).thenReturn(testSensorData);

            CorrelationResult result = correlationService.calculateSensorCorrelation(1L, startTime, endTime);

            assertThat(result).isNotNull();
            assertThat(result.getMetrics()).isNotEmpty();
        }

        @Test
        @DisplayName("Should return empty result for sensor with no data")
        void shouldReturnEmptyResultForSensorWithNoData() {
            when(sensorDataRepository.findBySensorIdAndRecordedAtBetweenOrderByRecordedAtAsc(
                    eq(99L), any(), any())).thenReturn(new ArrayList<>());

            CorrelationResult result = correlationService.calculateSensorCorrelation(99L, startTime, endTime);

            assertThat(result).isNotNull();
            assertThat(result.getMetrics()).isEmpty();
            assertThat(result.getSampleSize()).isZero();
        }
    }

    @Nested
    @DisplayName("Pearson Correlation Calculation Tests")
    class PearsonCorrelationTests {

        @Test
        @DisplayName("Should calculate perfect positive correlation")
        void shouldCalculatePerfectPositiveCorrelation() {
            // Create perfectly correlated data (y = x)
            List<SensorData> perfectData = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                SensorData d1 = new SensorData();
                d1.setId((long) (i * 2 + 1));
                d1.setSensor(testSensor);
                d1.setMetric("metric1");
                d1.setValue(new BigDecimal(String.valueOf(i)));
                d1.setTimestamp(LocalDateTime.now().minusHours(i));
                perfectData.add(d1);

                SensorData d2 = new SensorData();
                d2.setId((long) (i * 2 + 2));
                d2.setSensor(testSensor);
                d2.setMetric("metric2");
                d2.setValue(new BigDecimal(String.valueOf(i))); // Same values = perfect correlation
                d2.setTimestamp(LocalDateTime.now().minusHours(i));
                perfectData.add(d2);
            }

            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(perfectData);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            Double correlation = result.getCorrelations().get("metric1").get("metric2");
            assertThat(correlation).isCloseTo(1.0, within(0.001));
        }

        @Test
        @DisplayName("Should calculate perfect negative correlation")
        void shouldCalculatePerfectNegativeCorrelation() {
            // Create perfectly negatively correlated data (y = -x)
            List<SensorData> negativeData = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                SensorData d1 = new SensorData();
                d1.setId((long) (i * 2 + 1));
                d1.setSensor(testSensor);
                d1.setMetric("metric1");
                d1.setValue(new BigDecimal(String.valueOf(i)));
                d1.setTimestamp(LocalDateTime.now().minusHours(i));
                negativeData.add(d1);

                SensorData d2 = new SensorData();
                d2.setId((long) (i * 2 + 2));
                d2.setSensor(testSensor);
                d2.setMetric("metric2");
                d2.setValue(new BigDecimal(String.valueOf(20 - i))); // Inverse values
                d2.setTimestamp(LocalDateTime.now().minusHours(i));
                negativeData.add(d2);
            }

            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(negativeData);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            Double correlation = result.getCorrelations().get("metric1").get("metric2");
            assertThat(correlation).isCloseTo(-1.0, within(0.001));
        }

        @Test
        @DisplayName("Should calculate zero correlation for uncorrelated data")
        void shouldCalculateZeroCorrelationForUncorrelatedData() {
            // Create uncorrelated data (constant values for one metric)
            List<SensorData> uncorrelatedData = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                SensorData d1 = new SensorData();
                d1.setId((long) (i * 2 + 1));
                d1.setSensor(testSensor);
                d1.setMetric("metric1");
                d1.setValue(new BigDecimal(String.valueOf(i)));
                d1.setTimestamp(LocalDateTime.now().minusHours(i));
                uncorrelatedData.add(d1);

                SensorData d2 = new SensorData();
                d2.setId((long) (i * 2 + 2));
                d2.setSensor(testSensor);
                d2.setMetric("metric2");
                d2.setValue(new BigDecimal("50.0")); // Constant value = no correlation
                d2.setTimestamp(LocalDateTime.now().minusHours(i));
                uncorrelatedData.add(d2);
            }

            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(uncorrelatedData);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            Double correlation = result.getCorrelations().get("metric1").get("metric2");
            assertThat(correlation).isCloseTo(0.0, within(0.001));
        }
    }

    @Nested
    @DisplayName("Edge Case Tests")
    class EdgeCaseTests {

        @Test
        @DisplayName("Should handle single data point gracefully")
        void shouldHandleSingleDataPointGracefully() {
            List<SensorData> singlePoint = new ArrayList<>();
            SensorData data = new SensorData();
            data.setId(1L);
            data.setSensor(testSensor);
            data.setMetric("temperature");
            data.setValue(new BigDecimal("25.0"));
            data.setTimestamp(LocalDateTime.now());
            singlePoint.add(data);

            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(singlePoint);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            assertThat(result).isNotNull();
            // With only one metric, correlation with self should be 1.0
            assertThat(result.getMetrics()).hasSize(1);
        }

        @Test
        @DisplayName("Should handle multiple metrics with different sample sizes")
        void shouldHandleMultipleMetricsWithDifferentSampleSizes() {
            List<SensorData> mixedData = new ArrayList<>();

            // More temperature readings than humidity
            for (int i = 0; i < 30; i++) {
                SensorData tempData = new SensorData();
                tempData.setId((long) i);
                tempData.setSensor(testSensor);
                tempData.setMetric("temperature");
                tempData.setValue(new BigDecimal(String.valueOf(20 + i)));
                tempData.setTimestamp(LocalDateTime.now().minusHours(i));
                mixedData.add(tempData);
            }

            for (int i = 0; i < 10; i++) {
                SensorData humidData = new SensorData();
                humidData.setId((long) (30 + i));
                humidData.setSensor(testSensor);
                humidData.setMetric("humidity");
                humidData.setValue(new BigDecimal(String.valueOf(60 + i)));
                humidData.setTimestamp(LocalDateTime.now().minusHours(i));
                mixedData.add(humidData);
            }

            when(sensorDataRepository.findByRecordedAtBetweenOrderByRecordedAtAsc(any(), any()))
                    .thenReturn(mixedData);

            CorrelationResult result = correlationService.calculateCorrelationMatrix(startTime, endTime);

            assertThat(result).isNotNull();
            assertThat(result.getMetrics()).hasSize(2);
        }
    }
}
