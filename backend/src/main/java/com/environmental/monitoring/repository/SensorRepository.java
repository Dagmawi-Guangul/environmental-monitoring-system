package com.environmental.monitoring.repository;

import com.environmental.monitoring.model.Sensor;
import com.environmental.monitoring.model.SensorStatus;
import com.environmental.monitoring.model.SensorType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SensorRepository extends JpaRepository<Sensor, Long> {

    Optional<Sensor> findByUuid(UUID uuid);

    Optional<Sensor> findByApiKey(String apiKey);

    List<Sensor> findByStatus(SensorStatus status);

    List<Sensor> findByType(SensorType type);

    Page<Sensor> findByStatus(SensorStatus status, Pageable pageable);

    Page<Sensor> findByType(SensorType type, Pageable pageable);

    List<Sensor> findByLocationId(Long locationId);

    Page<Sensor> findByLocationId(Long locationId, Pageable pageable);

    @Query("SELECT s FROM Sensor s WHERE s.status = :status AND s.type = :type")
    Page<Sensor> findByStatusAndType(
            @Param("status") SensorStatus status,
            @Param("type") SensorType type,
            Pageable pageable
    );

    @Query("SELECT s FROM Sensor s WHERE " +
            "(:status IS NULL OR s.status = :status) AND " +
            "(:type IS NULL OR s.type = :type) AND " +
            "(:locationId IS NULL OR s.location.id = :locationId)")
    Page<Sensor> findByFilters(
            @Param("status") SensorStatus status,
            @Param("type") SensorType type,
            @Param("locationId") Long locationId,
            Pageable pageable
    );

    @Query("SELECT s FROM Sensor s WHERE s.locationLat IS NOT NULL AND s.locationLng IS NOT NULL")
    List<Sensor> findAllWithCoordinates();

    @Query(value = "SELECT * FROM sensors WHERE " +
            "location_lat BETWEEN :minLat AND :maxLat AND " +
            "location_lng BETWEEN :minLng AND :maxLng",
            nativeQuery = true)
    List<Sensor> findSensorsWithinBounds(
            @Param("minLat") double minLat,
            @Param("maxLat") double maxLat,
            @Param("minLng") double minLng,
            @Param("maxLng") double maxLng
    );

    @Query("SELECT COUNT(s) FROM Sensor s WHERE s.status = :status")
    long countByStatus(@Param("status") SensorStatus status);

    @Query("SELECT COUNT(s) FROM Sensor s WHERE s.type = :type")
    long countByType(@Param("type") SensorType type);

    @Query("SELECT s FROM Sensor s WHERE s.lastReadingAt < :threshold OR s.lastReadingAt IS NULL")
    List<Sensor> findSensorsWithStaleData(@Param("threshold") LocalDateTime threshold);

    @Modifying
    @Query("UPDATE Sensor s SET s.status = :status WHERE s.id = :id")
    int updateStatus(@Param("id") Long id, @Param("status") SensorStatus status);

    @Modifying
    @Query("UPDATE Sensor s SET s.lastReadingAt = :timestamp WHERE s.id = :id")
    int updateLastReadingAt(@Param("id") Long id, @Param("timestamp") LocalDateTime timestamp);

    boolean existsByName(String name);

    boolean existsByApiKey(String apiKey);

    @Query("SELECT s.name FROM Sensor s WHERE s.id = :id")
    Optional<String> findNameById(@Param("id") Long id);
}
