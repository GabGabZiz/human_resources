package bo.ucb.rrhh.reclutamiento.candidate.domain;

import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "candidate_duplicate_case", uniqueConstraints =
        @UniqueConstraint(name = "uq_candidate_duplicate_pair", columnNames = {
                "id_candidate_a", "id_candidate_b"
        }))
@Getter
@Setter
@NoArgsConstructor
public class CandidateDuplicateCase extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_candidate_duplicate_case")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_candidate_a", nullable = false,
            foreignKey = @ForeignKey(name = "fk_candidate_duplicate_a"))
    private Candidate candidateA;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_candidate_b", nullable = false,
            foreignKey = @ForeignKey(name = "fk_candidate_duplicate_b"))
    private Candidate candidateB;

    @Column(name = "match_score", nullable = false)
    private int matchScore;

    @Column(nullable = false, columnDefinition = "text")
    private String reasons;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CandidateDuplicateStatus status = CandidateDuplicateStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CandidateDuplicateResolution resolution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_primary_candidate",
            foreignKey = @ForeignKey(name = "fk_candidate_duplicate_primary"))
    private Candidate primaryCandidate;

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;

    @Column(name = "resolved_by", length = 100)
    private String resolvedBy;
}
