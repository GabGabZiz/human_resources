package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "ranking_configuration_criterion", uniqueConstraints =
        @UniqueConstraint(name = "uq_ranking_configuration_criterion_area",
                columnNames = {"id_ranking_configuration", "area_code"}))
@Getter
@Setter
@NoArgsConstructor
public class RankingConfigurationCriterion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ranking_configuration_criterion") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_ranking_configuration", nullable = false,
            foreignKey = @ForeignKey(name = "fk_ranking_configuration_criterion_config"))
    private RankingConfiguration configuration;

    @Enumerated(EnumType.STRING)
    @Column(name = "area_code", nullable = false, length = 40)
    private ProfileArea area;

    @Column(nullable = false, length = 120) private String label;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal weight;
}
