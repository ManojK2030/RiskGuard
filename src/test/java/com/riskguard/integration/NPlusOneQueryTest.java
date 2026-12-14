package com.riskguard.integration;

import com.riskguard.dto.PageResponse;
import com.riskguard.dto.RiskEntityResponse;
import com.riskguard.entity.RiskEntity;
import com.riskguard.entity.User;
import com.riskguard.repository.RiskEntityRepository;
import com.riskguard.repository.UserRepository;
import com.riskguard.service.RiskEntityService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the N+1 fix. Each entity in the list is submitted by a DIFFERENT user,
 * so if submittedBy were lazily loaded one-by-one this would cost 1 + 50 queries.
 */
@SpringBootTest
@ActiveProfiles("test")
class NPlusOneQueryTest {

    private static final int ROWS = 50;

    @Autowired private RiskEntityService riskEntityService;
    @Autowired private RiskEntityRepository riskEntityRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private EntityManagerFactory emf;

    @BeforeEach
    void seed() {
        if (riskEntityRepository.countByDeletedFalse() >= ROWS) return;
        for (int i = 0; i < ROWS; i++) {
            User u = userRepository.save(User.builder().username("nplus" + i).password("x")
                    .email("nplus" + i + "@x.com").role(User.Role.ANALYST).build());
            riskEntityRepository.save(RiskEntity.builder().entityType(RiskEntity.EntityType.TRANSACTION)
                    .amount(BigDecimal.TEN).submittedBy(u).build());
        }
    }

    @Test
    void listingAPage_usesConstantNumberOfQueries_notOnePerRow() {
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        PageResponse<RiskEntityResponse> page = riskEntityService.getAll(null, PageRequest.of(0, ROWS));

        assertThat(page.content()).hasSize(ROWS);
        assertThat(page.content()).allMatch(r -> r.getSubmittedByUsername() != null);
        // 1 SELECT ... JOIN users for the rows + 1 COUNT for pagination metadata.
        assertThat(stats.getPrepareStatementCount()).isLessThanOrEqualTo(2);
    }
}
