package com.signflow.service;

import com.signflow.dto.request.LoginRequest;
import com.signflow.dto.request.RegisterRequest;
import com.signflow.dto.response.AuthResponse;

/**
 * ================================================================
 *  AuthService – Authentication Service Interface
 *
 *  Defines the contract for authentication operations.
 *  The interface/implementation split:
 *   • Promotes loose coupling
 *   • Enables easy mocking in unit tests
 *   • Follows the Dependency Inversion Principle (SOLID)
 *   • Allows multiple implementations (e.g., OAuth2 in the future)
 * ================================================================
 */
public interface AuthService {

    /**
     * Registers a new user account.
     *
     * @param request registration payload with user details
     * @return AuthResponse containing the JWT and user profile
     * @throws com.signflow.exception.EmailAlreadyExistsException if email taken
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Authenticates an existing user with email + password.
     *
     * @param request login payload
     * @return AuthResponse containing the JWT and user profile
     * @throws com.signflow.exception.InvalidCredentialsException if credentials invalid
     */
    AuthResponse login(LoginRequest request);
}
