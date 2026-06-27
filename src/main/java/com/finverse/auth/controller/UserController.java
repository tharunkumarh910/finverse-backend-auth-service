package com.finverse.auth.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.finverse.auth.dto.request.UserRequest;
import com.finverse.auth.dto.request.TokenRefreshRequest;
import com.finverse.auth.dto.response.ApiResponse;
import com.finverse.auth.dto.response.UserResponse;
import com.finverse.auth.dto.response.TokenRefreshResponse;
import com.finverse.auth.service.UserService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Slf4j
@RequiredArgsConstructor
public class UserController {

    @Autowired
    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> registerUser(@Valid @RequestBody UserRequest userRequest) {
        log.info("Received registration request for email: {}", userRequest.getEmail());
        UserResponse registeredUser = userService.registerUser(userRequest);

        ApiResponse<UserResponse> response = ApiResponse.<UserResponse>builder()
                .success(true)
                .message("Registration successful.")
                .data(registeredUser)
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenRefreshResponse>> refreshToken(@Valid @RequestBody TokenRefreshRequest refreshRequest) {
        log.info("Received token refresh request");
        TokenRefreshResponse tokenRefreshResponse = userService.refreshToken(refreshRequest);

        ApiResponse<TokenRefreshResponse> response = ApiResponse.<TokenRefreshResponse>builder()
                .success(true)
                .message("Token refreshed successfully.")
                .data(tokenRefreshResponse)
                .build();

        return ResponseEntity.ok(response);
    }
}
