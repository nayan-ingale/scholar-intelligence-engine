package com.leap.sdi.security;

import com.leap.sdi.common.enums.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * HS256 JWT issue/verify (LLD §15). Secret from {@code JWT_SECRET} env (a dev default keeps boot
 * working without one). Email-only login — no passwords; the token carries the role + principal id
 * + name so {@link JwtAuthFilter} can build the {@link CurrentUser} without a DB hit.
 */
@Service
public class JwtService {

    private static final long TTL_HOURS = 24;

    private final SecretKey key;

    public JwtService(@Value("${JWT_SECRET:dev-only-secret-change-me-0123456789abcdef0123456789abcdef}")
                      String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        // HS256 needs a ≥256-bit key; pad short dev secrets so boot never fails.
        if (bytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(bytes, 0, padded, 0, bytes.length);
            bytes = padded;
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    /** Issue a role-scoped token for a principal. */
    public String issue(String principalId, Role role, String name) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(principalId)
                .claim("role", role.name())
                .claim("name", name)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(TTL_HOURS, ChronoUnit.HOURS)))
                .signWith(key)
                .compact();
    }

    /** Verify + parse a token into a {@link CurrentUser}, or null if invalid/expired. */
    public CurrentUser parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Role role = Role.valueOf(claims.get("role", String.class));
            String name = claims.get("name", String.class);
            return new CurrentUser(role, claims.getSubject(), name);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
