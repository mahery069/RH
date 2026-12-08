package mg.itu.rh.socle.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.dto.JournalFilter;
import mg.itu.rh.socle.model.JournalMouvement;
import mg.itu.rh.socle.repository.JournalMouvementRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Implementation reelle de JournalService. Remplace StubJournalService. Aucune methode de modification ni de suppression. */
@Service
@RequiredArgsConstructor
public class JournalServiceImpl implements JournalService {

    private final JournalMouvementRepository repo;
    private final UtilisateurCourant utilisateur;

    /** REQUIRED : rejoint la transaction du service appelant, donc rollback commun si une regle echoue. */
    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void enregistrer(String entite, Long idEntite, String action,
                            String ancienEtat, String nouvelEtat, String commentaire) {
        JournalMouvement j = new JournalMouvement();
        j.setEntite(entite);
        j.setIdEntite(idEntite);
        j.setAction(action);
        j.setAncienEtat(ancienEtat);
        j.setNouvelEtat(nouvelEtat);
        j.setCommentaire(commentaire);
        j.setIdUtilisateur(utilisateur.getId());
        j.setDateHeure(LocalDateTime.now());
        repo.save(j);
    }

    @Transactional(readOnly = true)
    public Page<JournalMouvement> search(JournalFilter f, Pageable pageable) {
        Specification<JournalMouvement> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.getEntite() != null && !f.getEntite().isBlank()) {
                p.add(cb.equal(cb.upper(root.get("entite")), f.getEntite().trim().toUpperCase()));
            }
            if (f.getIdEntite() != null) {
                p.add(cb.equal(root.get("idEntite"), f.getIdEntite()));
            }
            if (f.getAction() != null && !f.getAction().isBlank()) {
                p.add(cb.like(cb.upper(root.get("action")), "%" + f.getAction().trim().toUpperCase() + "%"));
            }
            if (f.getUtilisateurId() != null) {
                p.add(cb.equal(root.get("idUtilisateur"), f.getUtilisateurId()));
            }
            if (f.getDateDebut() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("dateHeure"), f.getDateDebut().atStartOfDay()));
            }
            if (f.getDateFin() != null) {
                p.add(cb.lessThan(root.<LocalDateTime>get("dateHeure"), f.getDateFin().plusDays(1).atStartOfDay()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return repo.findAll(spec, pageable);
    }
}