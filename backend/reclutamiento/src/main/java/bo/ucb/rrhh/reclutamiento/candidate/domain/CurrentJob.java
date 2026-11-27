package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "current_job", uniqueConstraints =
        @UniqueConstraint(name = "uq_current_job_resume", columnNames = "id_resume"))
@Getter
@Setter
@NoArgsConstructor
public class CurrentJob {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_current_job") private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_current_job_resume"))
    private Resume resume;

    @Column(name = "employer_name", nullable = false, length = 200) private String employerName;
    @Column(name = "position_title", nullable = false, length = 150) private String positionTitle;
    @Column(name = "office_telephone", length = 30) private String officeTelephone;
    @Column(name = "office_address", length = 255) private String officeAddress;
    @Column(name = "incorporation_date", nullable = false) private LocalDate incorporationDate;
}

