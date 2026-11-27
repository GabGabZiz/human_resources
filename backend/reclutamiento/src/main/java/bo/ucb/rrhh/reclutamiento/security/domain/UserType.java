package bo.ucb.rrhh.reclutamiento.security.domain;

import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "user_type", uniqueConstraints =
        @UniqueConstraint(name = "uq_user_type_name", columnNames = "name"))
@Getter
@Setter
@NoArgsConstructor
public class UserType extends AuditableEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_user_type") private Long id;
    @Column(nullable = false, length = 100) private String name;
    @Column(columnDefinition = "text") private String description;
    @Column(nullable = false) private Boolean status = true;
}

