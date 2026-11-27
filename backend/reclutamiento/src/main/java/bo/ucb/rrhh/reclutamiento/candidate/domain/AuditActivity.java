package bo.ucb.rrhh.reclutamiento.candidate.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "audit_activity")
@Getter
@Setter
@NoArgsConstructor
public class AuditActivity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_audit_activity") private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_resume", nullable = false,
            foreignKey = @ForeignKey(name = "fk_audit_activity_resume"))
    private Resume resume;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_audit_type", nullable = false,
            foreignKey = @ForeignKey(name = "fk_audit_activity_type"))
    private AuditType type;

    @Column(nullable = false, length = 300) private String title;
    @Column(name = "contracting_organization", nullable = false, length = 200)
    private String contractingOrganization;
    @Column(name = "activity_date", nullable = false) private LocalDate activityDate;
}

