package com.disasterresponse.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response payload for administrative user provisioning.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserResponse {
    private Long userId;
    private String username;
    private String role;
    private String fullName;
    private String email;
    private boolean active;
    private LocalDateTime createdAt;
    private boolean welcomeEmailSent;
    private String onboardingMessage;
    private String temporaryPassword;
}
