package com.finverse.auth.dto.response;

import java.util.Set;
import com.finverse.auth.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserResponse {
    private String name;
    private String email;
    private String tier;
    private String avatarUrl;
    private Set<Role> roles;
    private String accessToken;
    private String refreshToken;
}
