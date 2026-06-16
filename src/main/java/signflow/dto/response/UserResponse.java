package com.signflow.dto.response;

import com.signflow.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * ================================================================
 *  UserResponse DTO
 *
 *  A safe, serializable representation of a User entity to be
 *  sent in API responses. Never expose raw entity objects or
 *  the hashed password field over the wire.
 *
 *  This DTO is embedded inside AuthResponse and also returned
 *  by the /users/me profile endpoint.
 * ================================================================
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String profilePictureUrl;
    private Role role;
    private boolean isEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
