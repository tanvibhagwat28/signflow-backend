package com.signflow.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * ================================================================
 *  JwtAuthenticationFilter
 *
 *  Extends OncePerRequestFilter — guaranteed to run exactly once
 *  per HTTP request in the Spring Security filter chain.
 *
 *  Request Processing Flow:
 *  ─────────────────────────
 *  1. Extract "Authorization" header
 *  2. Validate it starts with "Bearer "
 *  3. Parse JWT and extract username (email)
 *  4. Load UserDetails from DB (or cache in future)
 *  5. Validate token signature and expiry
 *  6. If valid → set Authentication in SecurityContext
 *  7. Continue to the next filter
 *
 *  Why SecurityContextHolder?
 *  Spring Security reads the SecurityContext to determine if a
 *  request is authenticated. Once we set the Authentication
 *  object here, downstream controllers see a fully authenticated
 *  principal via @AuthenticationPrincipal.
 * ================================================================
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // ── Step 1: Read Authorization header ─────────────────
        final String authHeader = request.getHeader("Authorization");

        // ── Step 2: Skip if no Bearer token present ────────────
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // ── Step 3: Extract JWT (remove "Bearer " prefix) ──────
        final String jwt = authHeader.substring(7);
        String userEmail;

        try {
            userEmail = jwtService.extractUsername(jwt);
        } catch (Exception e) {
            log.warn("JWT extraction failed: {}", e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        // ── Step 4: Validate if not already authenticated ──────
        // SecurityContextHolder.getContext().getAuthentication() == null
        // means this request hasn't been authenticated yet in this thread.
        if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            // Load user from DB — throws UsernameNotFoundException if not found
            UserDetails userDetails = this.userDetailsService.loadUserByUsername(userEmail);

            // ── Step 5: Validate token ─────────────────────────
            if (jwtService.isTokenValid(jwt, userDetails)) {

                // ── Step 6: Create Authentication token ──────────
                // UsernamePasswordAuthenticationToken(principal, credentials, authorities)
                // credentials = null (we never store raw passwords in the context)
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                // Attach request metadata (IP, session ID) to the auth object
                authToken.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request)
                );

                // Set in the SecurityContext — this authenticates the request
                SecurityContextHolder.getContext().setAuthentication(authToken);

                log.debug("Authenticated user '{}' for request: {} {}",
                        userEmail, request.getMethod(), request.getRequestURI());
            }
        }

        // ── Step 7: Continue filter chain ─────────────────────
        filterChain.doFilter(request, response);
    }
}
