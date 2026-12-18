package com.workbench.rbac;

import com.workbench.rbac.config.JwtProperties;
import com.workbench.rbac.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "dGVzdC1vbmx5LXJiYWMtc2VjcmV0LWtleS1mb3Itand0LXNpZ25pbmctMzItYnl0ZXM=";
    private static final String OTHER_SECRET = "YW5vdGhlci10ZXN0LW9ubHktcmJhYy1zZWNyZXQta2V5LWZvci1qd3Qtc2lnbmluZy0zMi1ieXRlcw==";

    @Test
    void generatesAndParsesValidToken() {
        JwtService jwtService = new JwtService(new JwtProperties(SECRET, 15));

        JwtService.TokenResult result = jwtService.generateToken("alice", List.of("EDITOR"));
        Claims claims = jwtService.parseClaims(result.token());

        assertThat(claims.getSubject()).isEqualTo("alice");
        assertThat(claims.get("roles", List.class)).containsExactly("EDITOR");
        assertThat(result.expiresAt()).isAfter(claims.getIssuedAt().toInstant());
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        JwtService issuer = new JwtService(new JwtProperties(SECRET, 15));
        JwtService verifier = new JwtService(new JwtProperties(OTHER_SECRET, 15));

        String token = issuer.generateToken("alice", List.of("ADMIN")).token();

        assertThatThrownBy(() -> verifier.parseClaims(token))
                .isInstanceOf(SignatureException.class);
    }

    @Test
    void rejectsExpiredToken() {
        JwtService jwtService = new JwtService(new JwtProperties(SECRET, -5));

        String token = jwtService.generateToken("alice", List.of("VIEWER")).token();

        assertThatThrownBy(() -> jwtService.parseClaims(token))
                .isInstanceOf(ExpiredJwtException.class);
    }
}
