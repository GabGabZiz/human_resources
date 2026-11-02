package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "professional_experience")
@Getter
@Setter
@NoArgsConstructor
public class ProfessionalExperience {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_professional_experience") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_professional_experience_resume"))
    private Resume resume;

    @Column(name = "professional_start_date") private LocalDate professionalStartDate;
    @Column(name = "work_place", nullable = false, length = 200) private String workPlace;
    @Column(name = "position_title", nullable = false, length = 150) private String positionTitle;
    @Column(name = "start_date", nullable = false) private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
}

