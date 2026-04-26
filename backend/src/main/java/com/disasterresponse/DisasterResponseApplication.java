package com.disasterresponse;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Smart Disaster Response MIS — Spring Boot Entry Point
 */
@SpringBootApplication
@EnableJpaRepositories(basePackages = "com.disasterresponse.repository")
@EntityScan(basePackages = "com.disasterresponse.model")
public class DisasterResponseApplication {
    public static void main(String[] args) {
        SpringApplication.run(DisasterResponseApplication.class, args);
    }
}
