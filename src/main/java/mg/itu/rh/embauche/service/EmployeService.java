package mg.itu.rh.embauche.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.dto.EmployeFilter;
import mg.itu.rh.embauche.dto.EmployeForm;
import mg.itu.rh.embauche.dto.EmployeLigne;
import mg.itu.rh.embauche.dto.EmployeVue;
import mg.itu.rh.embauche.model.Employe;
import mg.itu.rh.embauche.model.PropositionEmbauche;
import mg.itu.rh.embauche.model.StatutEmployeEnum;
import mg.itu.rh.embauche.model.StatutPropositionEnum;
import mg.itu.rh.embauche.port.AffectationResume;
import mg.itu.rh.embauche.port.ContratPort;
import mg.itu.rh.embauche.repository.EmployeRepository;
import mg.itu.rh.embauche.repository.PropositionEmbaucheRepository;
import mg.itu.rh.embauche.spec.EmployeSpecs;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 2.5 - Dossier salarie. Le dossier n'est cree que par
 * EmbaucheService.convertirEnEmploye().
 * Pas de suppression : on change le statut. Le matricule n'est jamais
 * modifiable.
 */
@Service("embaucheEmployeService")
@RequiredArgsConstructor
@Transactional
public class EmployeService {

    public static final String ENTITE_DOCUMENT = "EMPLOYE";
    private static final String[] ROLES_LECTURE = { "RH", "DIRECTION", "ADMIN" };

    private final EmployeRepository repo;
    private final PropositionEmbaucheRepository propositionRepo;
    private final ContratPort contratPort;
    private final DocumentService documents;
    private final JournalService journal;
    private final AccessGuard guard;

    @Transactional(readOnly = true)
    public Page<EmployeLigne> search(EmployeFilter f, Pageable pageable) {
        guard.requireRole(ROLES_LECTURE);
        return repo.findAll(EmployeSpecs.filtre(f), pageable).map(e -> new EmployeLigne(e, posteActuel(e)));
    }

    @Transactional(readOnly = true)
    public Employe getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Employe introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public EmployeVue vue(Long id) {
        guard.requireRole(ROLES_LECTURE);
        Employe e = getById(id);
        return new EmployeVue(e,
                contratPort.contratsDe(id),
                contratPort.affectationsDe(id),
                contratPort.avancementOnboarding(id).orElse(null),
                propositionRepo.findByEmployeIdOrderByIdDesc(id),
                documents.lister(ENTITE_DOCUMENT, id));
    }

    /** Mise a jour de l'identite et des coordonnees uniquement. */
    public Employe update(Long id, EmployeForm f) {
        guard.requireRole("RH");
        Employe e = getById(id);
        e.setNom(f.getNom().trim());
        e.setPrenom(vide(f.getPrenom()));
        e.setDateNaissance(f.getDateNaissance());
        e.setEmail(vide(f.getEmail()));
        e.setTelephone(vide(f.getTelephone()));
        e.setAdresse(vide(f.getAdresse()));
        journal.enregistrer("EMPLOYE", e.getId(), "MODIFIER", e.getStatut().name(), e.getStatut().name(),
                "Identite / coordonnees");
        return repo.save(e);
    }

    /** ACTIF, INACTIF ou SORTI ; le motif est obligatoire et journalise. */
    public Employe changerStatut(Long id, StatutEmployeEnum nouveau, String motif) {
        guard.requireRole("RH");
        if (nouveau == null) {
            throw new RegleMetierException("Le statut est obligatoire");
        }
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif du changement de statut est obligatoire");
        }
        Employe e = getById(id);
        StatutEmployeEnum ancien = e.getStatut();
        if (ancien == nouveau) {
            throw new RegleMetierException("L'employe est deja au statut " + nouveau);
        }
        e.setStatut(nouveau);
        repo.save(e);
        journal.enregistrer("EMPLOYE", e.getId(), "CHANGER_STATUT", ancien.name(), nouveau.name(), motif.trim());
        return e;
    }

    /**
     * Affectation en cours (module 4) ; a defaut, poste de la derniere proposition
     * acceptee.
     */
    private String posteActuel(Employe e) {
        List<AffectationResume> affectations = contratPort.affectationsDe(e.getId());
        return affectations.stream().filter(a -> a.dateFin() == null).map(AffectationResume::poste)
                .reduce((a, b) -> b)
                .orElseGet(() -> propositionRepo.findByEmployeIdOrderByIdDesc(e.getId()).stream()
                        .filter(p -> p.getStatut() == StatutPropositionEnum.ACCEPTEE)
                        .map(PropositionEmbauche::getPoste).map(p -> p.getCode() + " - " + p.getIntitule())
                        .findFirst().orElse("-"));
    }

    private String vide(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
