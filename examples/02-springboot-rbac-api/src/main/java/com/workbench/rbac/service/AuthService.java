package com.workbench.rbac.service;

import com.workbench.rbac.domain.Role;
import com.workbench.rbac.domain.User;
import com.workbench.rbac.dto.AuthResponse;
import com.workbench.rbac.dto.LoginRequest;
import com.workbench.rbac.dto.RegisterRequest;
import com.workbench.rbac.dto.UserResponse;
import com.workbench.rbac.exception.ConflictException;
import com.workbench.rbac.exception.ResourceNotFoundException;
import com.workbench.rbac.repository.RoleRepository;
import com.workbench.rbac.repository.UserRepository;
import com.workbench.rbac.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    private static final String DEFAULT_ROLE = "VIEWER";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ConflictException("Username is already taken: " + request.username());
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email is already registered: " + request.email());
        }

        // Least-privilege default: self-registered accounts always start as VIEWER.
        Role viewerRole = roleRepository.findByName(DEFAULT_ROLE)
                .orElseThrow(() -> new IllegalStateException("Default role not seeded: " + DEFAULT_ROLE));

        User user = new User(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password()),
                Set.of(viewerRole)
        );
        User saved = userRepository.save(user);
        return issueToken(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );

        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.username()));
        return issueToken(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return UserResponse.from(user);
    }

    private AuthResponse issueToken(User user) {
        List<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .sorted()
                .toList();
        JwtService.TokenResult tokenResult = jwtService.generateToken(user.getUsername(), roles);
        return new AuthResponse(tokenResult.token(), "Bearer", tokenResult.expiresAt(), UserResponse.from(user));
    }
}
