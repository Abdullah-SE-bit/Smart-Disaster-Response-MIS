package com.disasterresponse.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Properties for the initial admin account created on first startup.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "app.bootstrap.admin")
public class BootstrapAdminProperties {
    private String username;
    private String password;
    private String fullName;
    private String email;
}
