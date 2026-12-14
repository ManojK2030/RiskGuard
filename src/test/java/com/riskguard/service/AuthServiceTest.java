package com.riskguard.service;

import com.riskguard.dto.RegisterRequest;
import com.riskguard.entity.User;
import com.riskguard.exception.DuplicateResourceException;
import com.riskguard.repository.UserRepository;
import com.riskguard.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_throwsException_whenUsernameAlreadyTaken() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("manoj");
        request.setPassword("SecurePass123");
        request.setEmail("manoj@example.com");

        when(userRepository.existsByUsername("manoj")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already taken");

        // Confirms we never even tried to hash a password or save a user
        // once the duplicate check failed - no wasted/incorrect work.
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_hashesPassword_beforeSaving() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("newuser");
        request.setPassword("PlainPass123");
        request.setEmail("newuser@example.com");

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode("PlainPass123")).thenReturn("hashed-value");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtService.generateToken(any())).thenReturn("fake-jwt-token");

        authService.register(request);

        verify(passwordEncoder).encode("PlainPass123");
        verify(userRepository).save(argThat(user -> user.getPassword().equals("hashed-value")));
    }

    @Test
    void register_alwaysCreatesViewer_soNobodyCanSelfAssignAdmin() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("sneaky");
        request.setPassword("PlainPass123");
        request.setEmail("sneaky@example.com");

        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed-value");
        when(jwtService.generateToken(any())).thenReturn("fake-jwt-token");

        assertThat(authService.register(request).getRole()).isEqualTo("VIEWER");
        verify(userRepository).save(argThat(user -> user.getRole() == User.Role.VIEWER));
    }
}