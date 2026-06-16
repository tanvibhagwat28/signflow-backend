package com.signflow.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.signflow.dto.request.LoginRequest;
import com.signflow.dto.request.RegisterRequest;
import com.signflow.dto.response.ApiResponse;
import com.signflow.dto.response.AuthResponse;
import com.signflow.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 * AuthController – Authentication REST API
 *
 * Base URL: /api/auth
 *
 * Endpoints: ────────── POST /api/auth/register → Register new user POST
 * /api/auth/login → Authenticate and get JWT
 *
 * Both endpoints are publicly accessible (no JWT required). Configured in
 * SecurityConfig.PUBLIC_ENDPOINTS.
 *
 * Design: ─────── • @Valid triggers Bean Validation on the @RequestBody DTO
 * before the method body executes. Validation failures are caught by
 * GlobalExceptionHandler.handleValidationErrors(). • Controllers are thin — all
 * business logic lives in Services. • Swagger annotations document the API for
 * the /swagger-ui page.
 * ================================================================
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration and login endpoints")
public class AuthController {

    private final AuthService authService;

    // ── POST /api/auth/register ────────────────────────────────
    @PostMapping("/register")
    @Operation(
            summary = "Register a new user",
            description = "Creates a new user account and returns a JWT access token."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "User registered successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Email already exists")
    })
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {

        System.out.println("STEP 1 - Controller reached");

        System.out.println("REGISTER HIT: " + request.getEmail());

        AuthResponse authResponse = authService.register(request);

        System.out.println("STEP 2 - Service completed");

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("User registered successfully", authResponse));
    }

    // ── POST /api/auth/login ───────────────────────────────────
    @PostMapping("/login")
    @Operation(
            summary = "Login with email and password",
            description = "Authenticates a user and returns a JWT access token."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Login successful"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        log.info("Login request received for: {}", request.getEmail());
        AuthResponse authResponse = authService.login(request);
        return ResponseEntity.ok(
                ApiResponse.success("Login successful", authResponse)
        );
    }
}
