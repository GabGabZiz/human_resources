package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "attached_document", uniqueConstraints =
        @UniqueConstraint(name = "uq_attached_document_hash", columnNames = "content_hash"))
@Getter
@Setter
@NoArgsConstructor
public class AttachedDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_document") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_postulation", nullable = false,
            foreignKey = @ForeignKey(name = "fk_attached_document_postulation"))
    private Postulation postulation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_document_type", nullable = false,
            foreignKey = @ForeignKey(name = "fk_attached_document_type"))
    private DocumentType documentType;

    @Column(nullable = false, length = 255) private String name;
    @Column(nullable = false, columnDefinition = "text") private String url;
    @Column(name = "content_hash", nullable = false, length = 255) private String contentHash;

    @CreationTimestamp
    @Column(name = "document_date", nullable = false, updatable = false)
    private OffsetDateTime documentDate;
}
