package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "work_reference")
@Getter
@Setter
@NoArgsConstructor
public class WorkReference {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_work_reference") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_work_reference_resume"))
    private Resume resume;

    @Column(name = "full_name", nullable = false, length = 200) private String fullName;
    @Column(name = "position_title", length = 150) private String positionTitle;
    @Column(length = 200) private String institution;
    @Column(name = "employment_relationship", length = 100) private String employmentRelationship;
    @Column(length = 30) private String phone;
    @Column(length = 254) private String email;
}

