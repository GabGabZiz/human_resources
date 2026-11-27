package bo.ucb.rrhh.reclutamiento.security.repository;

import bo.ucb.rrhh.reclutamiento.security.domain.AuthSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface AuthSessionRepository extends JpaRepository<AuthSession, Long> {
    @EntityGraph(attributePaths = {"user", "user.userType"})
    Optional<AuthSession> findByTokenHashAndRevokedAtIsNullAndExpiresAtAfter(String tokenHash, OffsetDateTime now);
    void deleteByExpiresAtBefore(OffsetDateTime now);
}
