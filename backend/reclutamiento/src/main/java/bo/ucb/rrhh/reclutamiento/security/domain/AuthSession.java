package bo.ucb.rrhh.reclutamiento.security.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "auth_session")
@Getter @Setter @NoArgsConstructor
public class AuthSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_auth_session") private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_user", nullable = false) private AppUser user;
    @Column(name = "token_hash", nullable = false, unique = true, length = 64) private String tokenHash;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @Column(name = "expires_at", nullable = false) private OffsetDateTime expiresAt;
    @Column(name = "last_used_at", nullable = false) private OffsetDateTime lastUsedAt;
    @Column(name = "revoked_at") private OffsetDateTime revokedAt;
}
