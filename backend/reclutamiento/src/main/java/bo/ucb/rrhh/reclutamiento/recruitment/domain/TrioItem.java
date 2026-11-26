package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "trio_item", uniqueConstraints =
        @UniqueConstraint(name = "uq_trio_item_postulation",
                columnNames = {"id_trio", "id_postulation"}))
@Getter
@Setter
@NoArgsConstructor
public class TrioItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_trio_item") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_trio", nullable = false,
            foreignKey = @ForeignKey(name = "fk_trio_item_trio"))
    private Trio trio;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_postulation", nullable = false,
            foreignKey = @ForeignKey(name = "fk_trio_item_postulation"))
    private Postulation postulation;

    @Column(columnDefinition = "text") private String comment;
    @Column(nullable = false, precision = 7, scale = 2) private BigDecimal score;
    @Column(name = "profile_completion_percentage", precision = 5, scale = 2)
    private BigDecimal profileCompletionPercentage;
    @Column(name = "requirement_compliance_percentage", precision = 5, scale = 2)
    private BigDecimal requirementCompliancePercentage;
    @Column(name = "mandatory_requirements_met")
    private Boolean mandatoryRequirementsMet;
}

