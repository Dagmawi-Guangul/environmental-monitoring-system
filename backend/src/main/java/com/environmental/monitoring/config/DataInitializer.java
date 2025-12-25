package com.environmental.monitoring.config;

import com.environmental.monitoring.model.Role;
import com.environmental.monitoring.model.User;
import com.environmental.monitoring.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    @Profile("h2")
    CommandLineRunner initDatabase(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // Create admin user if not exists
            if (!userRepository.existsByUsername("admin")) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setEmail("admin@environmental-monitoring.com");
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setFirstName("System");
                admin.setLastName("Administrator");
                admin.setRole(Role.ADMIN);
                admin.setEnabled(true);
                userRepository.save(admin);
                logger.info("Created default admin user");
            }

            // Create operator user if not exists
            if (!userRepository.existsByUsername("operator")) {
                User operator = new User();
                operator.setUsername("operator");
                operator.setEmail("operator@environmental-monitoring.com");
                operator.setPassword(passwordEncoder.encode("operator123"));
                operator.setFirstName("Demo");
                operator.setLastName("Operator");
                operator.setRole(Role.OPERATOR);
                operator.setEnabled(true);
                userRepository.save(operator);
                logger.info("Created default operator user");
            }

            // Create viewer user if not exists
            if (!userRepository.existsByUsername("viewer")) {
                User viewer = new User();
                viewer.setUsername("viewer");
                viewer.setEmail("viewer@environmental-monitoring.com");
                viewer.setPassword(passwordEncoder.encode("viewer123"));
                viewer.setFirstName("Demo");
                viewer.setLastName("Viewer");
                viewer.setRole(Role.VIEWER);
                viewer.setEnabled(true);
                userRepository.save(viewer);
                logger.info("Created default viewer user");
            }

            logger.info("Database initialization completed");
        };
    }
}
