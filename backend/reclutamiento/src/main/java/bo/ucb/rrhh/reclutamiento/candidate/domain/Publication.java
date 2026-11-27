package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "publication")
@Getter
@Setter
@NoArgsConstructor
public class Publication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_publication") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_publication_resume"))
    private Resume resume;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_publication_type", nullable = false,
            foreignKey = @ForeignKey(name = "fk_publication_type"))
    private PublicationType type;

    @Column(nullable = false, length = 300) private String title;
    @Column(name = "publication_place", length = 200) private String publicationPlace;
    @Column(name = "publication_date", nullable = false) private LocalDate publicationDate;
}

