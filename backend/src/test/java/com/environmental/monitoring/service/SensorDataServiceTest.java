package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.*;
import com.environmental.monitoring.exception.BadRequestException;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.Sensor;
import com.environmental.monitoring.model.SensorData;
import com.environmental.monitoring.model.SensorStatus;
import com.environmental.monitoring.model.SensorType;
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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SensorDataService Tests")
class SensorDataServiceTest {

    @Mock
    private SensorDataRepository sensorDataRepository;

    @Mock
    private SensorRepository sensorRepository;

    @Mock
    private WebSocketService webSocketService;

    @Mock
    private AlertService alertService;

    @InjectMocks
    private SensorDataService sensorDataService;

    private Sensor testSensor;
    private SensorData testSensorData;
    private SensorDataRequest testRequest;

    @BeforeEach
    void setUp() {
        // Inject alert service manually since it uses setter injection
        sensorDataService.setAlertService(alertService);

        testSensor = new Sensor();
        testSensor.setId(1L);
        testSensor.setUuid(UUID.randomUUID());
        testSensor.setName("Test Sensor");
        testSensor.setType(SensorType.TEMPERATURE);
        testSensor.setStatus(SensorStatus.ACTIVE);

        testSensorData = new SensorData();
        testSensorData.setId(1L);
        testSensorData.setSensor(testSensor);
        testSensorData.setMetric("temperature");
        testSensorData.setValue(new BigDecimal("25.5"));
        testSensorData.setUnit("°C");
        testSensorData.setTimestamp(LocalDateTime.now());

        testRequest = new SensorDataRequest();
        testRequest.setSensorId(1L);
        testRequest.setMetric("temperature");
        testRequest.setValue(new BigDecimal("25.5"));
        testRequest.setUnit("°C");
    }

    @Nested
    @DisplayName("Submit Reading Tests")
    class SubmitReadingTests {

        @Test
        @DisplayName("Should submit reading successfully")
        void shouldSubmitReadingSuccessfully() {
            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(sensorDataRepository.save(any(SensorData.class))).thenAnswer(invocation -> {
                SensorData data = invocation.getArgument(0);
                data.setId(1L);
                return data;
            });
            when(sensorRepository.save(any(Sensor.class))).thenReturn(testSensor);
            doNothing().when(webSocketService).broadcastAll(any(SensorData.class));
            doNothing().when(alertService).evaluateSensorData(any(), anyString(), any());

            SensorDataResponse response = sensorDataService.submitReading(testRequest);

            assertThat(response).isNotNull();
            assertThat(response.getMetric()).isEqualTo("temperature");
            assertThat(response.getValue()).isEqualByComparingTo(new BigDecimal("25.5"));
            verify(sensorDataRepository).save(any(SensorData.class));
            verify(sensorRepository).save(any(Sensor.class));
        }

        @Test
        @DisplayName("Should submit reading with sensor UUID")
        void shouldSubmitReadingWithSensorUuid() {
            UUID uuid = testSensor.getUuid();
            testRequest.setSensorId(null);
            testRequest.setSensorUuid(uuid);

            when(sensorRepository.findByUuid(uuid)).thenReturn(Optional.of(testSensor));
            when(sensorDataRepository.save(any(SensorData.class))).thenAnswer(invocation -> {
                SensorData data = invocation.getArgument(0);
                data.setId(1L);
                return data;
            });
            when(sensorRepository.save(any(Sensor.class))).thenReturn(testSensor);
            doNothing().when(webSocketService).broadcastAll(any(SensorData.class));
            doNothing().when(alertService).evaluateSensorData(any(), anyString(), any());

            SensorDataResponse response = sensorDataService.submitReading(testRequest);

            assertThat(response).isNotNull();
            verify(sensorRepository).findByUuid(uuid);
        }

        @Test
        @DisplayName("Should throw exception when sensor not found")
        void shouldThrowExceptionWhenSensorNotFound() {
            when(sensorRepository.findById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> sensorDataService.submitReading(testRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Sensor");
        }

        @Test
        @DisplayName("Should throw exception when sensor is failed")
        void shouldThrowExceptionWhenSensorIsFailed() {
            testSensor.setStatus(SensorStatus.FAILED);
            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));

            assertThatThrownBy(() -> sensorDataService.submitReading(testRequest))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("failed sensor");
        }

