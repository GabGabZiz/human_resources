package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "trio_criterion", uniqueConstraints =
        @UniqueConstraint(name = "uq_trio_criterion_area", columnNames = {"id_trio", "area_code"}))
@Getter
@Setter
@NoArgsConstructor
public class TrioCriterion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_trio_criterion") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_trio", nullable = false,
            foreignKey = @ForeignKey(name = "fk_trio_criterion_trio"))
    private Trio trio;

    @Enumerated(EnumType.STRING)
    @Column(name = "area_code", nullable = false, length = 40)
    private ProfileArea area;

    @Column(nullable = false, length = 120) private String label;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal weight;
}
