// JWT is just for authorization and not authentication, 
// so we don't need to store user details in the token. 
// We only need a unique identifier (like user ID) and maybe some basic info (like roles) for authorization checks.
// The actual authentication (verifying username/password) is done separately when the user logs in, 
// and then we issue a JWT with the necessary claims.

package com.saferide.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;    


/**
 * Binds JWT-related values from application.yml under the {@code saferide.jwt} prefix.
 *
 * Example application.yml:
 * <pre>
 * saferide:
 *   jwt:
 *     secret: your-256-bit-secret-key-here
 *     access-token-expiry-ms: 900000        # 15 minutes
 *     refresh-token-expiry-ms: 604800000    # 7 days
 *     issuer: saferide-api
 * </pre>
 */

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "saferide.jwt")

public class JwtProperties {
    private String secret;              // HMAC-SHA256 secret key must be at least 256 bits (32 char)
    private long accessTokenExpiryMs = 900_000L;   // e.g., 15 minutes = 900000 ms
    private long refreshTokenExpiryMs = 604_800_000L;  // e.g., 7 days = 604800000 ms
    private String issuer = "saferide-api";              // e.g., "saferide-api"
}
