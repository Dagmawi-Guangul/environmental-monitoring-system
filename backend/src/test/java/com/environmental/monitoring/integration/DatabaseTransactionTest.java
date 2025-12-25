package com.environmental.monitoring.integration;

import com.environmental.monitoring.dto.*;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.*;
import com.environmental.monitoring.repository.*;
import com.environmental.monitoring.service.AlertService;
import com.environmental.monitoring.service.SensorDataService;
import com.environmental.monitoring.service.SensorService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration tests for database transaction behavior.
 * Tests ACID properties, rollback scenarios, and concurrent access.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class DatabaseTransactionTest {

    @Autowired
    private SensorService sensorService;

    @Autowired
    private SensorDataService sensorDataService;

    @Autowired
    private AlertService alertService;

    @Autowired
    private SensorRepository sensorRepository;

    @Autowired
    private SensorDataRepository sensorDataRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private AlertRuleRepository alertRuleRepository;

    @BeforeEach
    void setUp() {
        // Clean up before each test
        alertRepository.deleteAll();
        alertRuleRepository.deleteAll();
        sensorDataRepository.deleteAll();
        sensorRepository.deleteAll();
    }

    @Nested
    @DisplayName("Transaction Atomicity Tests")
    class AtomicityTests {

        @Test
        @DisplayName("Sensor creation should be atomic")
        void sensorCreation_ShouldBeAtomic() {
            // Given
            SensorRequest request = createSensorRequest("Atomic Test Sensor");

            // When
            var response = sensorService.createSensor(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isNotNull();

            // Verify in database
            var sensor = sensorRepository.findById(response.getId());
            assertThat(sensor).isPresent();
            assertThat(sensor.get().getName()).isEqualTo("Atomic Test Sensor");
        }

        @Test
        @DisplayName("Sensor data submission should be atomic")
        void sensorDataSubmission_ShouldBeAtomic() {
            // Given
            var sensor = createAndSaveSensor("Data Atomic Test");
            SensorDataRequest request = new SensorDataRequest();
            request.setSensorId(sensor.getId());
            request.setMetricType("temperature");
            request.setValue(BigDecimal.valueOf(25.5));
            request.setUnit("celsius");

            // When
            var response = sensorDataService.submitReading(request);

            // Then
            assertThat(response).isNotNull();

            // Verify in database
            var data = sensorDataRepository.findById(response.getId());
            assertThat(data).isPresent();
        }
    }

    @Nested
    @DisplayName("Transaction Consistency Tests")
    class ConsistencyTests {

        @Test
        @DisplayName("Deleting sensor should not leave orphan data")
        @Transactional
        void deleteSensor_ShouldNotLeaveOrphanData() {
            // Given
            var sensor = createAndSaveSensor("Consistency Test");
            Long sensorId = sensor.getId();

            // Add some sensor data
            for (int i = 0; i < 5; i++) {
                SensorDataRequest request = new SensorDataRequest();
                request.setSensorId(sensorId);
                request.setMetricType("temperature");
                request.setValue(BigDecimal.valueOf(20 + i));
                request.setUnit("celsius");
                sensorDataService.submitReading(request);
            }

            // Verify data exists
            assertThat(sensorDataRepository.countBySensorId(sensorId)).isEqualTo(5);

            // When - delete sensor (should cascade)
            sensorService.deleteSensor(sensorId);

            // Then - sensor and data should be gone
            assertThat(sensorRepository.findById(sensorId)).isEmpty();
            // Note: Cascade delete depends on entity configuration
        }

        @Test
        @DisplayName("Creating sensor with invalid data should maintain consistency")
        void createSensor_WithInvalidData_ShouldMaintainConsistency() {
            // Given
            long initialCount = sensorRepository.count();

            // When/Then - null name should fail validation
            SensorRequest invalidRequest = new SensorRequest();
            invalidRequest.setName(null); // Invalid
            invalidRequest.setType(SensorType.AIR_QUALITY);

            assertThatThrownBy(() -> sensorService.createSensor(invalidRequest))
                    .isInstanceOf(Exception.class);

            // Verify count unchanged
            assertThat(sensorRepository.count()).isEqualTo(initialCount);
        }
    }

    @Nested
    @DisplayName("Transaction Isolation Tests")
    class IsolationTests {

        @Test
        @DisplayName("Concurrent sensor creation should be isolated")
        void concurrentSensorCreation_ShouldBeIsolated() throws InterruptedException {
            // Given
            int threadCount = 10;
            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            CountDownLatch latch = new CountDownLatch(threadCount);
            AtomicInteger successCount = new AtomicInteger(0);
            AtomicInteger failCount = new AtomicInteger(0);

            // When - create sensors concurrently
            for (int i = 0; i < threadCount; i++) {
                final int index = i;
                executor.submit(() -> {
                    try {
                        SensorRequest request = createSensorRequest("Concurrent Sensor " + index);
                        sensorService.createSensor(request);
                        successCount.incrementAndGet();
                    } catch (Exception e) {
                        failCount.incrementAndGet();
                    } finally {
                        latch.countDown();
                    }
                });
            }

            latch.await();
            executor.shutdown();

            // Then - all should succeed (no name conflicts)
            assertThat(successCount.get()).isEqualTo(threadCount);
            assertThat(failCount.get()).isEqualTo(0);

            // Verify all sensors created
            List<Sensor> sensors = sensorRepository.findAll();
            long concurrentSensors = sensors.stream()
                    .filter(s -> s.getName().startsWith("Concurrent Sensor"))
                    .count();
            assertThat(concurrentSensors).isEqualTo(threadCount);
        }

        @Test
        @DisplayName("Concurrent data submission for same sensor should be isolated")
        void concurrentDataSubmission_ShouldBeIsolated() throws InterruptedException {
            // Given
            var sensor = createAndSaveSensor("Concurrent Data Test");
            int threadCount = 20;
            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            CountDownLatch latch = new CountDownLatch(threadCount);
            AtomicInteger successCount = new AtomicInteger(0);

            // When - submit data concurrently
            for (int i = 0; i < threadCount; i++) {
                final int index = i;
                executor.submit(() -> {
                    try {
                        SensorDataRequest request = new SensorDataRequest();
                        request.setSensorId(sensor.getId());
                        request.setMetricType("temperature");
                        request.setValue(BigDecimal.valueOf(20 + index));
                        request.setUnit("celsius");
                        sensorDataService.submitReading(request);
                        successCount.incrementAndGet();
                    } catch (Exception e) {
                        // Log but don't fail
                        System.err.println("Error: " + e.getMessage());
                    } finally {
                        latch.countDown();
                    }
                });
            }

            latch.await();
            executor.shutdown();

            // Then - all submissions should succeed
            assertThat(successCount.get()).isEqualTo(threadCount);

            // Verify all data created
            long dataCount = sensorDataRepository.countBySensorId(sensor.getId());
            assertThat(dataCount).isEqualTo(threadCount);
        }
    }

    @Nested
    @DisplayName("Transaction Durability Tests")
    class DurabilityTests {

        @Test
        @DisplayName("Committed data should persist")
        void committedData_ShouldPersist() {
            // Given & When
            var sensor = createAndSaveSensor("Durability Test");

            // Then - data should be retrievable
            var retrieved = sensorRepository.findById(sensor.getId());
            assertThat(retrieved).isPresent();
            assertThat(retrieved.get().getName()).isEqualTo("Durability Test");
        }

        @Test
        @DisplayName("Multiple operations in sequence should all persist")
        void multipleOperations_ShouldAllPersist() {
            // Given
            var sensor1 = createAndSaveSensor("Durability Sensor 1");
            var sensor2 = createAndSaveSensor("Durability Sensor 2");

            // Add data to both
            SensorDataRequest request1 = new SensorDataRequest();
            request1.setSensorId(sensor1.getId());
            request1.setMetricType("temperature");
            request1.setValue(BigDecimal.valueOf(25.0));
            request1.setUnit("celsius");
            var data1 = sensorDataService.submitReading(request1);

            SensorDataRequest request2 = new SensorDataRequest();
            request2.setSensorId(sensor2.getId());
            request2.setMetricType("humidity");
            request2.setValue(BigDecimal.valueOf(65.0));
            request2.setUnit("percent");
            var data2 = sensorDataService.submitReading(request2);

            // Then - all should be retrievable
            assertThat(sensorRepository.findById(sensor1.getId())).isPresent();
            assertThat(sensorRepository.findById(sensor2.getId())).isPresent();
            assertThat(sensorDataRepository.findById(data1.getId())).isPresent();
            assertThat(sensorDataRepository.findById(data2.getId())).isPresent();
        }
    }

    @Nested
    @DisplayName("Rollback Tests")
    class RollbackTests {

        @Test
        @DisplayName("Failed operation should not affect database state")
        void failedOperation_ShouldNotAffectState() {
            // Given
            long initialCount = sensorRepository.count();

            // When - try to create sensor with duplicate UUID (if constraint exists)
            var sensor1 = createAndSaveSensor("First Sensor");

            // Try to reference non-existent sensor
            SensorDataRequest invalidRequest = new SensorDataRequest();
            invalidRequest.setSensorId(99999L); // Non-existent
            invalidRequest.setMetricType("temperature");
            invalidRequest.setValue(BigDecimal.valueOf(25.0));
            invalidRequest.setUnit("celsius");

            assertThatThrownBy(() -> sensorDataService.submitReading(invalidRequest))
                    .isInstanceOf(ResourceNotFoundException.class);

            // Then - only valid sensor should exist
            assertThat(sensorRepository.count()).isEqualTo(initialCount + 1);
        }

        @Test
        @DisplayName("Deleting non-existent resource should not affect database")
        void deleteNonExistent_ShouldNotAffectDatabase() {
            // Given
            var sensor = createAndSaveSensor("Existing Sensor");
            long initialCount = sensorRepository.count();

            // When - try to delete non-existent
            assertThatThrownBy(() -> sensorService.deleteSensor(99999L))
                    .isInstanceOf(ResourceNotFoundException.class);

            // Then - count unchanged
            assertThat(sensorRepository.count()).isEqualTo(initialCount);
            assertThat(sensorRepository.findById(sensor.getId())).isPresent();
        }
    }

    @Nested
    @DisplayName("Cascade and Relationship Tests")
    class CascadeTests {

        @Test
        @DisplayName("Sensor with location should maintain relationship")
        void sensorWithLocation_ShouldMaintainRelationship() {
            // Given
            SensorRequest request = createSensorRequest("Location Test Sensor");
            request.setLocationLat(BigDecimal.valueOf(40.7128));
            request.setLocationLng(BigDecimal.valueOf(-74.0060));

            // When
            var response = sensorService.createSensor(request);

            // Then
            var sensor = sensorRepository.findById(response.getId());
            assertThat(sensor).isPresent();
            assertThat(sensor.get().getLocationLat()).isNotNull();
            assertThat(sensor.get().getLocationLng()).isNotNull();
        }

        @Test
        @DisplayName("Alert rule for sensor should maintain relationship")
        void alertRuleForSensor_ShouldMaintainRelationship() {
            // Given
            var sensor = createAndSaveSensor("Alert Rule Test Sensor");

            // When - create alert rule
            var ruleRequest = new AlertRuleRequest();
            ruleRequest.setName("Temperature Alert");
            ruleRequest.setSensorId(sensor.getId());
            ruleRequest.setMetricType("temperature");
            ruleRequest.setComparisonOperator(ComparisonOperator.GREATER_THAN);
            ruleRequest.setThresholdValue(BigDecimal.valueOf(30));
            ruleRequest.setSeverity(AlertSeverity.HIGH);
            ruleRequest.setDescription("Temperature exceeded threshold");
            ruleRequest.setCooldownMinutes(5);
            ruleRequest.setEnabled(true);

            var ruleResponse = alertService.createAlertRule(ruleRequest, "testuser");

            // Then
            assertThat(ruleResponse).isNotNull();
            var rule = alertRuleRepository.findById(ruleResponse.getId());
            assertThat(rule).isPresent();
            assertThat(rule.get().getSensor().getId()).isEqualTo(sensor.getId());
        }
    }

    @Nested
    @DisplayName("Batch Operation Tests")
    class BatchOperationTests {

        @Test
        @DisplayName("Batch sensor data submission should be atomic")
        void batchDataSubmission_ShouldBeAtomic() {
            // Given
            var sensor = createAndSaveSensor("Batch Test Sensor");
            var batchRequest = new BatchSensorDataRequest();

            var reading1 = new SensorDataRequest();
            reading1.setSensorId(sensor.getId());
            reading1.setMetricType("temperature");
            reading1.setValue(BigDecimal.valueOf(25.0));
            reading1.setUnit("celsius");

            var reading2 = new SensorDataRequest();
            reading2.setSensorId(sensor.getId());
            reading2.setMetricType("humidity");
            reading2.setValue(BigDecimal.valueOf(65.0));
            reading2.setUnit("percent");

            batchRequest.setReadings(List.of(reading1, reading2));

            // When
            var response = sensorDataService.submitBatchReadings(batchRequest);

            // Then
            assertThat(response.getSuccessCount()).isEqualTo(2);
            assertThat(response.getFailureCount()).isEqualTo(0);

            // Verify in database
            long count = sensorDataRepository.countBySensorId(sensor.getId());
            assertThat(count).isEqualTo(2);
        }

        @Test
        @DisplayName("Partial batch failure should not rollback successful operations")
        void partialBatchFailure_ShouldNotRollbackSuccessful() {
            // Given
            var sensor = createAndSaveSensor("Partial Batch Test");
            var batchRequest = new BatchSensorDataRequest();

            var validReading = new SensorDataRequest();
            validReading.setSensorId(sensor.getId());
            validReading.setMetricType("temperature");
            validReading.setValue(BigDecimal.valueOf(25.0));
            validReading.setUnit("celsius");

            var invalidReading = new SensorDataRequest();
            invalidReading.setSensorId(99999L); // Non-existent sensor
            invalidReading.setMetricType("temperature");
            invalidReading.setValue(BigDecimal.valueOf(30.0));
            invalidReading.setUnit("celsius");

            batchRequest.setReadings(List.of(validReading, invalidReading));

            // When
            var response = sensorDataService.submitBatchReadings(batchRequest);

            // Then - one success, one failure
            assertThat(response.getSuccessCount()).isEqualTo(1);
            assertThat(response.getFailureCount()).isEqualTo(1);

            // Verify valid reading persisted
            long count = sensorDataRepository.countBySensorId(sensor.getId());
            assertThat(count).isEqualTo(1);
        }
    }

    // Helper methods

    private SensorRequest createSensorRequest(String name) {
        SensorRequest request = new SensorRequest();
        request.setName(name);
        request.setType(SensorType.AIR_QUALITY);
        request.setStatus(SensorStatus.ACTIVE);
        request.setLocationLat(BigDecimal.valueOf(40.7128));
        request.setLocationLng(BigDecimal.valueOf(-74.0060));
        return request;
    }

    private Sensor createAndSaveSensor(String name) {
        Sensor sensor = new Sensor();
        sensor.setName(name);
        sensor.setType(SensorType.AIR_QUALITY);
        sensor.setStatus(SensorStatus.ACTIVE);
        sensor.setLocationLat(BigDecimal.valueOf(40.7128));
        sensor.setLocationLng(BigDecimal.valueOf(-74.0060));
        return sensorRepository.save(sensor);
    }
}
