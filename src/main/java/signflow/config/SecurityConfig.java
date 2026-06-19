package com.signflow.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.signflow.security.jwt.JwtAuthenticationFilter;

import lombok.RequiredArgsConstructor;

/**
 * ================================================================
 * SecurityConfig – Spring Security 6 Configuration
 *
 * Key Architectural Decisions: ─────────────────────────────
 *
 * 1. STATELESS Session Management No HttpSession is created or used. Every
 * request must carry a valid JWT. This enables horizontal scaling (no sticky
 * sessions or shared session storage needed).
 *
 * 2. CSRF Disabled Safe for stateless REST APIs. CSRF protection is only needed
 * for cookie-based session authentication (browsers auto-send cookies). Our JWT
 * is sent in the Authorization header — not a cookie — so CSRF attacks cannot
 * occur.
 *
 * 3. DaoAuthenticationProvider Wires our UserDetailsService + BCrypt encoder
 * into Spring Security's authentication pipeline. Used by AuthenticationManager
 * during login to verify credentials.
 *
 * 4. @EnableMethodSecurity Activates @PreAuthorize / @PostAuthorize on
 * controllers and services (e.g., @PreAuthorize("hasRole('ADMIN')")).
 *
 * 5. JwtAuthenticationFilter before UsernamePasswordAuthenticationFilter Our
 * JWT filter runs first, reads the Bearer token, and sets the SecurityContext.
 * If it fails, the request continues unauthenticated and 401 is returned by
 * Spring Security.
 * ================================================================
 */
@Configuration

@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UserDetailsService userDetailsService;

    // ── Whitelisted Endpoints (no auth required) ──────────────
    private static final String[] PUBLIC_ENDPOINTS = {
        "/auth/**",
        "/v3/api-docs/**",
        "/v3/api-docs.yaml",
        "/swagger-ui/**",
        "/swagger-ui.html",
        "/actuator/health",
        "/uploads/**"
    };

    // ── Security Filter Chain ─────────────────────────────────
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // ── CSRF: disabled (stateless JWT API) ──────────────
                .csrf(AbstractHttpConfigurer::disable)
                // ── CORS: configured for React frontend ─────────────
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // ── Authorization Rules ──────────────────────────────
                .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
                )
                // ── Session: STATELESS (no HttpSession) ─────────────
                .sessionManagement(session
                        -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                // ── Authentication Provider ──────────────────────────
                .authenticationProvider(authenticationProvider())
                // ── JWT Filter before default auth filter ───────────
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    // ── Authentication Provider ────────────────────────────────
    /**
     * DaoAuthenticationProvider: - Uses our UserDetailsService to load users
     * from MySQL - Uses BCrypt to verify hashed passwords - Plugged into
     * AuthenticationManager below
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    /**
     * AuthenticationManager is needed by AuthService to authenticate login
     * requests via manager.authenticate(token).
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {
        return config.getAuthenticationManager();
    }

    // ── Password Encoder ──────────────────────────────────────
    /**
     * BCrypt with default strength (10 rounds). Never store raw passwords.
     * BCrypt is adaptive — you can increase rounds in the future without
     * breaking existing hashes.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ── CORS Configuration ────────────────────────────────────
    /**
     * Allows the React frontend (localhost:5173) to call our API. In
     * production, replace "*" origins with your actual domain.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(
                "http://localhost:5173", // Vite dev server
                "http://localhost:3000", // CRA dev server
                "http://localhost:4173",
                "http://localhost:8080"
        ));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Requested-With"));
        config.setExposedHeaders(List.of("Authorization"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
