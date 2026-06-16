package com.signflow.service.impl;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.signflow.dto.request.LoginRequest;
import com.signflow.dto.request.RegisterRequest;
import com.signflow.dto.response.AuthResponse;
import com.signflow.dto.response.UserResponse;
import com.signflow.entity.Role;
import com.signflow.entity.User;
import com.signflow.exception.EmailAlreadyExistsException;
import com.signflow.exception.InvalidCredentialsException;
import com.signflow.repository.UserRepository;
import com.signflow.security.jwt.JwtService;
import com.signflow.service.AuthService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 * AuthServiceImpl – Authentication Business Logic
 *
 * Registration Flow: ────────────────── 1. Check email uniqueness 2. Hash
 * password with BCrypt 3. Build and persist User entity 4. Generate JWT 5.
 * Return AuthResponse
 *
 * Login Flow: ─────────── 1. AuthenticationManager.authenticate() → internally
 * calls UserDetailsService.loadUserByUsername() + BCrypt.matches() 2. If bad
 * credentials → BadCredentialsException (caught here) 3. Load user from DB
 * (already verified by auth manager) 4. Generate JWT 5. Return AuthResponse
 *
 * @Transactional on register() ensures the user is saved atomically — if JWT
 * generation failed, the DB write rolls back.
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    // ── Register ───────────────────────────────────────────────
    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        log.info("Registration attempt for email: {}", request.getEmail());

        // ── Step 1: Email uniqueness check ─────────────────────
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(
                    "An account with email '" + request.getEmail() + "' already exists."
            );
        }

        // ── Step 2: Build User entity ──────────────────────────
        User user = User.builder()
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(request.getEmail().toLowerCase().trim())
                .password(passwordEncoder.encode(request.getPassword())) // BCrypt hash
                .phone(request.getPhone())
                .role(Role.ROLE_USER) // All new registrations get USER role
                .isEnabled(true)
                .isAccountNonExpired(true)
                .isAccountNonLocked(true)
                .isCredentialsNonExpired(true)
                .build();

        // ── Step 3: Persist to MySQL ───────────────────────────
        User savedUser = userRepository.save(user);
        log.info("New user registered: id={}, email={}", savedUser.getId(), savedUser.getEmail());

        // ── Step 4: Generate JWT ───────────────────────────────
        String token = jwtService.generateToken(savedUser);

        // ── Step 5: Build and return response ─────────────────
        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresAt(jwtService.extractExpirationAsLocalDateTime(token))
                .user(mapToUserResponse(savedUser))
                .build();
    }

    // ── Login ──────────────────────────────────────────────────
    @Override
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());

        try {
            // ── Step 1: Authenticate via Spring Security ────────
            // This internally:
            //  a) Calls userDetailsService.loadUserByUsername(email)
            //  b) Calls passwordEncoder.matches(raw, hashed)
            //  c) Throws BadCredentialsException if either fails
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail().toLowerCase().trim(),
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException e) {
            // Wrap in our custom exception for consistent API error handling
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        // ── Step 2: Load verified user from DB ─────────────────
        User user = userRepository.findByEmail(request.getEmail().toLowerCase().trim())
                .orElseThrow(() -> new InvalidCredentialsException("User not found."));

        // ── Step 3: Generate JWT ───────────────────────────────
        String token = jwtService.generateToken(user);
        log.info("User logged in successfully: id={}, email={}", user.getId(), user.getEmail());

        // ── Step 4: Build and return response ─────────────────
        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresAt(jwtService.extractExpirationAsLocalDateTime(token))
                .user(mapToUserResponse(user))
                .build();
    }

    // ── Private Helpers ────────────────────────────────────────
    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .profilePictureUrl(user.getProfilePictureUrl())
                .role(user.getRole())
                .isEnabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
