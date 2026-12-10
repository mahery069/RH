package mg.itu.rh.fournisseur.repository;

import jakarta.persistence.criteria.Predicate;
import mg.itu.rh.dossier.model.Fournisseur;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class FournisseurSpecs {
    private FournisseurSpecs() {}

    public static Specification<Fournisseur> filtre(String motCle, Boolean actif) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (motCle != null && !motCle.isBlank()) {
                String like = "%" + motCle.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("code")), like),
                        cb.like(cb.lower(root.get("raisonSociale")), like),
                        cb.like(cb.lower(root.get("email")), like)));
            }
            if (actif != null) ps.add(cb.equal(root.get("estActif"), actif));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
