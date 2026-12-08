package mg.itu.rh.besoin.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.dto.PosteFilter;
import mg.itu.rh.besoin.dto.PosteForm;
import mg.itu.rh.besoin.dto.PosteVue;
import mg.itu.rh.besoin.model.Departement;
import mg.itu.rh.besoin.model.Poste;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.model.StatutPoste;
import mg.itu.rh.besoin.port.AffectationPort;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.besoin.repository.PosteRepository;
import mg.itu.rh.besoin.spec.PosteSpecs;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.JournalService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class PosteService {

    private static final List<StatutDemande> DEMANDES_OUVERTES = List.of(
            StatutDemande.BROUILLON, StatutDemande.SOUMISE, StatutDemande.VALIDEE_RH,
            StatutDemande.VALIDEE_FINANCE, StatutDemande.VALIDEE_DIRECTION);

    private final PosteRepository repo;
    private final DemandeRecrutementRepository demandeRepo;
    private final DepartementService departementService;
    private final AffectationPort affectationPort;
    private final JournalService journal;
    private final AccessGuard guard;

    // ------------------------------------------------------------ creation / modification

    /** Creation directe par la RH : le poste est ACTIF tout de suite. */
    public Poste creer(PosteForm f) {
        guard.requireRole("RH", "ADMIN");
        validerSalaires(f.getSalaireMin(), f.getSalaireMax());
        Poste p = new Poste();
        p.setCode(genererCode());
        p.setStatut(StatutPoste.ACTIF);
        remplir(p, departementService.getActifById(f.getDepartementId()), f.getIntitule(),
                f.getDescription(), f.getSalaireMin(), f.getSalaireMax(), f.getEffectifAutorise());
        p = repo.save(p);
        journal.enregistrer("POSTE", p.getId(), "CREER", null, p.getStatut().name(), p.getIntitule());
        return p;
    }

    public Poste modifier(Long id, PosteForm f) {
        guard.requireRole("RH", "ADMIN");
        Poste p = getById(id);
        if (p.getStatut() == StatutPoste.SUPPRIME) {
            throw new RegleMetierException("Un poste supprime ne peut plus etre modifie");
        }
        validerSalaires(f.getSalaireMin(), f.getSalaireMax());
        long occupees = affectationPort.compterAffectationsActives(id);
        if (f.getEffectifAutorise() < occupees) {
            throw new RegleMetierException("L'effectif autorise ne peut pas etre inferieur aux places occupees (" + occupees + ")");
        }
        remplir(p, departementService.getActifById(f.getDepartementId()), f.getIntitule(),
                f.getDescription(), f.getSalaireMin(), f.getSalaireMax(), f.getEffectifAutorise());
        p = repo.save(p);
        journal.enregistrer("POSTE", id, "MODIFIER", null, null, p.getIntitule());
        return p;
    }

    public Poste changerStatut(Long id, StatutPoste nouveau) {
        guard.requireRole("RH", "ADMIN");
        Poste p = getById(id);
        StatutPoste ancien = p.getStatut();
        if (ancien == nouveau) {
            return p;
        }
        if (ancien == StatutPoste.SUPPRIME) {
            throw new RegleMetierException("Un poste supprime ne peut plus changer de statut");
        }
        if (ancien == StatutPoste.PROPOSE) {
            throw new RegleMetierException("Un poste PROPOSE est gere par sa demande de recrutement");
        }
        if (nouveau == StatutPoste.PROPOSE) {
            throw new RegleMetierException("Le statut PROPOSE est reserve aux demandes de creation");
        }
        if (nouveau == StatutPoste.SUPPRIME) {
            if (affectationPort.compterAffectationsActives(id) > 0) {
                throw new RegleMetierException("Impossible de supprimer un poste qui a des affectations actives");
            }
            if (demandeRepo.existsByPosteIdAndStatutIn(id, DEMANDES_OUVERTES)) {
                throw new RegleMetierException("Impossible de supprimer un poste lie a une demande en cours");
            }
        }
        p.setStatut(nouveau);
        repo.save(p);
        journal.enregistrer("POSTE", id, "CHANGER_STATUT", ancien.name(), nouveau.name(), p.getIntitule());
        return p;
    }

    // ------------------------------------------------------------ appels internes (module 1)

    /** Poste cree avec une demande de CREATION : statut PROPOSE jusqu'au lancement. */
    public Poste creerPropose(Departement dep, String intitule, String description,
                              BigDecimal min, BigDecimal max, int effectif) {
        validerSalaires(min, max);
        Poste p = new Poste();
        p.setCode(genererCode());
        p.setStatut(StatutPoste.PROPOSE);
        remplir(p, dep, intitule, description, min, max, effectif);
        p = repo.save(p);
        journal.enregistrer("POSTE", p.getId(), "CREER_PROPOSE", null, StatutPoste.PROPOSE.name(), p.getIntitule());
        return p;
    }

    public void majPropose(Poste p, Departement dep, String intitule, String description,
                           BigDecimal min, BigDecimal max, int effectif) {
        validerSalaires(min, max);
        remplir(p, dep, intitule, description, min, max, effectif);
        repo.save(p);
    }

    public void activerSiPropose(Poste p) {
        if (p.getStatut() == StatutPoste.PROPOSE) {
            p.setStatut(StatutPoste.ACTIF);
            repo.save(p);
            journal.enregistrer("POSTE", p.getId(), "ACTIVER", StatutPoste.PROPOSE.name(), StatutPoste.ACTIF.name(), p.getIntitule());
        }
    }

    public void supprimerSiPropose(Poste p) {
        if (p.getStatut() == StatutPoste.PROPOSE) {
            p.setStatut(StatutPoste.SUPPRIME);
            repo.save(p);
            journal.enregistrer("POSTE", p.getId(), "SUPPRIMER", StatutPoste.PROPOSE.name(), StatutPoste.SUPPRIME.name(), p.getIntitule());
        }
    }

    /** Un poste GELE, SUPPRIME ou PROPOSE ne peut pas faire l'objet d'une nouvelle demande. */
    @Transactional(readOnly = true)
    public Poste getPosteDemandable(Long id) {
        Poste p = getById(id);
        if (p.getStatut() != StatutPoste.ACTIF) {
            throw new RegleMetierException("Le poste " + p.getIntitule() + " est " + p.getStatut()
                    + " : il ne peut pas faire l'objet d'une demande");
        }
        return p;
    }

    // ------------------------------------------------------------ lecture

    @Transactional(readOnly = true)
    public Poste getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Poste introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Poste> listerActifs() {
        return repo.findByStatutOrderByIntituleAsc(StatutPoste.ACTIF);
    }

    @Transactional(readOnly = true)
    public PosteVue vue(Poste p) {
        long occupees = affectationPort.compterAffectationsActives(p.getId());
        long vacantes = Math.max(0, p.getEffectifAutorise() - occupees);
        return new PosteVue(p, occupees, vacantes);
    }

    /** Les places vacantes sont calculees (pas en base) : le filtre vacant se fait donc en memoire. */
    @Transactional(readOnly = true)
    public Page<PosteVue> search(PosteFilter f, Pageable pageable) {
        Specification<Poste> spec = PosteSpecs.filtre(f);
        if (f.getVacant() == null) {
            return repo.findAll(spec, pageable).map(this::vue);
        }
        boolean veutVacant = f.getVacant();
        List<PosteVue> tous = repo.findAll(spec, pageable.getSort()).stream()
                .map(this::vue)
                .filter(v -> veutVacant ? v.getPlacesVacantes() > 0 : v.getPlacesVacantes() == 0)
                .toList();
        int debut = (int) Math.min(pageable.getOffset(), tous.size());
        int fin = Math.min(debut + pageable.getPageSize(), tous.size());
        return new PageImpl<>(tous.subList(debut, fin), pageable, tous.size());
    }

    // ------------------------------------------------------------ outils

    public void validerSalaires(BigDecimal min, BigDecimal max) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new RegleMetierException("Le salaire minimum ne peut pas depasser le salaire maximum");
        }
    }

    private String genererCode() {
        return String.format("POS-%04d", repo.prochainNumeroCode());
    }

    private void remplir(Poste p, Departement dep, String intitule, String description,
                         BigDecimal min, BigDecimal max, int effectif) {
        p.setDepartement(dep);
        p.setIntitule(intitule.trim());
        p.setDescription(description);
        p.setSalaireMin(min);
        p.setSalaireMax(max);
        p.setEffectifAutorise(effectif);
    }
}
