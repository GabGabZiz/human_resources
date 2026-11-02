package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "publication_type", uniqueConstraints =
        @UniqueConstraint(name = "uq_publication_type_title", columnNames = "title"))
@Getter
@Setter
@NoArgsConstructor
public class PublicationType implements NamedCatalog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_publication_type") private Long id;
    @Column(nullable = false, length = 100) private String title;
}

