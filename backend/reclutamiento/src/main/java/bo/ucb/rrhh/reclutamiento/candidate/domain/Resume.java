package bo.ucb.rrhh.reclutamiento.candidate.domain;

import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "resume", uniqueConstraints =
        @UniqueConstraint(name = "uq_resume_candidate_version", columnNames = {"id_candidate", "resume_version"}))
@Getter
@Setter
@NoArgsConstructor
public class Resume extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resume")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_candidate", nullable = false,
            foreignKey = @ForeignKey(name = "fk_resume_candidate"))
    private Candidate candidate;

    @Column(name = "resume_version", nullable = false)
    private Integer version;

    @Column(name = "resume_date", nullable = false)
    private LocalDate date;

    @Column(length = 150)
    private String place;

    @Column(columnDefinition = "text")
    private String comment;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "storage_key", length = 100, unique = true)
    private String storageKey;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "content_hash", length = 64)
    private String contentHash;

    @Column(name = "extraction_status", nullable = false, length = 30)
    private String extractionStatus = "not_processed";

    @Column(name = "extracted_records", nullable = false)
    private Integer extractedRecords = 0;

    @Column(name = "extraction_warnings", columnDefinition = "TEXT")
    private String extractionWarnings;
}

