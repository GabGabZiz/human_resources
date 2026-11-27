package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "call_document_requirement")
@Getter
@Setter
@NoArgsConstructor
public class CallDocumentRequirement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_call_document_requirement")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_call_for_application", nullable = false)
    private CallForApplication callForApplication;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CallDocumentCode code;

    @Column(nullable = false, length = 250)
    private String label;

    @Column(nullable = false)
    private boolean required;

    @Column(name = "format_version", length = 30)
    private String formatVersion;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
}
