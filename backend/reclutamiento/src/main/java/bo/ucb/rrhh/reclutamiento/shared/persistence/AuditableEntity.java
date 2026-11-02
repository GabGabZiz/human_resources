package bo.ucb.rrhh.reclutamiento.shared.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Getter
@Setter
@MappedSuperclass
public abstract class AuditableEntity {

    @Column(name = "tx_user", nullable = false, length = 100)
    private String txUser;

    @Column(name = "tx_host", nullable = false, length = 255)
    private String txHost;

    @CreationTimestamp
    @Column(name = "tx_date", nullable = false, updatable = false)
    private OffsetDateTime txDate;
}
