package com.riskguard.service;

import com.riskguard.dto.UserResponse;
import com.riskguard.entity.User;
import com.riskguard.exception.ResourceNotFoundException;
import com.riskguard.repository.UserRepository;
import com.riskguard.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    @Transactional(readOnly = true)
    public List<UserResponse> getAll() {
        return userRepository.findAll().stream().map(UserResponse::fromEntity).toList();
    }

    @Transactional
    public UserResponse updateRole(Long userId, User.Role newRole, Authentication authentication) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        User.Role oldRole = user.getRole();
        user.setRole(newRole);

        auditService.log("ROLE_CHANGED", currentUser.from(authentication), null,
                "User " + user.getUsername() + ": " + oldRole + " -> " + newRole);
        return UserResponse.fromEntity(user);
    }
}
