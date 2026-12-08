package mg.itu.rh.besoin.spec;

import jakarta.persistence.criteria.Predicate;
import mg.itu.rh.besoin.dto.PosteFilter;
import mg.itu.rh.besoin.model.Poste;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class PosteSpecs {

    private PosteSpecs() {
    }

    public static Specification<Poste> filtre(PosteFilter f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (texte(f.getCode())) {
                p.add(cb.like(cb.lower(root.get("code")), "%" + f.getCode().trim().toLowerCase() + "%"));
            }
            if (texte(f.getIntitule())) {
                p.add(cb.like(cb.lower(root.get("intitule")), "%" + f.getIntitule().trim().toLowerCase() + "%"));
            }
            if (f.getDepartementId() != null) {
                p.add(cb.equal(root.get("departement").get("id"), f.getDepartementId()));
            }
            if (f.getStatut() != null) {
                p.add(cb.equal(root.get("statut"), f.getStatut()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static boolean texte(String s) {
        return s != null && !s.isBlank();
    }
}
