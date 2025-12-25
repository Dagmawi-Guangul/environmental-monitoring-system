package com.environmental.monitoring.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = "com.environmental.monitoring.repository")
@EnableTransactionManagement
public class JpaConfig {
    // JPA configuration is handled through application.properties
    // This class enables auditing and transaction management
}
