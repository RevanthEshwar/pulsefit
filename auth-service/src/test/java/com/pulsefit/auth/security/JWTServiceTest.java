
package com.pulsefit.auth.security;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JWTServiceTest {

    private JWTService jwtService;

    @BeforeEach
    void setUp() {

        String secret =
                "PulseFitSecretKeyForJWTTesting123456789012";

        jwtService = new JWTService(secret);
    }

    @Test
    void testGenerateToken() {

        String token =
                jwtService.generateToken("revanth", "USER");

        assertNotNull(token);
        assertFalse(token.isEmpty());
    }

    @Test
    void testExtractUsername() {

        String token =
                jwtService.generateToken("revanth", "USER");

        assertEquals(
                "revanth",
                jwtService.extractUsername(token)
        );
    }

    @Test
    void testExtractRole() {

        String token =
                jwtService.generateToken("revanth", "ADMIN");

        assertEquals(
                "ADMIN",
                jwtService.extractRole(token)
        );
    }

    @Test
    void testValidToken() {

        String token =
                jwtService.generateToken("revanth", "USER");

        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void testInvalidToken() {

        assertFalse(
                jwtService.isTokenValid("invalid-token")
        );
    }
}
