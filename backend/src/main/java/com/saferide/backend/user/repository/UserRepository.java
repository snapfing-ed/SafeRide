package com.saferide.backend.user.repository;

import com.saferide.backend.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    // ─── Stats ────────────────────────────────────────────────────────────
    long countByRole(User.Role role);

    /**
     * Weekly registration counts per role for the last :weeks weeks, for
     * the admin analytics dashboard (RegistrationTrendsChart). Buckets by
     * ISO week start (Monday) so labels are stable regardless of when the
     * query runs during the week.
     */
    @org.springframework.data.jpa.repository.Query(value = """
            SELECT DATE_TRUNC('week', created_at) AS week_start,
                   role,
                   COUNT(*) AS user_count
            FROM users
            WHERE created_at >= NOW() - (CAST(:weeks AS text) || ' weeks')::interval
            GROUP BY DATE_TRUNC('week', created_at), role
            ORDER BY week_start ASC
            """, nativeQuery = true)
    java.util.List<Object[]> findWeeklyRegistrationTrends(@org.springframework.data.repository.query.Param("weeks") int weeks);
}
