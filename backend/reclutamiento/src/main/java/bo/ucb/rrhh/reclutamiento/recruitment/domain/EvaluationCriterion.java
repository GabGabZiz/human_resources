package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "evaluation_criterion")
@Getter
@Setter
@NoArgsConstructor
public class EvaluationCriterion {
    @Id @Column(length = 40) private String code;
    @Column(nullable = false, length = 120) private String label;
    @Column(nullable = false, length = 500) private String description;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal weight;
    @Column(name = "display_order", nullable = false) private Integer displayOrder;
}
