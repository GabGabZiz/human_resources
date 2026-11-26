package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.math.BigDecimal;

@Entity
@Table(name = "ranking_configuration", uniqueConstraints =
        @UniqueConstraint(name = "uq_ranking_configuration_name_version", columnNames = {"name", "version"}))
@Getter
@Setter
@NoArgsConstructor
public class RankingConfiguration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ranking_configuration") private Long id;

    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false) private Integer version;
    @Column(length = 500) private String description;
    @Column(nullable = false) private boolean active = true;
    @Column(name = "created_by", nullable = false, length = 200) private String createdBy;
    @Column(name = "strength_threshold", nullable = false, precision = 5, scale = 2)
    private BigDecimal strengthThreshold;
    @Column(name = "weakness_threshold", nullable = false, precision = 5, scale = 2)
    private BigDecimal weaknessThreshold;
    @Column(name = "minimum_compliance_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal minimumCompliancePercentage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supersedes_id", foreignKey = @ForeignKey(name = "fk_ranking_configuration_supersedes"))
    private RankingConfiguration supersedes;
}
