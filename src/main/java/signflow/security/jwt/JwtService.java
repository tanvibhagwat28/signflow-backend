package com.signflow.security.jwt;

import com.signflow.config.JwtProperties;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * ================================================================
 *  JwtService – JWT Token Lifecycle Management
 *
 *  Responsibilities:
 *  ─────────────────
 *  1. generateToken(UserDetails)  → Create signed JWT
 *  2. extractUsername(token)      → Parse subject claim
 *  3. isTokenValid(token, user)   → Validate signature + expiry
 *  4. extractExpiration(token)    → Get expiry Date
 *
 *  Library: io.jsonwebtoken (JJWT) 0.12.x
 *  Algorithm: HMAC-SHA256 (HS256) — symmetric key signing
 *
 *  Token Structure:
 *  ─────────────────
 *  Header:  { "alg": "HS256", "typ": "JWT" }
 *  Payload: { "sub": "user@email.com",
 *              "role": "ROLE_USER",
 *              "iat": 1713000000,
 *              "exp": 1713086400 }
 *  Signature: HMAC-SHA256(base64(header) + "." + base64(payload), secret)
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties jwtProperties;

    // ── Token Generation ───────────────────────────────────────

    /**
     * Generates a JWT access token with the user's email as subject
     * and their role as an additional claim.
     *
     * @param userDetails Spring Security UserDetails (our User entity)
     * @return signed JWT string
     */
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> extraClaims = new HashMap<>();
        // Add role claim so the frontend can make UI decisions
        extraClaims.put("role", userDetails.getAuthorities()
                .stream()
                .findFirst()
                .map(Object::toString)
                .orElse("ROLE_USER"));
        return buildToken(extraClaims, userDetails, jwtProperties.getExpiration());
    }

    /**
     * Generates a token with custom extra claims.
     * Used when you need to embed additional payload data.
     */
    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return buildToken(extraClaims, userDetails, jwtProperties.getExpiration());
    }

    private String buildToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails,
            long expiration
    ) {
        return Jwts.builder()
                .claims(extraClaims)
                .subject(userDetails.getUsername())           // email
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    // ── Token Validation ───────────────────────────────────────

    /**
     * Validates a JWT token against a UserDetails object.
     *
     * Checks:
     *  1. Username in token matches the loaded UserDetails
     *  2. Token has not expired
     *
     * @param token       the raw JWT string (without "Bearer " prefix)
     * @param userDetails the loaded UserDetails to compare against
     * @return true if valid, false otherwise
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    // ── Claims Extraction ──────────────────────────────────────

    /**
     * Extracts the subject (email) from the token.
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extracts the expiration date from the token.
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Returns the token expiry as LocalDateTime (timezone-aware).
     * Used to populate AuthResponse.expiresAt.
     */
    public LocalDateTime extractExpirationAsLocalDateTime(String token) {
        return extractExpiration(token)
                .toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }

    /**
     * Generic claim extractor using a Function resolver.
     * Allows callers to extract any claim in a type-safe way.
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // ── Signing Key ────────────────────────────────────────────

    /**
     * Derives a SecretKey from the configured base64-encoded secret.
     * JJWT 0.12.x requires Keys.hmacShaKeyFor() for HS256.
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtProperties.getSecret());
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
