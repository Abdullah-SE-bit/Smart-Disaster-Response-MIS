package com.disasterresponse.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

/** UC-03: Create a new user account */
@Data
public class CreateUserRequest {
    @NotBlank private String fullName;
    @Email @NotBlank private String email;
    @NotBlank private String username;
    @NotBlank private String role; // Must match RoleConstants
    private String temporaryPassword;
}
