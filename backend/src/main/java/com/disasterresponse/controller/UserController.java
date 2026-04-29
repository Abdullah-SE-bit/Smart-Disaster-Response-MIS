package com.disasterresponse.controller;

import com.disasterresponse.dto.request.CreateUserRequest;
import com.disasterresponse.dto.request.UpdateUserRequest;
import com.disasterresponse.dto.response.CreateUserResponse;
import com.disasterresponse.dto.response.UserResponse;
import com.disasterresponse.security.SecurityContextHelper;
import com.disasterresponse.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * UC-03: manage user accounts (Admin only).
 */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final SecurityContextHelper securityContextHelper;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CreateUserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        Long adminId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request, adminId));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PutMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> updateUser(@PathVariable Long userId,
                                                   @Valid @RequestBody UpdateUserRequest request) {
        Long adminId = securityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(userService.updateUser(userId, request, adminId));
    }

    @DeleteMapping("/{userId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateUser(@PathVariable Long userId) {
        Long adminId = securityContextHelper.getCurrentUserId();
        userService.deactivateUser(userId, adminId);
        return ResponseEntity.ok().build();
    }
}
