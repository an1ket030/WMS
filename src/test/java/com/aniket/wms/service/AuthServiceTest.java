package com.aniket.wms.service;

import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.enums.Role;
import com.aniket.wms.dto.request.LoginRequest;
import com.aniket.wms.dto.request.RegisterRequest;
import com.aniket.wms.dto.response.UserResponse;
import com.aniket.wms.mapper.UserMapper;
import com.aniket.wms.repository.UserRepository;
import com.aniket.wms.security.JwtService;
import com.aniket.wms.security.WmsUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository users;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;
    @Mock private UserMapper userMapper;
    @InjectMocks private AuthService authService;

    @AfterEach
    void clearSecurityContext() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void shouldMakeFirstRegisteredAccountAdminAndHashPassword() {
        when(users.count()).thenReturn(0L);
        when(users.existsByEmailIgnoreCase("first@example.com")).thenReturn(false);
        when(passwordEncoder.encode("a-strong-password")).thenReturn("bcrypt-hash");
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            return new UserResponse(null, saved.getName(), saved.getEmail(), saved.getRole(), true, null, null);
        });

        UserResponse result = authService.register(new RegisterRequest(
                "First Admin", "first@example.com", "a-strong-password", Role.STAFF
        ));

        assertEquals(Role.ADMIN, result.role());
        verify(users).save(org.mockito.ArgumentMatchers.argThat(user ->
                user.getRole() == Role.ADMIN && user.getPasswordHash().equals("bcrypt-hash")));
    }

    @Test
    void shouldRequireAdminForFurtherRegistrations() {
        when(users.count()).thenReturn(1L);

        assertThrows(AccessDeniedException.class, () -> authService.register(new RegisterRequest(
                "New Staff", "staff@example.com", "a-strong-password", Role.STAFF
        )));
        verify(users, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void shouldReturnBearerTokenAfterValidLogin() {
        User user = new User("Manager", "manager@example.com", "bcrypt-hash", Role.MANAGER);
        WmsUserDetails principal = new WmsUserDetails(user);
        Authentication authenticated = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities()
        );
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authenticated);
        when(users.findByEmailIgnoreCase("manager@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(principal)).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(3_600L);
        when(userMapper.toResponse(user)).thenReturn(
                new UserResponse(null, "Manager", "manager@example.com", Role.MANAGER, true, null, null)
        );

        var response = authService.login(new LoginRequest("MANAGER@example.com", "secret-password"));

        assertEquals("jwt-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3_600L, response.expiresInSeconds());
        verify(authenticationManager).authenticate(any(Authentication.class));
    }
}
