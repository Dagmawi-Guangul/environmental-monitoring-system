package com.environmental.monitoring.service;

import com.environmental.monitoring.dto.PageResponse;
import com.environmental.monitoring.dto.SensorRequest;
import com.environmental.monitoring.dto.SensorResponse;
import com.environmental.monitoring.exception.DuplicateResourceException;
import com.environmental.monitoring.exception.ResourceNotFoundException;
import com.environmental.monitoring.model.Location;
import com.environmental.monitoring.model.Sensor;
import com.environmental.monitoring.model.SensorStatus;
import com.environmental.monitoring.model.SensorType;
import com.environmental.monitoring.repository.LocationRepository;
import com.environmental.monitoring.repository.SensorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SensorService Tests")
class SensorServiceTest {

    @Mock
    private SensorRepository sensorRepository;

    @Mock
    private LocationRepository locationRepository;

    @InjectMocks
    private SensorService sensorService;

    private Sensor testSensor;
    private SensorRequest testRequest;
    private Location testLocation;

    @BeforeEach
    void setUp() {
        testLocation = new Location();
        testLocation.setId(1L);
        testLocation.setName("Test Location");
        testLocation.setLatitude(new BigDecimal("40.7128"));
        testLocation.setLongitude(new BigDecimal("-74.0060"));

        testSensor = new Sensor();
        testSensor.setId(1L);
        testSensor.setUuid(UUID.randomUUID());
        testSensor.setName("Test Sensor");
        testSensor.setType(SensorType.TEMPERATURE);
        testSensor.setStatus(SensorStatus.ACTIVE);
        testSensor.setLocationLat(new BigDecimal("40.7128"));
        testSensor.setLocationLng(new BigDecimal("-74.0060"));
        testSensor.setLocation(testLocation);
        testSensor.setInstallationDate(LocalDate.now().minusMonths(6));

        testRequest = new SensorRequest();
        testRequest.setName("New Sensor");
        testRequest.setType(SensorType.HUMIDITY);
        testRequest.setStatus(SensorStatus.ACTIVE);
        testRequest.setLocationLat(new BigDecimal("40.7128"));
        testRequest.setLocationLng(new BigDecimal("-74.0060"));
        testRequest.setLocationId(1L);
        testRequest.setInstallationDate(LocalDate.now());
    }

    @Nested
    @DisplayName("Create Sensor Tests")
    class CreateSensorTests {

        @Test
        @DisplayName("Should create sensor successfully")
        void shouldCreateSensorSuccessfully() {
            when(sensorRepository.existsByName(anyString())).thenReturn(false);
            when(locationRepository.findById(1L)).thenReturn(Optional.of(testLocation));
            when(sensorRepository.save(any(Sensor.class))).thenAnswer(invocation -> {
                Sensor sensor = invocation.getArgument(0);
                sensor.setId(1L);
                sensor.setUuid(UUID.randomUUID());
                return sensor;
            });

            SensorResponse response = sensorService.createSensor(testRequest);

            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("New Sensor");
            assertThat(response.getType()).isEqualTo(SensorType.HUMIDITY);
            verify(sensorRepository).save(any(Sensor.class));
        }

        @Test
        @DisplayName("Should throw exception when sensor name already exists")
        void shouldThrowExceptionWhenNameExists() {
            when(sensorRepository.existsByName("New Sensor")).thenReturn(true);

            assertThatThrownBy(() -> sensorService.createSensor(testRequest))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("Sensor");
        }

        @Test
        @DisplayName("Should throw exception when location not found")
        void shouldThrowExceptionWhenLocationNotFound() {
            when(sensorRepository.existsByName(anyString())).thenReturn(false);
            when(locationRepository.findById(1L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> sensorService.createSensor(testRequest))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Location");
        }
    }

    @Nested
    @DisplayName("Get Sensor Tests")
    class GetSensorTests {

