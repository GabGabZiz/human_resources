package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tag", uniqueConstraints =
        @UniqueConstraint(name = "uq_tag_name", columnNames = "name"))
@Getter
@Setter
@NoArgsConstructor
public class Tag {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tag") private Long id;
    @Column(nullable = false, length = 100) private String name;
    @Column(columnDefinition = "text") private String description;
    @Column(name = "color_hex", nullable = false, length = 7) private String colorHex;
}

