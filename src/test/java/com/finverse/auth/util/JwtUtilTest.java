package com.finverse.auth.util;

import com.finverse.auth.entity.Role;
import com.finverse.auth.entity.Users;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private final String secret = "9a4f2c8d3e7b1a5c6d8e0f1a2b3c4d5e6f7g8h9i0j1k2l3m4n5o6p7q8r9s0t1u2v3w4x5y6z";
    private final long expirationMs = 3600000;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        
        // Since jwtSecret and jwtExpirationMs are injected by Spring,
        // in standalone unit tests we set them manually using ReflectionTestUtils.
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret", secret);
        ReflectionTestUtils.setField(jwtUtil, "jwtExpirationMs", expirationMs);
    }

    @Test
    void generateToken_ShouldSuccess() {
        // Arrange (Setup inputs)
        Users user = new Users();
        user.setUserId(123);
        user.setEmail("user@example.com");
        user.setFullname("John Doe");
        user.setTier("PREMIUM");
        user.setRoles(new HashSet<>(Collections.singletonList(Role.CUSTOMER)));

        // Act (Execute the target method)
        String token = jwtUtil.generateToken(user);

        // Assert (Validate outputs)
        assertNotNull(token);
        assertFalse(token.isEmpty());

        // Decode and parse the token with the key to verify claims
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        SecretKey key = Keys.hmacShaKeyFor(keyBytes);

        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals("user@example.com", claims.getSubject());
        assertEquals(123, claims.get("userId", Integer.class));
        assertEquals("PREMIUM", claims.get("tier", String.class));
        
        List<?> roles = claims.get("roles", List.class);
        assertNotNull(roles);
        assertTrue(roles.contains("CUSTOMER"));
    }
}
