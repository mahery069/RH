package mg.itu.rh.embauche.spec;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import mg.itu.rh.embauche.dto.EmployeFilter;
import mg.itu.rh.embauche.model.Employe;
import mg.itu.rh.embauche.model.PropositionEmbauche;
import mg.itu.rh.embauche.model.StatutPropositionEnum;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class EmployeSpecs {

    private EmployeSpecs() {
    }

    public static Specification<Employe> filtre(EmployeFilter f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (texte(f.getNom())) {
                String motif = "%" + f.getNom().trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.get("nom")), motif),
                        cb.like(cb.lower(cb.coalesce(root.get("prenom"), "")), motif)));
            }
            if (texte(f.getMatricule())) {
                p.add(cb.like(cb.upper(root.get("matricule")), "%" + f.getMatricule().trim().toUpperCase() + "%"));
            }
            if (f.getStatut() != null) {
                p.add(cb.equal(root.get("statut"), f.getStatut()));
            }
            if (f.getEmbaucheDu() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("dateEmbauche"), f.getEmbaucheDu()));
            }
            if (f.getEmbaucheAu() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDate>get("dateEmbauche"), f.getEmbaucheAu()));
            }
            if (f.getDepartementId() != null) {
                // Departement du poste d'embauche (proposition acceptee).
                // A remplacer par l'affectation active quand la table affectation du module 4
                // existera.
                Subquery<Long> sq = query.subquery(Long.class);
                Root<PropositionEmbauche> prop = sq.from(PropositionEmbauche.class);
                sq.select(prop.get("employe").get("id")).where(
                        cb.equal(prop.get("statut"), StatutPropositionEnum.ACCEPTEE),
                        cb.equal(prop.get("poste").get("departement").get("id"), f.getDepartementId()));
                p.add(root.get("id").in(sq));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    private static boolean texte(String s) {
        return s != null && !s.isBlank();
    }
}