        @Test
        @DisplayName("Should throw exception when no sensor identifier provided")
        void shouldThrowExceptionWhenNoSensorIdentifier() {
            testRequest.setSensorId(null);
            testRequest.setSensorUuid(null);
            testRequest.setApiKey(null);

            assertThatThrownBy(() -> sensorDataService.submitReading(testRequest))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("Sensor identifier is required");
        }

        @Test
        @DisplayName("Should set timestamp to now when not provided")
        void shouldSetTimestampToNowWhenNotProvided() {
            testRequest.setTimestamp(null);
            LocalDateTime before = LocalDateTime.now().minusSeconds(1);

            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(sensorDataRepository.save(any(SensorData.class))).thenAnswer(invocation -> {
                SensorData data = invocation.getArgument(0);
                data.setId(1L);
                // Verify timestamp was set
                assertThat(data.getTimestamp()).isAfterOrEqualTo(before);
                return data;
            });
            when(sensorRepository.save(any(Sensor.class))).thenReturn(testSensor);
            doNothing().when(webSocketService).broadcastAll(any(SensorData.class));
            doNothing().when(alertService).evaluateSensorData(any(), anyString(), any());

            sensorDataService.submitReading(testRequest);

            verify(sensorDataRepository).save(any(SensorData.class));
        }
    }

    @Nested
    @DisplayName("Batch Submit Tests")
    class BatchSubmitTests {

        @Test
        @DisplayName("Should submit batch readings successfully")
        void shouldSubmitBatchReadingsSuccessfully() {
            BatchSensorDataRequest batchRequest = new BatchSensorDataRequest();
            batchRequest.setSensorId(1L);

            SensorDataRequest reading1 = new SensorDataRequest();
            reading1.setMetric("temperature");
            reading1.setValue(new BigDecimal("25.0"));

            SensorDataRequest reading2 = new SensorDataRequest();
            reading2.setMetric("humidity");
            reading2.setValue(new BigDecimal("60.0"));

            batchRequest.setReadings(Arrays.asList(reading1, reading2));

            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(sensorDataRepository.save(any(SensorData.class))).thenAnswer(invocation -> {
                SensorData data = invocation.getArgument(0);
                data.setId(System.nanoTime()); // Unique ID for each
                return data;
            });
            when(sensorRepository.save(any(Sensor.class))).thenReturn(testSensor);
            doNothing().when(webSocketService).broadcastAll(any(SensorData.class));
            doNothing().when(alertService).evaluateSensorData(any(), anyString(), any());

            BatchSensorDataResponse response = sensorDataService.submitBatchReadings(batchRequest);

            assertThat(response).isNotNull();
            assertThat(response.getSuccessCount()).isEqualTo(2);
            assertThat(response.getFailureCount()).isZero();
        }

