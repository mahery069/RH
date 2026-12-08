package mg.itu.rh.besoin.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.dto.DepartementForm;
import mg.itu.rh.besoin.dto.DepartementLigne;
import mg.itu.rh.besoin.model.Departement;
import mg.itu.rh.besoin.repository.DepartementRepository;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.JournalService;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class DepartementService {

    private final DepartementRepository repo;
    private final JournalService journal;
    private final AccessGuard guard;

    public Departement creer(DepartementForm f) {
        guard.requireRole("RH", "ADMIN");
        valider(null, f);
        Departement d = new Departement();
        appliquer(d, f);
        d = repo.save(d);
        journal.enregistrer("DEPARTEMENT", d.getId(), "CREER", null, "ACTIF", d.getNom());
        return d;
    }

    public Departement modifier(Long id, DepartementForm f) {
        guard.requireRole("RH", "ADMIN");
        Departement d = getById(id);
        valider(id, f);
        appliquer(d, f);
        d = repo.save(d);
        journal.enregistrer("DEPARTEMENT", id, "MODIFIER", null, null, d.getNom());
        return d;
    }

    /** Pas de suppression : on desactive (un departement peut etre reference par des postes). */
    public Departement changerActif(Long id, boolean actif) {
        guard.requireRole("RH", "ADMIN");
        Departement d = getById(id);
        if (!actif && repo.existsByParentIdAndActifTrue(id)) {
            throw new RegleMetierException("Impossible de desactiver : ce departement a des sous-departements actifs");
        }
        boolean ancien = d.isActif();
        d.setActif(actif);
        repo.save(d);
        journal.enregistrer("DEPARTEMENT", id, actif ? "ACTIVER" : "DESACTIVER",
                ancien ? "ACTIF" : "INACTIF", actif ? "ACTIF" : "INACTIF", d.getNom());
        return d;
    }

    @Transactional(readOnly = true)
    public Departement getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Departement introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public Departement getActifById(Long id) {
        Departement d = getById(id);
        if (!d.isActif()) {
            throw new RegleMetierException("Le departement " + d.getNom() + " est inactif");
        }
        return d;
    }

    @Transactional(readOnly = true)
    public List<Departement> listerActifs() {
        return repo.findByActifTrueOrderByNomAsc();
    }

    @Transactional(readOnly = true)
    public List<Departement> listerTous() {
        return repo.findAllByOrderByNomAsc();
    }

    @Transactional(readOnly = true)
    public List<Departement> search(String nom, Long parentId, Boolean actif) {
        Specification<Departement> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (nom != null && !nom.isBlank()) {
                p.add(cb.like(cb.lower(root.get("nom")), "%" + nom.trim().toLowerCase() + "%"));
            }
            if (parentId != null) {
                p.add(cb.equal(root.get("parent").get("id"), parentId));
            }
            if (actif != null) {
                p.add(cb.equal(root.get("actif"), actif));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return repo.findAll(spec, Sort.by("nom"));
    }

    /** Arbre aplati en lignes avec un niveau d'indentation (racines d'abord, enfants juste apres leur parent). */
    @Transactional(readOnly = true)
    public List<DepartementLigne> getArbre() {
        List<Departement> tous = repo.findAllByOrderByNomAsc();
        Map<Long, List<Departement>> enfants = new HashMap<>();
        List<Departement> racines = new ArrayList<>();
        for (Departement d : tous) {
            if (d.getParent() == null) {
                racines.add(d);
            } else {
                enfants.computeIfAbsent(d.getParent().getId(), k -> new ArrayList<>()).add(d);
            }
        }
        List<DepartementLigne> lignes = new ArrayList<>();
        for (Departement racine : racines) {
            ajouter(racine, 0, enfants, lignes);
        }
        return lignes;
    }

    private void ajouter(Departement d, int niveau, Map<Long, List<Departement>> enfants, List<DepartementLigne> sortie) {
        sortie.add(new DepartementLigne(d, niveau));
        for (Departement enfant : enfants.getOrDefault(d.getId(), List.of())) {
            ajouter(enfant, niveau + 1, enfants, sortie);
        }
    }

    private void valider(Long idCourant, DepartementForm f) {
        String code = f.getCode().trim().toUpperCase();
        boolean doublon = idCourant == null ? repo.existsByCode(code) : repo.existsByCodeAndIdNot(code, idCourant);
        if (doublon) {
            throw new RegleMetierException("Le code " + code + " existe deja");
        }
        if (f.getParentId() != null) {
            if (f.getParentId().equals(idCourant)) {
                throw new RegleMetierException("Un departement ne peut pas etre son propre parent");
            }
            // on remonte la hierarchie du parent choisi : si on retrouve ce departement, ce serait une boucle
            Departement courant = getById(f.getParentId());
            while (courant != null) {
                if (idCourant != null && idCourant.equals(courant.getId())) {
                    throw new RegleMetierException("Ce parent creerait une boucle dans la hierarchie");
                }
                courant = courant.getParent();
            }
        }
    }

    private void appliquer(Departement d, DepartementForm f) {
        d.setCode(f.getCode().trim().toUpperCase());
        d.setNom(f.getNom().trim());
        d.setParent(f.getParentId() == null ? null : getById(f.getParentId()));
        d.setIdResponsable(f.getIdResponsable());
        d.setActif(f.isActif());
    }
}
