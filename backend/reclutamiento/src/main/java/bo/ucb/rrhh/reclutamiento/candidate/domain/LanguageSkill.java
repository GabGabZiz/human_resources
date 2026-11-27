package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "language_skill")
@Getter
@Setter
@NoArgsConstructor
public class LanguageSkill {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_language_skill")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_language_skill_resume"))
    private Resume resume;

    @Column(name = "language_name", nullable = false, length = 80) private String languageName;
    @Column(name = "reading_level", nullable = false, length = 30) private String readingLevel;
    @Column(name = "writing_level", nullable = false, length = 30) private String writingLevel;
    @Column(name = "speaking_level", nullable = false, length = 30) private String speakingLevel;
}

