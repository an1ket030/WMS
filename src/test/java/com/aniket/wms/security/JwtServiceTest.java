package com.aniket.wms.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "unit-test-jwt-signing-key-that-is-at-least-thirty-two-bytes-long", 3_600_000
    );

    @Test
    void shouldGenerateTokenForAuthenticatedUser() {
        UserDetails user = userDetails("staff@example.com", "ROLE_STAFF");

        String token = jwtService.generateToken(user);

        assertEquals("staff@example.com", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, user));
        assertEquals(3_600, jwtService.getExpirationSeconds());
    }

    @Test
    void shouldNotValidateTokenForAnotherAccount() {
        String token = jwtService.generateToken(userDetails("staff@example.com", "ROLE_STAFF"));

        assertFalse(jwtService.isTokenValid(token, userDetails("other@example.com", "ROLE_STAFF")));
    }

    private UserDetails userDetails(String email, String authority) {
        return User.withUsername(email).password("{noop}unused").authorities(authority).build();
    }
}
