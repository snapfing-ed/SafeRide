package com.saferide.backend.auth.security.jwt;

import com.saferide.backend.config.JwtProperties;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * JWT utility component for SafeRide.
 *
 * Responsibilities:
 *  - Generate access tokens and refresh tokens
 *  - Validate tokens
 *  - Extract claims (username, role, expiry, etc.)
 *
 * Uses HMAC-SHA256 (HS256) for signing.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtUtils {

    private final JwtProperties jwtProperties;

    // ─── Token Generation ───────────────────────────────────────────────────
    /**
     * Generate a short-lived access token.
     *
     * @param userDetails authenticated user
     * @return signed JWT string
     */
    public String generateAccessToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        // Embed roles so the filter can authorize without a DB call
        claims.put("roles", userDetails.getAuthorities().stream()
                .map(a -> a.getAuthority())
                .toList());
        claims.put("type", "access");

        return buildToken(claims, userDetails.getUsername(), jwtProperties.getAccessTokenExpiryMs());
    }

    /**
     * Generate a long-lived refresh token.
     * Refresh tokens carry minimal claims – only used to issue new access tokens.
     *
     * @param userDetails authenticated user
     * @return signed JWT string
     */
    public String generateRefreshToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "refresh");

        return buildToken(claims, userDetails.getUsername(), jwtProperties.getRefreshTokenExpiryMs());
    }

    // ─── Token Validation ──────────────────────────────────────────────────

    /**
     * Validate a token against the stored user details.
     *
     * @param token       raw JWT string
     * @param userDetails the user to validate against
     * @return true if token is valid and belongs to this user
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    /**
     * Quick structural/signature validation without a UserDetails lookup.
     * Useful in filters before the DB call.
     *
     * @param token raw JWT string
     * @return true if the token parses and verifies correctly
     */
    public boolean isTokenStructurallyValid(String token) {
        try {
            getParser().parseSignedClaims(token);
            return true;
        } catch (MalformedJwtException e) {
            log.warn("JWT: malformed token");
        } catch (ExpiredJwtException e) {
            log.warn("JWT: token expired");
        } catch (UnsupportedJwtException e) {
            log.warn("JWT: unsupported token");
        } catch (IllegalArgumentException e) {
            log.warn("JWT: empty claims");
        } catch (JwtException e) {
            log.warn("JWT: invalid signature or other error");
        }
        return false;
    }

    // ─── Claims Extraction ─────────────────────────────────────────────────

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public String extractTokenType(String token) {
        return extractClaim(token, claims -> claims.get("type", String.class));
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    // ─── Private Helpers ───────────────────────────────────────────────────

    private String buildToken(Map<String, Object> extraClaims, String subject, long expiryMs) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(extraClaims)
                .subject(subject)
                .issuer(jwtProperties.getIssuer())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expiryMs))
                .signWith(getSigningKey())
                .compact();
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Claims extractAllClaims(String token) {
        return getParser()
                .parseSignedClaims(token)
                .getPayload();
    }

    private JwtParser getParser() {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}