        @Test
        @DisplayName("Should handle partial batch failures")
        void shouldHandlePartialBatchFailures() {
            Sensor sensor2 = new Sensor();
            sensor2.setId(2L);
            sensor2.setStatus(SensorStatus.FAILED);

            BatchSensorDataRequest batchRequest = new BatchSensorDataRequest();

            SensorDataRequest reading1 = new SensorDataRequest();
            reading1.setSensorId(1L);
            reading1.setMetric("temperature");
            reading1.setValue(new BigDecimal("25.0"));

            SensorDataRequest reading2 = new SensorDataRequest();
            reading2.setSensorId(2L); // Failed sensor
            reading2.setMetric("humidity");
            reading2.setValue(new BigDecimal("60.0"));

            batchRequest.setReadings(Arrays.asList(reading1, reading2));

            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(sensorRepository.findById(2L)).thenReturn(Optional.of(sensor2));
            when(sensorDataRepository.save(any(SensorData.class))).thenAnswer(invocation -> {
                SensorData data = invocation.getArgument(0);
                data.setId(1L);
                return data;
            });
            when(sensorRepository.save(any(Sensor.class))).thenReturn(testSensor);
            doNothing().when(webSocketService).broadcastAll(any(SensorData.class));
            doNothing().when(alertService).evaluateSensorData(any(), anyString(), any());

            BatchSensorDataResponse response = sensorDataService.submitBatchReadings(batchRequest);

            assertThat(response.getSuccessCount()).isEqualTo(1);
            assertThat(response.getFailureCount()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Get Data Tests")
    class GetDataTests {

        @Test
        @DisplayName("Should get sensor data by ID")
        void shouldGetSensorDataById() {
            when(sensorDataRepository.findById(1L)).thenReturn(Optional.of(testSensorData));

            SensorDataResponse response = sensorDataService.getById(1L);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getMetric()).isEqualTo("temperature");
        }

        @Test
        @DisplayName("Should throw exception when sensor data not found")
        void shouldThrowExceptionWhenSensorDataNotFound() {
            when(sensorDataRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> sensorDataService.getById(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("SensorData");
        }

        @Test
        @DisplayName("Should get historical data with all filters")
        void shouldGetHistoricalDataWithAllFilters() {
            LocalDateTime start = LocalDateTime.now().minusDays(7);
            LocalDateTime end = LocalDateTime.now();
            Pageable pageable = PageRequest.of(0, 10);

            Page<SensorData> dataPage = new PageImpl<>(Arrays.asList(testSensorData), pageable, 1);
            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findBySensorIdAndMetricAndTimeRange(1L, "temperature", start, end, pageable))
                    .thenReturn(dataPage);

            PageResponse<SensorDataResponse> response = sensorDataService.getHistoricalData(
                    1L, "temperature", start, end, pageable);

            assertThat(response).isNotNull();
            assertThat(response.getContent()).hasSize(1);
        }

        @Test
        @DisplayName("Should get historical data with time range only")
        void shouldGetHistoricalDataWithTimeRangeOnly() {
            LocalDateTime start = LocalDateTime.now().minusDays(7);
            LocalDateTime end = LocalDateTime.now();
            Pageable pageable = PageRequest.of(0, 10);

            Page<SensorData> dataPage = new PageImpl<>(Arrays.asList(testSensorData), pageable, 1);
            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findBySensorIdAndTimeRange(1L, start, end, pageable))
                    .thenReturn(dataPage);

            PageResponse<SensorDataResponse> response = sensorDataService.getHistoricalData(
                    1L, null, start, end, pageable);

            assertThat(response).isNotNull();
        }

        @Test
        @DisplayName("Should get historical data with metric only")
        void shouldGetHistoricalDataWithMetricOnly() {
            Pageable pageable = PageRequest.of(0, 10);

            Page<SensorData> dataPage = new PageImpl<>(Arrays.asList(testSensorData), pageable, 1);
            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findBySensorIdAndMetricOrderByTimestampDesc(1L, "temperature", pageable))
                    .thenReturn(dataPage);

            PageResponse<SensorDataResponse> response = sensorDataService.getHistoricalData(
                    1L, "temperature", null, null, pageable);

            assertThat(response).isNotNull();
        }

        @Test
        @DisplayName("Should get historical data without filters")
        void shouldGetHistoricalDataWithoutFilters() {
            Pageable pageable = PageRequest.of(0, 10);

            Page<SensorData> dataPage = new PageImpl<>(Arrays.asList(testSensorData), pageable, 1);
            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findBySensorIdOrderByTimestampDesc(1L, pageable))
                    .thenReturn(dataPage);

            PageResponse<SensorDataResponse> response = sensorDataService.getHistoricalData(
                    1L, null, null, null, pageable);

            assertThat(response).isNotNull();
        }

        @Test
        @DisplayName("Should throw exception when sensor not found for historical data")
        void shouldThrowExceptionWhenSensorNotFoundForHistoricalData() {
            when(sensorRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> sensorDataService.getHistoricalData(
                    99L, null, null, null, PageRequest.of(0, 10)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Latest Reading Tests")
    class LatestReadingTests {

        @Test
        @DisplayName("Should get latest reading for sensor")
        void shouldGetLatestReadingForSensor() {
            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findFirstBySensorIdOrderByTimestampDesc(1L))
                    .thenReturn(Optional.of(testSensorData));

            SensorDataResponse response = sensorDataService.getLatestReading(1L);

            assertThat(response).isNotNull();
            assertThat(response.getMetric()).isEqualTo("temperature");
        }

        @Test
        @DisplayName("Should return null when no readings exist")
        void shouldReturnNullWhenNoReadingsExist() {
            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findFirstBySensorIdOrderByTimestampDesc(1L))
                    .thenReturn(Optional.empty());

            SensorDataResponse response = sensorDataService.getLatestReading(1L);

            assertThat(response).isNull();
        }

        @Test
        @DisplayName("Should get latest reading by metric")
        void shouldGetLatestReadingByMetric() {
            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findFirstBySensorIdAndMetricOrderByTimestampDesc(1L, "temperature"))
                    .thenReturn(Optional.of(testSensorData));

            SensorDataResponse response = sensorDataService.getLatestReadingByMetric(1L, "temperature");

            assertThat(response).isNotNull();
            assertThat(response.getMetric()).isEqualTo("temperature");
        }

        @Test
        @DisplayName("Should get all latest readings for sensor")
        void shouldGetAllLatestReadingsForSensor() {
            SensorData humidityData = new SensorData();
            humidityData.setId(2L);
            humidityData.setSensor(testSensor);
            humidityData.setMetric("humidity");
            humidityData.setValue(new BigDecimal("65.0"));
            humidityData.setTimestamp(LocalDateTime.now());

            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findLatestReadingsBySensorId(1L))
                    .thenReturn(Arrays.asList(testSensorData, humidityData));

            List<SensorDataResponse> response = sensorDataService.getAllLatestReadings(1L);

            assertThat(response).hasSize(2);
        }
    }

