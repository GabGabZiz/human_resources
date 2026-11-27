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

    @Column(nullable = false, length = 200) private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20) private TrioStatus status;

    @Column(name = "created_by", length = 200) private String createdBy;

    @Column(nullable = false) private Integer version;

    @CreationTimestamp
    @Column(name = "generation_date", nullable = false, updatable = false)
    private OffsetDateTime generationDate;

    @Column(columnDefinition = "text") private String comments;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ranking_configuration",
            foreignKey = @ForeignKey(name = "fk_trio_ranking_configuration"))
    private RankingConfiguration rankingConfiguration;
}

