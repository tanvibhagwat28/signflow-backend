package com.signflow.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * ================================================================
 *  JwtProperties – Externalized JWT Configuration
 *
 *  Binds all jwt.* properties from application.yml into a
 *  strongly-typed bean. Injected into JwtService via @Autowired
 *  or constructor injection.
 *
 *  Benefits over @Value:
 *  • Grouped, cohesive access to related properties
 *  • Type safety (long for expiration, not String)
 *  • Easily testable — swap the bean in unit tests
 * ================================================================
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /** HMAC-SHA256 signing secret — must be ≥256 bits (32 chars) */
    private String secret;

    /** Access token TTL in milliseconds (default: 24 hours) */
    private long expiration;

    /** Refresh token TTL in milliseconds (default: 7 days) */
    private long refreshExpiration;

    /** Token prefix in Authorization header, e.g. "Bearer " */
    private String tokenPrefix;

    /** HTTP header name, e.g. "Authorization" */
    private String headerString;
}
