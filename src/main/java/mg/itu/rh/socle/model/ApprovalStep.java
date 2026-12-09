package mg.itu.rh.socle.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import mg.itu.rh.commun.AuditableEntity;

import java.time.LocalDateTime;

@Entity
@Table(name = "approval_step")
@NoArgsConstructor
@Data
@EqualsAndHashCode(callSuper = false)
public class ApprovalStep extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String documentType;

    @Column(nullable = false)
    private Long documentId;

    @Column(nullable = false)
    private Integer level;

    @Column(nullable = false, length = 50)
    private String roleRequis;

    @Column(name = "approver_id")
    private Long approverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Decision decision;

    @Column(columnDefinition = "TEXT")
    private String commentaire;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    public enum Decision {
        EN_ATTENTE,
        APPROUVE,
        REJETE,
        RENVOYE
    }
}
