package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "affiliation")
@Getter
@Setter
@NoArgsConstructor
public class Affiliation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_affiliation") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_affiliation_resume"))
    private Resume resume;

    @Column(nullable = false, length = 200) private String institution;
    @Column(name = "affiliation_condition", nullable = false, length = 100)
    private String condition;
    @Column(name = "affiliation_date", nullable = false) private LocalDate date;
}

