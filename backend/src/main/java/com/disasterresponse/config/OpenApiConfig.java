package com.disasterresponse.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / OpenAPI 3 configuration.
 * Access the UI at: http://localhost:8080/swagger-ui.html
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "Smart Disaster Response MIS API",
        version = "1.0.0",
        description = "REST API for the Smart Disaster Response Management Information System"
    )
)
public class OpenApiConfig {
    // Spring Boot auto-configures Springdoc OpenAPI via the dependency.
    // Add @SecurityScheme here when JWT bearer auth documentation is needed.
}
