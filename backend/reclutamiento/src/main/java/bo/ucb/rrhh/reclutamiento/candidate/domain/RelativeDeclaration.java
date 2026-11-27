package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "relative_declaration")
@Getter
@Setter
@NoArgsConstructor
public class RelativeDeclaration {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_relative_declaration") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_relative_declaration_resume"))
    private Resume resume;

    @Column(name = "full_name", nullable = false, length = 200) private String fullName;
    @Column(name = "position_title", length = 150) private String positionTitle;
    @Column(name = "entry_year") private Short entryYear;
}
