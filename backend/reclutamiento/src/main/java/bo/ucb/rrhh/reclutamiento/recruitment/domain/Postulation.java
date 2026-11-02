package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "postulation", uniqueConstraints =
        @UniqueConstraint(name = "uq_postulation_resume_call",
                columnNames = {"id_resume", "id_call_for_application"}))
@Getter
@Setter
@NoArgsConstructor
public class Postulation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_postulation") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_postulation_resume"))
    private Resume resume;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_call_for_application", nullable = false,
            foreignKey = @ForeignKey(name = "fk_postulation_call"))
    private CallForApplication callForApplication;

    @Column(name = "reception_date", nullable = false) private LocalDate receptionDate;

    @CreationTimestamp
    @Column(name = "register_date", nullable = false, updatable = false)
    private OffsetDateTime registerDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30) private PostulationState state;
    @Column(nullable = false, length = 100) private String source;
    @Column(name = "rules_score", precision = 7, scale = 2) private BigDecimal rulesScore;
    @Column(columnDefinition = "text") private String observations;
}

