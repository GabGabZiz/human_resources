package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "course_taught")
@Getter
@Setter
@NoArgsConstructor
public class CourseTaught {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_course_taught") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_course_taught_resume"))
    private Resume resume;

    @Column(nullable = false, length = 200) private String title;
    @Column(nullable = false, length = 200) private String institution;
    @Column(length = 100) private String city;
    @Column(length = 100) private String country;
}
