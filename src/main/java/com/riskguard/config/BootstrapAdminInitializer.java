package com.riskguard.config;

import com.riskguard.entity.User;
import com.riskguard.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Public registration only creates VIEWERs, so the very first ADMIN has to come
 * from somewhere. If ADMIN_USERNAME / ADMIN_PASSWORD are set, this creates that
 * account at startup (once - it is skipped if the username already exists).
 */
@Component
@RequiredArgsConstructor
public class BootstrapAdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${riskguard.bootstrap-admin.username:}")
    private String username;

    @Value("${riskguard.bootstrap-admin.password:}")
    private String password;

    @Value("${riskguard.bootstrap-admin.email:admin@riskguard.local}")
    private String email;

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() || password.isBlank()) {
            return;
        }
        if (userRepository.existsByUsername(username)) {
            return;
        }
        userRepository.save(User.builder()
                .username(username)
                .password(passwordEncoder.encode(password))
                .email(email)
                .role(User.Role.ADMIN)
                .build());
        log.info("Created bootstrap ADMIN account '{}'", username);
    }
}
