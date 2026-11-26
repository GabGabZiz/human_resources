package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "trio_item_criterion_result", uniqueConstraints =
        @UniqueConstraint(name = "uq_trio_item_result_criterion",
                columnNames = {"id_trio_item", "id_trio_criterion"}))
@Getter
@Setter
@NoArgsConstructor
public class TrioItemCriterionResult {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_trio_item_criterion_result") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_trio_item", nullable = false,
            foreignKey = @ForeignKey(name = "fk_trio_item_result_item"))
    private TrioItem trioItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_trio_criterion", nullable = false,
            foreignKey = @ForeignKey(name = "fk_trio_item_result_criterion"))
    private TrioCriterion criterion;

    @Column(name = "completion_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal completionPercentage;

    @Column(name = "weighted_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal weightedScore;
}
