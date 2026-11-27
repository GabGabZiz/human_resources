package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.math.BigDecimal;

@Entity
@Table(name = "academic_grade")
@Getter
@Setter
@NoArgsConstructor
public class AcademicGrade {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_academic_grade")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_academic_grade_resume"))
    private Resume resume;

    @Column(nullable = false, length = 200) private String title;
    @Column(nullable = false, length = 200) private String institution;
    @Column(nullable = false, length = 100) private String grade;
    @Column(name = "graduation_date", nullable = false) private LocalDate graduationDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "academic_level", length = 30)
    private AcademicLevel academicLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "education_type", nullable = false, length = 30)
    private EducationType educationType = EducationType.OTHER;

    @Enumerated(EnumType.STRING)
    @Column(name = "classification_status", nullable = false, length = 30)
    private AcademicClassificationStatus classificationStatus = AcademicClassificationStatus.PENDING_REVIEW;

    @Column(name = "classification_confidence", precision = 4, scale = 3)
    private BigDecimal classificationConfidence = BigDecimal.ZERO;
}

