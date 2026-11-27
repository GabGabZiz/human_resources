package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "candidate_evaluation")
@Getter
@Setter
@NoArgsConstructor
public class CandidateEvaluation {
    @Id
    @Column(name = "id_postulation")
    private Long postulationId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "id_postulation", foreignKey = @ForeignKey(name = "fk_candidate_evaluation_postulation"))
    private Postulation postulation;

    @Column(length = 200) private String evaluator;
    @Column(columnDefinition = "text") private String comment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20) private EvaluationStatus status;

    @Column(name = "total_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal totalScore;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
