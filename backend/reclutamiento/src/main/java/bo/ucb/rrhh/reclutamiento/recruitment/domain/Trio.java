package bo.ucb.rrhh.reclutamiento.recruitment.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "trio")
@Getter
@Setter
@NoArgsConstructor
public class Trio {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_trio") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_call_for_application", nullable = false,
            foreignKey = @ForeignKey(name = "fk_trio_call"))
    private CallForApplication callForApplication;

    @CreationTimestamp
    @Column(name = "generation_date", nullable = false, updatable = false)
    private OffsetDateTime generationDate;

    @Column(columnDefinition = "text") private String comments;
}

