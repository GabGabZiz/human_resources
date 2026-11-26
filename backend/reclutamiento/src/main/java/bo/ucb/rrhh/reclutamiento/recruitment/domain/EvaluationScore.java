package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "evaluation_score", uniqueConstraints =
        @UniqueConstraint(name = "uq_evaluation_score_criterion",
                columnNames = {"id_postulation", "criterion_code"}))
@Getter
@Setter
@NoArgsConstructor
public class EvaluationScore {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_evaluation_score") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_postulation", nullable = false,
            foreignKey = @ForeignKey(name = "fk_evaluation_score_evaluation"))
    private CandidateEvaluation evaluation;

    @Column(name = "criterion_code", nullable = false, length = 40)
    private String criterionCode;

    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal score;
}