    @Nested
    @DisplayName("Metrics Tests")
    class MetricsTests {

        @Test
        @DisplayName("Should get distinct metrics for sensor")
        void shouldGetDistinctMetricsForSensor() {
            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.findDistinctMetricsBySensorId(1L))
                    .thenReturn(Arrays.asList("temperature", "humidity", "pressure"));

            List<String> metrics = sensorDataService.getMetricsForSensor(1L);

            assertThat(metrics).containsExactlyInAnyOrder("temperature", "humidity", "pressure");
        }

        @Test
        @DisplayName("Should throw exception when sensor not found for metrics")
        void shouldThrowExceptionWhenSensorNotFoundForMetrics() {
            when(sensorRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> sensorDataService.getMetricsForSensor(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Statistics Tests")
    class StatisticsTests {

        @Test
        @DisplayName("Should get statistics for sensor and metric")
        void shouldGetStatisticsForSensorAndMetric() {
            LocalDateTime start = LocalDateTime.now().minusDays(7);
            LocalDateTime end = LocalDateTime.now();

            when(sensorRepository.existsById(1L)).thenReturn(true);
            when(sensorDataRepository.calculateAverage(1L, "temperature", start, end))
                    .thenReturn(new BigDecimal("25.5"));
            when(sensorDataRepository.calculateMin(1L, "temperature", start, end))
                    .thenReturn(new BigDecimal("20.0"));
            when(sensorDataRepository.calculateMax(1L, "temperature", start, end))
                    .thenReturn(new BigDecimal("30.0"));
            when(sensorDataRepository.countBySensorIdAndTimeRange(1L, start, end))
                    .thenReturn(100L);

            SensorDataService.SensorDataStats stats = sensorDataService.getStatistics(
                    1L, "temperature", start, end);

            assertThat(stats).isNotNull();
            assertThat(stats.getSensorId()).isEqualTo(1L);
            assertThat(stats.getMetric()).isEqualTo("temperature");
            assertThat(stats.getAverage()).isEqualByComparingTo(new BigDecimal("25.5"));
            assertThat(stats.getMinimum()).isEqualByComparingTo(new BigDecimal("20.0"));
            assertThat(stats.getMaximum()).isEqualByComparingTo(new BigDecimal("30.0"));
            assertThat(stats.getCount()).isEqualTo(100L);
        }
    }

    @Nested
    @DisplayName("Delete Reading Tests")
    class DeleteReadingTests {

        @Test
        @DisplayName("Should delete reading successfully")
        void shouldDeleteReadingSuccessfully() {
            when(sensorDataRepository.existsById(1L)).thenReturn(true);
            doNothing().when(sensorDataRepository).deleteById(1L);

            assertThatCode(() -> sensorDataService.deleteReading(1L))
                    .doesNotThrowAnyException();

            verify(sensorDataRepository).deleteById(1L);
        }

        @Test
        @DisplayName("Should throw exception when reading not found for delete")
        void shouldThrowExceptionWhenReadingNotFoundForDelete() {
            when(sensorDataRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> sensorDataService.deleteReading(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Count Tests")
    class CountTests {

        @Test
        @DisplayName("Should count readings by sensor")
        void shouldCountReadingsBySensor() {
            when(sensorDataRepository.countBySensorId(1L)).thenReturn(150L);

            long count = sensorDataService.countBySensor(1L);

            assertThat(count).isEqualTo(150L);
        }
    }
}
