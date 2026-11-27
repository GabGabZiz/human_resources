package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "teaching_experience")
@Getter
@Setter
@NoArgsConstructor
public class TeachingExperience {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_teaching_experience") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_teaching_experience_resume"))
    private Resume resume;

    @Column(name = "teaching_start_date") private LocalDate teachingStartDate;
    @Column(name = "ucb_teaching_start_date") private LocalDate ucbTeachingStartDate;
    @Column(nullable = false, length = 200) private String subject;
    @Column(nullable = false, length = 200) private String university;
    @Column(name = "start_date", nullable = false) private LocalDate startDate;
    @Column(name = "end_date") private LocalDate endDate;
}

