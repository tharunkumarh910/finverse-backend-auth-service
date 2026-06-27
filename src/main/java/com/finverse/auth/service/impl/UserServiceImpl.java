package com.finverse.auth.service.impl;

import com.finverse.auth.util.JwtUtil;
import com.finverse.auth.service.RefreshTokenService;
import com.finverse.auth.entity.RefreshToken;
import org.springframework.stereotype.Service;
import com.finverse.auth.dto.request.UserRequest;
import com.finverse.auth.dto.request.TokenRefreshRequest;
import com.finverse.auth.dto.response.UserResponse;
import com.finverse.auth.dto.response.TokenRefreshResponse;
import com.finverse.auth.entity.Users;
import com.finverse.auth.exception.EmailAlreadyExistsException;
import com.finverse.auth.repository.UserRepository;
import com.finverse.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;

    @Override
    public UserResponse registerUser(UserRequest userRequest) {
        if (userRepository.existsByEmail(userRequest.getEmail())) {
            log.warn("Registration failed - email already exists: {}", userRequest.getEmail());
            throw new EmailAlreadyExistsException("Email address already registered in the ecosystem.");
        }

        Users user = new Users();
        user.setFullname(userRequest.getFullname());
        user.setEmail(userRequest.getEmail());
        user.setPassword(userRequest.getPassword());
        if (userRequest.getTier() != null && !userRequest.getTier().trim().isEmpty()) {
            user.setTier(userRequest.getTier());
        }
        if (userRequest.getRoles() != null && !userRequest.getRoles().isEmpty()) {
            user.setRoles(userRequest.getRoles());
        }

        log.info("Saving new user with email: {}", user.getEmail());
        Users savedUser = userRepository.save(user);

        // Generate custom JWT token containing user details and roles
        String accessToken = jwtUtil.generateToken(savedUser);

        // Generate and store refresh token in database
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(savedUser);

        // Generate avatar URL using initials and background color
        String initials = getInitials(savedUser.getFullname());
        String color = getBackgroundColor(savedUser.getTier());
        String avatarUrl = "https://api.dicebear.com/7.x/initials/svg?seed=" + initials + "&backgroundColor=" + color;

        return UserResponse.builder()
                .name(savedUser.getFullname())
                .email(savedUser.getEmail())
                .tier(savedUser.getTier())
                .avatarUrl(avatarUrl)
                .roles(savedUser.getRoles())
                .accessToken(accessToken)
                .refreshToken(refreshToken.getToken())
                .build();
    }

    @Override
    public TokenRefreshResponse refreshToken(TokenRefreshRequest request) {
        String requestRefreshToken = request.getRefreshToken();

        return refreshTokenService.findByToken(requestRefreshToken)
                .map(refreshTokenService::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    // Generate new access token
                    String accessToken = jwtUtil.generateToken(user);
                    
                    // Rotate the refresh token (Delete old and create new one)
                    refreshTokenService.deleteByUser(user);
                    RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user);

                    return TokenRefreshResponse.builder()
                            .accessToken(accessToken)
                            .refreshToken(newRefreshToken.getToken())
                            .build();
                })
                .orElseThrow(() -> new com.finverse.auth.exception.TokenRefreshException(requestRefreshToken, 
                        "Refresh token is not in database!"));
    }

    private String getInitials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "U";
        }
        String[] parts = name.trim().split("\\s+");
        StringBuilder initials = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty()) {
                initials.append(part.charAt(0));
            }
        }
        String result = initials.toString().toUpperCase();
        return result.length() > 2 ? result.substring(0, 2) : result;
    }

    private String getBackgroundColor(String tier) {
        if (tier == null) {
            return "06b6d4";
        }
        switch (tier.trim().toLowerCase()) {
            case "wealth":
                return "8b5cf6";
            case "premium":
                return "3b82f6";
            case "standard":
            default:
                return "06b6d4";
        }
    }
}
