package com.riskguard.service;

import com.riskguard.dto.AuthResponse;
import com.riskguard.dto.LoginRequest;
import com.riskguard.dto.RegisterRequest;
import com.riskguard.entity.User;
import com.riskguard.exception.DuplicateResourceException;
import com.riskguard.repository.UserRepository;
import com.riskguard.security.JwtService;
import com.riskguard.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("Username already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered");
        }

        // Self-registration never lets the caller pick a role - otherwise anyone
        // could sign up as ADMIN and RBAC would be meaningless.
        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword())) // hash it - NEVER store raw
                .email(request.getEmail())
                .role(User.Role.VIEWER)
                .build();

        userRepository.save(user);

        String token = jwtService.generateToken(new UserPrincipal(user));
        return new AuthResponse(token, user.getUsername(), user.getRole().name());
    }

    public AuthResponse login(LoginRequest request) {
        // Looks the user up via UserDetailsService, checks the password against
        // the BCrypt hash, and throws BadCredentialsException (-> 401) on mismatch.
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        // The authenticated principal already holds id/username/role - no second DB lookup needed.
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);

        return new AuthResponse(token, principal.getUsername(), principal.getRole().name());
    }
}
