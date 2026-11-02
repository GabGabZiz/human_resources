package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "distinction_type", uniqueConstraints =
        @UniqueConstraint(name = "uq_distinction_type_title", columnNames = "title"))
@Getter
@Setter
@NoArgsConstructor
public class DistinctionType implements NamedCatalog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_distinction_type") private Long id;
    @Column(nullable = false, length = 100) private String title;
}

