package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "call_for_application")
@Getter
@Setter
@NoArgsConstructor
public class CallForApplication {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_call_for_application") private Long id;
    @Column(nullable = false, length = 200) private String title;
    @Column(name = "call_code", nullable = false, unique = true, length = 50) private String callCode;
    @Column(name = "subject_code", length = 50) private String subjectCode;
    @Column(name = "subject_name", nullable = false, length = 200) private String subjectName;
    @Column(nullable = false, columnDefinition = "text") private String description;
    @Column(nullable = false, columnDefinition = "text") private String requirements;
    @Column(nullable = false, length = 150) private String unit;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_academic_department")
    private AcademicDepartment academicDepartment;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_academic_subject")
    private AcademicSubject academicSubject;
    @Column(name = "publication_date", nullable = false) private LocalDate publicationDate;
    @Column(nullable = false) private LocalDate deadline;
    @Column(name = "min_professional_experience_months", nullable = false)
    private int minimumProfessionalExperienceMonths;
    @Column(name = "min_teaching_experience_months", nullable = false)
    private int minimumTeachingExperienceMonths;
    @Column(name = "higher_education_diploma_required", nullable = false)
    private boolean higherEducationDiplomaRequired;
    @Column(name = "cv_format_version", length = 30) private String cvFormatVersion;
    @Column(name = "subject_plan_format_version", length = 30) private String subjectPlanFormatVersion;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30) private CallState state;

    @OneToMany(mappedBy = "callForApplication", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<CallAcademicRequirement> academicRequirements = new ArrayList<>();

    @OneToMany(mappedBy = "callForApplication", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<CallDocumentRequirement> documentRequirements = new ArrayList<>();
}

