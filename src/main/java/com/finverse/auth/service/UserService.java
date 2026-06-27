package com.finverse.auth.service;

import com.finverse.auth.dto.request.UserRequest;
import com.finverse.auth.dto.request.TokenRefreshRequest;
import com.finverse.auth.dto.response.UserResponse;
import com.finverse.auth.dto.response.TokenRefreshResponse;

public interface UserService {
    UserResponse registerUser(UserRequest userRequest);
    TokenRefreshResponse refreshToken(TokenRefreshRequest request);
}
