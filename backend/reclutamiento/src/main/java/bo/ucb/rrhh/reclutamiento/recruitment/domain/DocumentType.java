package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "document_type", uniqueConstraints =
        @UniqueConstraint(name = "uq_document_type_title", columnNames = "title"))
@Getter
@Setter
@NoArgsConstructor
public class DocumentType {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_document_type") private Long id;
    @Column(nullable = false, length = 100) private String title;
}

