package com.environmental.monitoring.repository;

import com.environmental.monitoring.model.Role;
import com.environmental.monitoring.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByUsernameOrEmail(String username, String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<User> findByRole(Role role);

    List<User> findByEnabled(boolean enabled);

    @Query("SELECT u FROM User u WHERE u.accountNonLocked = false AND u.lockTime < :unlockTime")
    List<User> findUsersToUnlock(@Param("unlockTime") LocalDateTime unlockTime);

    @Modifying
    @Query("UPDATE User u SET u.failedLoginAttempts = :attempts WHERE u.id = :userId")
    void updateFailedAttempts(@Param("attempts") int attempts, @Param("userId") Long userId);

    @Modifying
    @Query("UPDATE User u SET u.accountNonLocked = :locked, u.lockTime = :lockTime WHERE u.id = :userId")
    void updateLockStatus(@Param("locked") boolean locked, @Param("lockTime") LocalDateTime lockTime, @Param("userId") Long userId);

    @Modifying
    @Query("UPDATE User u SET u.lastLoginAt = :loginTime WHERE u.id = :userId")
    void updateLastLogin(@Param("loginTime") LocalDateTime loginTime, @Param("userId") Long userId);
}
