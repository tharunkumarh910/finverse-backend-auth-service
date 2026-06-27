package com.finverse.auth.service;

import com.finverse.auth.entity.RefreshToken;
import com.finverse.auth.entity.Users;
import com.finverse.auth.exception.TokenRefreshException;
import com.finverse.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    private final Long refreshExpirationMs = 604800000L; // 7 days in ms

    @BeforeEach
    void setUp() {
        // Injecting the private Long refreshExpirationMs using ReflectionTestUtils.
        ReflectionTestUtils.setField(refreshTokenService, "refreshExpirationMs", refreshExpirationMs);
    }

    @Test
    void findByToken_ShouldReturnToken() {
        // Arrange
        String tokenString = "test-token-uuid";
        RefreshToken token = new RefreshToken();
        token.setToken(tokenString);
        when(refreshTokenRepository.findByToken(tokenString)).thenReturn(Optional.of(token));

        // Act
        Optional<RefreshToken> result = refreshTokenService.findByToken(tokenString);

        // Assert
        assertTrue(result.isPresent());
        assertEquals(tokenString, result.get().getToken());
        verify(refreshTokenRepository, times(1)).findByToken(tokenString);
    }

    @Test
    void createRefreshToken_ShouldCreateAndSaveToken() {
        // Arrange
        Users user = new Users();
        user.setEmail("user@example.com");

        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> {
            RefreshToken savedToken = invocation.getArgument(0);
            return savedToken;
        });

        // Act
        RefreshToken result = refreshTokenService.createRefreshToken(user);

        // Assert
        assertNotNull(result);
        assertEquals(user, result.getUser());
        assertNotNull(result.getToken());
        assertNotNull(result.getExpiryDate());
        assertTrue(result.getExpiryDate().isAfter(Instant.now()));
        verify(refreshTokenRepository, times(1)).save(any(RefreshToken.class));
    }

    @Test
    void verifyExpiration_ShouldReturnToken_WhenNotExpired() {
        // Arrange
        RefreshToken token = new RefreshToken();
        token.setToken("token-123");
        token.setExpiryDate(Instant.now().plusSeconds(60)); // Expiring in the future

        // Act
        RefreshToken result = refreshTokenService.verifyExpiration(token);

        // Assert
        assertEquals(token, result);
        verify(refreshTokenRepository, never()).delete(any(RefreshToken.class));
    }

    @Test
    void verifyExpiration_ShouldThrowExceptionAndRemove_WhenExpired() {
        // Arrange
        RefreshToken token = new RefreshToken();
        token.setToken("expired-token-123");
        token.setExpiryDate(Instant.now().minusSeconds(60)); // Expired in the past

        // Act & Assert
        TokenRefreshException exception = assertThrows(TokenRefreshException.class, () -> {
            refreshTokenService.verifyExpiration(token);
        });

        assertTrue(exception.getMessage().contains("expired"));
        verify(refreshTokenRepository, times(1)).delete(token);
    }

    @Test
    void deleteByUser_ShouldInvokeRepositoryDelete() {
        // Arrange
        Users user = new Users();
        when(refreshTokenRepository.deleteByUser(user)).thenReturn(1);

        // Act
        int result = refreshTokenService.deleteByUser(user);

        // Assert
        assertEquals(1, result);
        verify(refreshTokenRepository, times(1)).deleteByUser(user);
    }
}
