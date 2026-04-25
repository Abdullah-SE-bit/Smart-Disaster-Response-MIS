package com.disasterresponse.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

/** UC-01: Login success response — contains JWT and role info */
@Data @AllArgsConstructor
public class AuthResponse {
    private String token;
    private String role;
    private String fullName;
    private Long userId;
}
