package com.aniket.wms.service;

import com.aniket.wms.domain.entity.User;
import com.aniket.wms.domain.enums.Role;
import com.aniket.wms.domain.exception.DuplicateResourceException;
import com.aniket.wms.dto.request.LoginRequest;
import com.aniket.wms.dto.request.RegisterRequest;
import com.aniket.wms.dto.response.AuthResponse;
import com.aniket.wms.dto.response.UserResponse;
import com.aniket.wms.mapper.UserMapper;
import com.aniket.wms.repository.UserRepository;
import com.aniket.wms.security.JwtService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public AuthService(
            UserRepository users,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserMapper userMapper
    ) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        boolean firstUser = users.count() == 0;
        if (!firstUser && !currentUserIsAdmin()) {
            throw new AccessDeniedException("Only an administrator may register additional users");
        }
        String normalizedEmail = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("A user with this email already exists");
        }

        Role assignedRole = firstUser ? Role.ADMIN : request.role() == null ? Role.STAFF : request.role();
        User user = new User(
                request.name(), normalizedEmail, passwordEncoder.encode(request.password()), assignedRole
        );
        return userMapper.toResponse(users.save(user));
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );
        UserDetails principal = (UserDetails) authentication.getPrincipal();
        User user = users.findByEmailIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new AccessDeniedException("The authenticated account is unavailable"));
        return new AuthResponse(jwtService.generateToken(principal), "Bearer", jwtService.getExpirationSeconds(),
                userMapper.toResponse(user));
    }

    private boolean currentUserIsAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }
}
