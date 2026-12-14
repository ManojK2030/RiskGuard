package com.riskguard.security;

import com.riskguard.entity.User;
import com.riskguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Resolves the logged-in user from the Authentication that JwtAuthenticationFilter
 * put in the SecurityContext. The client never sends its own user id (it could lie).
 */
@Component
@RequiredArgsConstructor
public class CurrentUser {

    private final UserRepository userRepository;

    /**
     * Returns a JPA reference (no SELECT) - enough to set a foreign key such as
     * submitted_by or performed_by. Must be called inside a transaction.
     */
    public User from(Authentication authentication) {
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return userRepository.getReferenceById(principal.getId());
    }
}
