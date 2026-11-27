package bo.ucb.rrhh.reclutamiento.security.repository;

import bo.ucb.rrhh.reclutamiento.security.domain.PasswordResetToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    @EntityGraph(attributePaths = {"user", "user.userType"})
    Optional<PasswordResetToken> findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(String tokenHash, OffsetDateTime now);
    void deleteByUserId(Long userId);
}
