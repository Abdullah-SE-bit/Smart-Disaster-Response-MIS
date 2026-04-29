package com.disasterresponse.service;

import com.disasterresponse.dto.request.CreateUserRequest;
import com.disasterresponse.dto.response.CreateUserResponse;
import com.disasterresponse.model.User;
import com.disasterresponse.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private UserService userService;

    @Test
    void createUserExposesTemporaryPasswordWhenEmailIsNotDelivered() {
        CreateUserRequest request = buildCreateUserRequest("TempPass9!");
        stubUserCreationPersistence("TempPass9!");
        when(notificationService.notifyTemporaryPassword(
                eq("jane@drdb.local"),
                eq("jane"),
                eq("TempPass9!")))
                .thenReturn(new NotificationDispatchResult(
                        false,
                        "Welcome email was not sent because SMTP is not configured. Share the temporary password with the user securely."
                ));

        CreateUserResponse response = userService.createUser(request, 7L);

        assertThat(response.getUserId()).isEqualTo(42L);
        assertThat(response.isWelcomeEmailSent()).isFalse();
        assertThat(response.getTemporaryPassword()).isEqualTo("TempPass9!");
        assertThat(response.getOnboardingMessage()).contains("not sent");

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getRole()).isEqualTo("FIELD_OFFICER");
        verify(auditService).logAction(7L, "CREATE_USER", "Users", 42L);
    }

    @Test
    void createUserOmitsTemporaryPasswordWhenEmailIsDelivered() {
        CreateUserRequest request = buildCreateUserRequest("TempPass9!");
        stubUserCreationPersistence("TempPass9!");
        when(notificationService.notifyTemporaryPassword(
                eq("jane@drdb.local"),
                eq("jane"),
                eq("TempPass9!")))
                .thenReturn(new NotificationDispatchResult(true, "A welcome email has been sent to the user."));

        CreateUserResponse response = userService.createUser(request, 7L);

        assertThat(response.isWelcomeEmailSent()).isTrue();
        assertThat(response.getTemporaryPassword()).isNull();
        assertThat(response.getOnboardingMessage()).contains("welcome email");
    }

    private CreateUserRequest buildCreateUserRequest(String temporaryPassword) {
        CreateUserRequest request = new CreateUserRequest();
        request.setFullName("Jane Doe");
        request.setEmail("jane@drdb.local");
        request.setUsername("jane");
        request.setRole("field_officer");
        request.setTemporaryPassword(temporaryPassword);
        return request;
    }

    private void stubUserCreationPersistence(String temporaryPassword) {
        when(userRepository.existsByUsernameIgnoreCase("jane")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("jane@drdb.local")).thenReturn(false);
        when(passwordEncoder.encode(temporaryPassword)).thenReturn("$2a$12$temporaryHash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setUserId(42L);
            user.setCreatedAt(LocalDateTime.of(2026, 4, 29, 12, 30));
            return user;
        });
    }
}
