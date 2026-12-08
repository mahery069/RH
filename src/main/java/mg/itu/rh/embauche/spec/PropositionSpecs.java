package mg.itu.rh.embauche.spec;

import jakarta.persistence.criteria.Predicate;
import mg.itu.rh.embauche.dto.PropositionFilter;
import mg.itu.rh.embauche.model.PropositionEmbauche;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class PropositionSpecs {

    private PropositionSpecs() {
    }

    /** La periode porte sur la date de creation de la proposition. */
    public static Specification<PropositionEmbauche> filtre(PropositionFilter f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.getStatut() != null) {
                p.add(cb.equal(root.get("statut"), f.getStatut()));
            }
            if (f.getIdOffre() != null) {
                p.add(cb.equal(root.get("idOffre"), f.getIdOffre()));
            }
            if (f.getCandidat() != null && !f.getCandidat().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nomCandidat")), "%" + f.getCandidat().trim().toLowerCase() + "%"));
            }
            if (f.getDateDebut() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("createdAt"), f.getDateDebut().atStartOfDay()));
            }
            if (f.getDateFin() != null) {
                p.add(cb.lessThan(root.<LocalDateTime>get("createdAt"), f.getDateFin().plusDays(1).atStartOfDay()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}