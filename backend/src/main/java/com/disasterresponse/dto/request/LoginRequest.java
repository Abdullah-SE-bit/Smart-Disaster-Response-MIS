package com.disasterresponse.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** UC-01: User login credentials */
@Data
public class LoginRequest {
    @NotBlank private String username;
    @NotBlank private String password;
}
