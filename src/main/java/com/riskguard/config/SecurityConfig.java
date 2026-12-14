package com.riskguard.config;

import com.riskguard.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity   // turns on @PreAuthorize("hasRole('ADMIN')") on controller methods
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CSRF protection defends against a browser-session-cookie being
            // reused across sites. We're not using cookies/sessions at all -
            // auth is a bearer token the client sends explicitly - so CSRF
            // doesn't apply here. Disabling it for a stateless JWT API is the
            // correct, standard choice, not a shortcut.
            .csrf(csrf -> csrf.disable())

            // This is the concrete implementation of "stateless auth" -
            // tells Spring Security "never create or read an HttpSession for
            // this app." Every request must prove who it is via its own JWT,
            // every time. This is what makes horizontal scaling possible:
            // any server instance can validate any request independently.
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exception -> exception
                // 401: no token / invalid token / expired token
                .authenticationEntryPoint((request, response, authException) ->
                    writeJsonError(response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", "Valid JWT required"))
                // 403: valid token, but the role is not allowed for this URL
                .accessDeniedHandler((request, response, accessDeniedException) ->
                    writeJsonError(response, HttpServletResponse.SC_FORBIDDEN, "Forbidden",
                        "You do not have permission to perform this action"))
            )

            .authorizeHttpRequests(auth -> auth
                // Public: no token required to reach these
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // Everything else requires a valid, authenticated request.
                // Fine-grained role checks (ADMIN vs ANALYST vs VIEWER) are
                // done with @PreAuthorize on each controller method/class.
                .anyRequest().authenticated()
            )

            // Insert our filter BEFORE Spring's built-in username/password filter.
            // Order matters: we want token-based identity resolved first, so that
            // by the time authorizeHttpRequests() checks "is this authenticated?",
            // the answer is already known.
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // DaoAuthenticationProvider is Spring Security's built-in provider that
    // knows how to check a username/password pair against a UserDetailsService
    // + PasswordEncoder. Used only during login, not on every request.
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    // Exposes Spring Security's AuthenticationManager as a bean so the login
    // endpoint (AuthService) can call authenticationManager.authenticate(...).
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    private static void writeJsonError(HttpServletResponse response, int status, String error, String message)
            throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"status\": " + status + ", \"error\": \"" + error
                + "\", \"message\": \"" + message + "\"}");
    }
}
