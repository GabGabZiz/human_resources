package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "distinction")
@Getter
@Setter
@NoArgsConstructor
public class Distinction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_distinction") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_distinction_resume"))
    private Resume resume;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_distinction_class", nullable = false,
            foreignKey = @ForeignKey(name = "fk_distinction_class"))
    private DistinctionClass distinctionClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_distinction_type", nullable = false,
            foreignKey = @ForeignKey(name = "fk_distinction_type"))
    private DistinctionType distinctionType;

    @Column(nullable = false, length = 200) private String organization;
    @Column(length = 200) private String place;
    @Column(name = "distinction_date", nullable = false) private LocalDate distinctionDate;
}

