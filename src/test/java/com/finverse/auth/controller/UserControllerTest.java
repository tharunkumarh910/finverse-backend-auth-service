package com.finverse.auth.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finverse.auth.dto.request.TokenRefreshRequest;
import com.finverse.auth.dto.request.UserRequest;
import com.finverse.auth.dto.response.TokenRefreshResponse;
import com.finverse.auth.dto.response.UserResponse;
import com.finverse.auth.entity.Role;
import com.finverse.auth.exception.EmailAlreadyExistsException;
import com.finverse.auth.exception.GlobalExceptionHandler;
import com.finverse.auth.exception.TokenRefreshException;
import com.finverse.auth.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Collections;
import java.util.HashSet;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    private MockMvc mockMvc;

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        // Create validator manually to support JSR-303 bean validation inside standalone MockMvc tests.
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        // Build MockMvc standalone using our controller and registering the GlobalExceptionHandler
        mockMvc = MockMvcBuilders.standaloneSetup(userController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void registerUser_ShouldReturnCreated_WhenPayloadValid() throws Exception {
        // Arrange
        UserRequest request = new UserRequest();
        request.setFullname("John Doe");
        request.setEmail("john.doe@example.com");
        request.setPassword("Password123!"); // Contains upper, lower, number, special, and length > 3
        request.setTier("premium");
        request.setRoles(new HashSet<>(Collections.singletonList(Role.CUSTOMER)));

        UserResponse mockResponse = UserResponse.builder()
                .name("John Doe")
                .email("john.doe@example.com")
                .tier("premium")
                .accessToken("mock-jwt-token")
                .refreshToken("mock-refresh-token")
                .build();

        when(userService.registerUser(any(UserRequest.class))).thenReturn(mockResponse);

        // Act & Assert
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Registration successful."))
                .andExpect(jsonPath("$.data.name").value("John Doe"))
                .andExpect(jsonPath("$.data.email").value("john.doe@example.com"))
                .andExpect(jsonPath("$.data.accessToken").value("mock-jwt-token"));

        verify(userService, times(1)).registerUser(any(UserRequest.class));
    }

    @Test
    void registerUser_ShouldReturnConflict_WhenEmailAlreadyExists() throws Exception {
        // Arrange
        UserRequest request = new UserRequest();
        request.setFullname("John Doe");
        request.setEmail("john.doe@example.com");
        request.setPassword("Password123!");

        when(userService.registerUser(any(UserRequest.class)))
                .thenThrow(new EmailAlreadyExistsException("Email address already registered in the ecosystem."));

        // Act & Assert
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Email address already registered in the ecosystem."));

        verify(userService, times(1)).registerUser(any(UserRequest.class));
    }

    @Test
    void registerUser_ShouldReturnBadRequest_WhenValidationFails() throws Exception {
        // Arrange (invalid password pattern & invalid email)
        UserRequest request = new UserRequest();
        request.setFullname("JD"); // too short (size validation: min = 3)
        request.setEmail("invalid-email");
        request.setPassword("1"); // too short, no uppercase/lowercase/special chars

        // Act & Assert
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message", containsString("Full name must be between 3 and 100 characters")))
                .andExpect(jsonPath("$.message", containsString("Invalid email format")))
                .andExpect(jsonPath("$.message", containsString("Password must be between 3 and 20 characters")));

        verify(userService, never()).registerUser(any(UserRequest.class));
    }

    @Test
    void refreshToken_ShouldReturnOk_WhenTokenValid() throws Exception {
        // Arrange
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("valid-refresh-token");

        TokenRefreshResponse mockResponse = TokenRefreshResponse.builder()
                .accessToken("new-access-token")
                .refreshToken("new-refresh-token")
                .build();

        when(userService.refreshToken(any(TokenRefreshRequest.class))).thenReturn(mockResponse);

        // Act & Assert
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Token refreshed successfully."))
                .andExpect(jsonPath("$.data.accessToken").value("new-access-token"))
                .andExpect(jsonPath("$.data.refreshToken").value("new-refresh-token"));

        verify(userService, times(1)).refreshToken(any(TokenRefreshRequest.class));
    }

    @Test
    void refreshToken_ShouldReturnForbidden_WhenTokenExpiredOrMissing() throws Exception {
        // Arrange
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("expired-token");

        when(userService.refreshToken(any(TokenRefreshRequest.class)))
                .thenThrow(new TokenRefreshException("expired-token", "Refresh token was expired. Please sign in again."));

        // Act & Assert
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Failed for [expired-token]: Refresh token was expired. Please sign in again."));

        verify(userService, times(1)).refreshToken(any(TokenRefreshRequest.class));
    }
}
