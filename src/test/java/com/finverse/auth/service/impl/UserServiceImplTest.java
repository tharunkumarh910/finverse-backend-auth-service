package com.finverse.auth.service.impl;

import com.finverse.auth.dto.request.TokenRefreshRequest;
import com.finverse.auth.dto.request.UserRequest;
import com.finverse.auth.dto.response.TokenRefreshResponse;
import com.finverse.auth.dto.response.UserResponse;
import com.finverse.auth.entity.RefreshToken;
import com.finverse.auth.entity.Role;
import com.finverse.auth.entity.Users;
import com.finverse.auth.exception.EmailAlreadyExistsException;
import com.finverse.auth.exception.TokenRefreshException;
import com.finverse.auth.repository.UserRepository;
import com.finverse.auth.service.RefreshTokenService;
import com.finverse.auth.util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void registerUser_ShouldRegisterSuccessfully() {
        // Arrange
        UserRequest request = new UserRequest();
        request.setFullname("Jane Smith");
        request.setEmail("jane@example.com");
        request.setPassword("Password123!");
        request.setTier("premium");
        request.setRoles(new HashSet<>(Collections.singletonList(Role.CUSTOMER)));

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(userRepository.save(any(Users.class))).thenAnswer(invocation -> {
            Users userToSave = invocation.getArgument(0);
            userToSave.setUserId(99);
            return userToSave;
        });
        
        when(jwtUtil.generateToken(any(Users.class))).thenReturn("access-token-123");
        
        RefreshToken mockRefreshToken = RefreshToken.builder()
                .token("refresh-token-456")
                .expiryDate(Instant.now().plusSeconds(3600))
                .build();
        when(refreshTokenService.createRefreshToken(any(Users.class))).thenReturn(mockRefreshToken);

        // Act
        UserResponse response = userService.registerUser(request);

        // Assert
        assertNotNull(response);
        assertEquals("Jane Smith", response.getName());
        assertEquals("jane@example.com", response.getEmail());
        assertEquals("premium", response.getTier());
        assertEquals("access-token-123", response.getAccessToken());
        assertEquals("refresh-token-456", response.getRefreshToken());
        
        // Premium background color should be 3b82f6, initials JS
        assertTrue(response.getAvatarUrl().contains("seed=JS"));
        assertTrue(response.getAvatarUrl().contains("backgroundColor=3b82f6"));

        verify(userRepository, times(1)).existsByEmail("jane@example.com");
        verify(userRepository, times(1)).save(any(Users.class));
        verify(jwtUtil, times(1)).generateToken(any(Users.class));
        verify(refreshTokenService, times(1)).createRefreshToken(any(Users.class));
    }

    @Test
    void registerUser_ShouldThrowException_WhenEmailExists() {
        // Arrange
        UserRequest request = new UserRequest();
        request.setEmail("existing@example.com");

        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        // Act & Assert
        EmailAlreadyExistsException exception = assertThrows(EmailAlreadyExistsException.class, () -> {
            userService.registerUser(request);
        });

        assertEquals("Email address already registered in the ecosystem.", exception.getMessage());
        verify(userRepository, times(1)).existsByEmail("existing@example.com");
        verify(userRepository, never()).save(any(Users.class));
    }

    @Test
    void refreshToken_ShouldRefreshSuccessfully() {
        // Arrange
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("old-token-abc");

        Users user = new Users();
        user.setEmail("user@example.com");

        RefreshToken oldToken = RefreshToken.builder()
                .token("old-token-abc")
                .user(user)
                .build();

        RefreshToken newToken = RefreshToken.builder()
                .token("new-token-xyz")
                .user(user)
                .build();

        when(refreshTokenService.findByToken("old-token-abc")).thenReturn(Optional.of(oldToken));
        when(refreshTokenService.verifyExpiration(oldToken)).thenReturn(oldToken);
        when(jwtUtil.generateToken(user)).thenReturn("new-access-token");
        when(refreshTokenService.createRefreshToken(user)).thenReturn(newToken);

        // Act
        TokenRefreshResponse response = userService.refreshToken(request);

        // Assert
        assertNotNull(response);
        assertEquals("new-access-token", response.getAccessToken());
        assertEquals("new-token-xyz", response.getRefreshToken());

        verify(refreshTokenService, times(1)).findByToken("old-token-abc");
        verify(refreshTokenService, times(1)).verifyExpiration(oldToken);
        verify(jwtUtil, times(1)).generateToken(user);
        verify(refreshTokenService, times(1)).deleteByUser(user);
        verify(refreshTokenService, times(1)).createRefreshToken(user);
    }

    @Test
    void refreshToken_ShouldThrowException_WhenTokenNotFound() {
        // Arrange
        TokenRefreshRequest request = new TokenRefreshRequest();
        request.setRefreshToken("missing-token");

        when(refreshTokenService.findByToken("missing-token")).thenReturn(Optional.empty());

        // Act & Assert
        TokenRefreshException exception = assertThrows(TokenRefreshException.class, () -> {
            userService.refreshToken(request);
        });

        assertTrue(exception.getMessage().contains("missing-token"));
        assertTrue(exception.getMessage().contains("Refresh token is not in database"));
        verify(refreshTokenService, times(1)).findByToken("missing-token");
        verify(jwtUtil, never()).generateToken(any());
    }
}