        @Test
        @DisplayName("Should return sensor by ID")
        void shouldReturnSensorById() {
            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));

            SensorResponse response = sensorService.getSensorById(1L);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getName()).isEqualTo("Test Sensor");
        }

        @Test
        @DisplayName("Should throw exception when sensor not found by ID")
        void shouldThrowExceptionWhenSensorNotFoundById() {
            when(sensorRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> sensorService.getSensorById(99L))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Sensor");
        }

        @Test
        @DisplayName("Should return sensor by UUID")
        void shouldReturnSensorByUuid() {
            UUID uuid = testSensor.getUuid();
            when(sensorRepository.findByUuid(uuid)).thenReturn(Optional.of(testSensor));

            SensorResponse response = sensorService.getSensorByUuid(uuid);

            assertThat(response).isNotNull();
            assertThat(response.getUuid()).isEqualTo(uuid);
        }

        @Test
        @DisplayName("Should return paginated sensors")
        void shouldReturnPaginatedSensors() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Sensor> sensorPage = new PageImpl<>(Arrays.asList(testSensor), pageable, 1);
            when(sensorRepository.findAll(pageable)).thenReturn(sensorPage);

            PageResponse<SensorResponse> response = sensorService.getAllSensors(pageable);

            assertThat(response).isNotNull();
            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getTotalElements()).isEqualTo(1);
        }

        @Test
        @DisplayName("Should return sensors by status")
        void shouldReturnSensorsByStatus() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Sensor> sensorPage = new PageImpl<>(Arrays.asList(testSensor), pageable, 1);
            when(sensorRepository.findByStatus(SensorStatus.ACTIVE, pageable)).thenReturn(sensorPage);

            PageResponse<SensorResponse> response = sensorService.getSensorsByStatus(SensorStatus.ACTIVE, pageable);

            assertThat(response).isNotNull();
            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getContent().get(0).getStatus()).isEqualTo(SensorStatus.ACTIVE);
        }

        @Test
        @DisplayName("Should return sensors by type")
        void shouldReturnSensorsByType() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Sensor> sensorPage = new PageImpl<>(Arrays.asList(testSensor), pageable, 1);
            when(sensorRepository.findByType(SensorType.TEMPERATURE, pageable)).thenReturn(sensorPage);

            PageResponse<SensorResponse> response = sensorService.getSensorsByType(SensorType.TEMPERATURE, pageable);

            assertThat(response).isNotNull();
            assertThat(response.getContent().get(0).getType()).isEqualTo(SensorType.TEMPERATURE);
        }

        @Test
        @DisplayName("Should return sensors by location ID")
        void shouldReturnSensorsByLocationId() {
            when(sensorRepository.findByLocationId(1L)).thenReturn(Arrays.asList(testSensor));

            List<SensorResponse> response = sensorService.getSensorsByLocationId(1L);

            assertThat(response).hasSize(1);
            assertThat(response.get(0).getLocation().getId()).isEqualTo(1L);
        }
    }

    @Nested
    @DisplayName("Update Sensor Tests")
    class UpdateSensorTests {

        @Test
        @DisplayName("Should update sensor successfully")
        void shouldUpdateSensorSuccessfully() {
            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(sensorRepository.existsByName("Updated Sensor")).thenReturn(false);
            when(locationRepository.findById(1L)).thenReturn(Optional.of(testLocation));
            when(sensorRepository.save(any(Sensor.class))).thenAnswer(i -> i.getArgument(0));

            testRequest.setName("Updated Sensor");
            SensorResponse response = sensorService.updateSensor(1L, testRequest);

            assertThat(response).isNotNull();
            verify(sensorRepository).save(any(Sensor.class));
        }

        @Test
        @DisplayName("Should throw exception when updating non-existent sensor")
        void shouldThrowExceptionWhenUpdatingNonExistentSensor() {
            when(sensorRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> sensorService.updateSensor(99L, testRequest))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("Should throw exception when new name already exists")
        void shouldThrowExceptionWhenNewNameExists() {
            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(sensorRepository.existsByName("Existing Sensor")).thenReturn(true);

            testRequest.setName("Existing Sensor");

            assertThatThrownBy(() -> sensorService.updateSensor(1L, testRequest))
                    .isInstanceOf(DuplicateResourceException.class);
        }

        @Test
        @DisplayName("Should update sensor status")
        void shouldUpdateSensorStatus() {
            when(sensorRepository.findById(1L)).thenReturn(Optional.of(testSensor));
            when(sensorRepository.save(any(Sensor.class))).thenAnswer(i -> i.getArgument(0));

            SensorResponse response = sensorService.updateSensorStatus(1L, SensorStatus.INACTIVE);

            assertThat(response).isNotNull();
            ArgumentCaptor<Sensor> sensorCaptor = ArgumentCaptor.forClass(Sensor.class);
            verify(sensorRepository).save(sensorCaptor.capture());
            assertThat(sensorCaptor.getValue().getStatus()).isEqualTo(SensorStatus.INACTIVE);
        }
    }

    @Nested
    @DisplayName("Delete Sensor Tests")
    class DeleteSensorTests {

        @Test
        @DisplayName("Should delete sensor successfully")
        void shouldDeleteSensorSuccessfully() {
            when(sensorRepository.existsById(1L)).thenReturn(true);
            doNothing().when(sensorRepository).deleteById(1L);

            assertThatCode(() -> sensorService.deleteSensor(1L))
                    .doesNotThrowAnyException();

            verify(sensorRepository).deleteById(1L);
        }

        @Test
        @DisplayName("Should throw exception when deleting non-existent sensor")
        void shouldThrowExceptionWhenDeletingNonExistentSensor() {
            when(sensorRepository.existsById(99L)).thenReturn(false);

            assertThatThrownBy(() -> sensorService.deleteSensor(99L))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Count and Statistics Tests")
    class CountTests {

        @Test
        @DisplayName("Should return count by status")
        void shouldReturnCountByStatus() {
            when(sensorRepository.countByStatus(SensorStatus.ACTIVE)).thenReturn(5L);

            long count = sensorService.countByStatus(SensorStatus.ACTIVE);

            assertThat(count).isEqualTo(5L);
        }

        @Test
        @DisplayName("Should return count by type")
        void shouldReturnCountByType() {
            when(sensorRepository.countByType(SensorType.TEMPERATURE)).thenReturn(3L);

            long count = sensorService.countByType(SensorType.TEMPERATURE);

            assertThat(count).isEqualTo(3L);
        }

        @Test
        @DisplayName("Should return total count")
        void shouldReturnTotalCount() {
            when(sensorRepository.count()).thenReturn(10L);

            long count = sensorService.countAll();

            assertThat(count).isEqualTo(10L);
        }
    }

    @Nested
    @DisplayName("Geospatial Tests")
    class GeospatialTests {

        @Test
        @DisplayName("Should return sensors with coordinates")
        void shouldReturnSensorsWithCoordinates() {
            when(sensorRepository.findAllWithCoordinates()).thenReturn(Arrays.asList(testSensor));

            List<SensorResponse> response = sensorService.getAllSensorsWithCoordinates();

            assertThat(response).hasSize(1);
            assertThat(response.get(0).getLocationLat()).isNotNull();
            assertThat(response.get(0).getLocationLng()).isNotNull();
        }

        @Test
        @DisplayName("Should return sensors within bounds")
        void shouldReturnSensorsWithinBounds() {
            when(sensorRepository.findSensorsWithinBounds(40.0, 41.0, -75.0, -73.0))
                    .thenReturn(Arrays.asList(testSensor));

            List<SensorResponse> response = sensorService.getSensorsWithinBounds(40.0, 41.0, -75.0, -73.0);

            assertThat(response).hasSize(1);
        }
    }
}
