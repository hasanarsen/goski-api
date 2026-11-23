package com.goski.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goski.api.entity.Kullanici;
import com.goski.api.entity.enums.Rol;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(
            "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8)
    );

    @Test
    void generateTokenIncludesEmailRoleAndUserIdAndIsValid() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        Kullanici kullanici = Kullanici.builder()
                .id(42L)
                .email("abone@example.com")
                .rol(Rol.ABONE)
                .build();

        String token = jwtService.generateToken(kullanici);

        assertEquals("abone@example.com", jwtService.extractEmail(token));
        assertEquals("ABONE", jwtService.extractRole(token));
        assertEquals(42L, jwtService.extractUserId(token));
        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void rejectsExpiredToken() {
        JwtService jwtService = new JwtService(SECRET, -1_000);
        Kullanici kullanici = Kullanici.builder()
                .id(42L)
                .email("abone@example.com")
                .rol(Rol.ABONE)
                .build();

        String token = jwtService.generateToken(kullanici);

        assertThrows(JwtException.class, () -> jwtService.isTokenValid(token));
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        JwtService jwtService = new JwtService(SECRET, 60_000);
        String otherSecret = Base64.getEncoder().encodeToString(
                "abcdef0123456789abcdef0123456789".getBytes(StandardCharsets.UTF_8)
        );
        JwtService otherJwtService = new JwtService(otherSecret, 60_000);
        Kullanici kullanici = Kullanici.builder()
                .id(42L)
                .email("abone@example.com")
                .rol(Rol.ABONE)
                .build();

        String token = otherJwtService.generateToken(kullanici);

        assertThrows(JwtException.class, () -> jwtService.isTokenValid(token));
    }
}
