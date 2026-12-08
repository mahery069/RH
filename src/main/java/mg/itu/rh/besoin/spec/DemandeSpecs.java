package mg.itu.rh.besoin.spec;

import jakarta.persistence.criteria.Predicate;
import mg.itu.rh.besoin.dto.DemandeFilter;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class DemandeSpecs {

    private DemandeSpecs() {
    }

    public static Specification<DemandeRecrutement> filtre(DemandeFilter f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.getReference() != null && !f.getReference().isBlank()) {
                p.add(cb.like(cb.lower(root.get("reference")), "%" + f.getReference().trim().toLowerCase() + "%"));
            }
            if (f.getStatut() != null) {
                p.add(cb.equal(root.get("statut"), f.getStatut()));
            }
            if (f.getType() != null) {
                p.add(cb.equal(root.get("type"), f.getType()));
            }
            if (f.getDepartementId() != null) {
                p.add(cb.equal(root.get("departement").get("id"), f.getDepartementId()));
            }
            if (f.getDemandeurId() != null) {
                p.add(cb.equal(root.get("idDemandeur"), f.getDemandeurId()));
            }
            if (f.getDateDebut() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("dateCreation"), f.getDateDebut().atStartOfDay()));
            }
            if (f.getDateFin() != null) {
                p.add(cb.lessThan(root.<LocalDateTime>get("dateCreation"), f.getDateFin().plusDays(1).atStartOfDay()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}
