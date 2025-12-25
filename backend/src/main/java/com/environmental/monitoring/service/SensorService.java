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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class SensorService {

    private static final Logger logger = LoggerFactory.getLogger(SensorService.class);

    private final SensorRepository sensorRepository;
    private final LocationRepository locationRepository;

    public SensorService(SensorRepository sensorRepository, LocationRepository locationRepository) {
        this.sensorRepository = sensorRepository;
        this.locationRepository = locationRepository;
    }

    public SensorResponse createSensor(SensorRequest request) {
        logger.info("Creating new sensor: {}", request.getName());

        // Check for duplicate name
        if (sensorRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Sensor", "name", request.getName());
        }

        Sensor sensor = new Sensor();
        mapRequestToEntity(request, sensor);

        Sensor savedSensor = sensorRepository.save(sensor);
        logger.info("Sensor created successfully with ID: {}", savedSensor.getId());

        return SensorResponse.fromEntity(savedSensor);
    }

    @Cacheable(value = "sensors", key = "#id")
    @Transactional(readOnly = true)
    public SensorResponse getSensorById(Long id) {
        logger.debug("Fetching sensor by ID: {}", id);

        Sensor sensor = sensorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sensor", "id", id));

        return SensorResponse.fromEntity(sensor);
    }

    @Transactional(readOnly = true)
    public SensorResponse getSensorByUuid(UUID uuid) {
        logger.debug("Fetching sensor by UUID: {}", uuid);

        Sensor sensor = sensorRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Sensor", "uuid", uuid));

        return SensorResponse.fromEntity(sensor);
    }

    @Transactional(readOnly = true)
    public PageResponse<SensorResponse> getAllSensors(Pageable pageable) {
        logger.debug("Fetching all sensors with pagination: {}", pageable);

        Page<Sensor> sensorPage = sensorRepository.findAll(pageable);
        Page<SensorResponse> responsePage = sensorPage.map(SensorResponse::fromEntity);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public PageResponse<SensorResponse> getSensorsByStatus(SensorStatus status, Pageable pageable) {
        logger.debug("Fetching sensors by status: {}", status);

        Page<Sensor> sensorPage = sensorRepository.findByStatus(status, pageable);
        Page<SensorResponse> responsePage = sensorPage.map(SensorResponse::fromEntity);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public PageResponse<SensorResponse> getSensorsByType(SensorType type, Pageable pageable) {
        logger.debug("Fetching sensors by type: {}", type);

        Page<Sensor> sensorPage = sensorRepository.findByType(type, pageable);
        Page<SensorResponse> responsePage = sensorPage.map(SensorResponse::fromEntity);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public PageResponse<SensorResponse> getSensorsByFilters(
            SensorStatus status, SensorType type, Long locationId, Pageable pageable) {
        logger.debug("Fetching sensors with filters - status: {}, type: {}, locationId: {}",
                status, type, locationId);

        Page<Sensor> sensorPage = sensorRepository.findByFilters(status, type, locationId, pageable);
        Page<SensorResponse> responsePage = sensorPage.map(SensorResponse::fromEntity);

        return PageResponse.of(responsePage);
    }

    @Transactional(readOnly = true)
    public List<SensorResponse> getSensorsByLocationId(Long locationId) {
        logger.debug("Fetching sensors by location ID: {}", locationId);

        List<Sensor> sensors = sensorRepository.findByLocationId(locationId);
        return sensors.stream().map(SensorResponse::fromEntity).toList();
    }

    @CacheEvict(value = "sensors", key = "#id")
    public SensorResponse updateSensor(Long id, SensorRequest request) {
        logger.info("Updating sensor with ID: {}", id);

        Sensor sensor = sensorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sensor", "id", id));

        // Check for duplicate name (excluding current sensor)
        if (!sensor.getName().equals(request.getName()) &&
                sensorRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Sensor", "name", request.getName());
        }

        mapRequestToEntity(request, sensor);

        Sensor updatedSensor = sensorRepository.save(sensor);
        logger.info("Sensor updated successfully: {}", id);

        return SensorResponse.fromEntity(updatedSensor);
    }

    @CacheEvict(value = "sensors", key = "#id")
    public SensorResponse updateSensorStatus(Long id, SensorStatus status) {
        logger.info("Updating sensor status - ID: {}, new status: {}", id, status);

        Sensor sensor = sensorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sensor", "id", id));

        sensor.setStatus(status);
        Sensor updatedSensor = sensorRepository.save(sensor);

        return SensorResponse.fromEntity(updatedSensor);
    }

    @CacheEvict(value = "sensors", key = "#id")
    public void deleteSensor(Long id) {
        logger.info("Deleting sensor with ID: {}", id);

        if (!sensorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Sensor", "id", id);
        }

        sensorRepository.deleteById(id);
        logger.info("Sensor deleted successfully: {}", id);
    }

    @Transactional(readOnly = true)
    public long countByStatus(SensorStatus status) {
        return sensorRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public long countByType(SensorType type) {
        return sensorRepository.countByType(type);
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return sensorRepository.count();
    }

    @Transactional(readOnly = true)
    public List<SensorResponse> getSensorsWithStaleData(int hoursThreshold) {
        LocalDateTime threshold = LocalDateTime.now().minusHours(hoursThreshold);
        List<Sensor> staleSensors = sensorRepository.findSensorsWithStaleData(threshold);
        return staleSensors.stream().map(SensorResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<SensorResponse> getAllSensorsWithCoordinates() {
        List<Sensor> sensors = sensorRepository.findAllWithCoordinates();
        return sensors.stream().map(SensorResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<SensorResponse> getSensorsWithinBounds(
            double minLat, double maxLat, double minLng, double maxLng) {
        List<Sensor> sensors = sensorRepository.findSensorsWithinBounds(minLat, maxLat, minLng, maxLng);
        return sensors.stream().map(SensorResponse::fromEntity).toList();
    }

    private void mapRequestToEntity(SensorRequest request, Sensor sensor) {
        sensor.setName(request.getName());
        sensor.setType(request.getType());
        sensor.setLocationLat(request.getLocationLat());
        sensor.setLocationLng(request.getLocationLng());
        sensor.setInstallationDate(request.getInstallationDate());
        sensor.setLastMaintenance(request.getLastMaintenance());
        sensor.setConfiguration(request.getConfiguration());

        if (request.getStatus() != null) {
            sensor.setStatus(request.getStatus());
        }

        // Handle location association
        if (request.getLocationId() != null) {
            Location location = locationRepository.findById(request.getLocationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Location", "id", request.getLocationId()));
            sensor.setLocation(location);
        } else {
            sensor.setLocation(null);
        }
    }
}
