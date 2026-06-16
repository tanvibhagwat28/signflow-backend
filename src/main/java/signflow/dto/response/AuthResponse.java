package com.signflow.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * ================================================================
 *  AuthResponse DTO
 *
 *  Returned to the client after a successful login or registration.
 *  Contains:
 *   • accessToken  → short-lived JWT (24 hrs) for API calls
 *   • tokenType    → always "Bearer" per OAuth2 convention
 *   • user         → embedded user profile (no extra API call needed)
 *   • expiresAt    → token expiry so the frontend can schedule refresh
 *
 *  Security Note: We intentionally DO NOT include refresh tokens
 *  in Phase 1. They will be added in Phase 2 with Redis support.
 * ================================================================
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    @JsonProperty("access_token")
    private String accessToken;

    @JsonProperty("token_type")
    @Builder.Default
    private String tokenType = "Bearer";

    @JsonProperty("expires_at")
    private LocalDateTime expiresAt;

    private UserResponse user;
}
