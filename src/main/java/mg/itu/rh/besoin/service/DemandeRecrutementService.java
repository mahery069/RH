package mg.itu.rh.besoin.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.dto.DemandeActions;
import mg.itu.rh.besoin.dto.DemandeFilter;
import mg.itu.rh.besoin.dto.DemandeForm;
import mg.itu.rh.besoin.model.*;
import mg.itu.rh.besoin.port.AffectationPort;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.besoin.repository.MotifDemandeRepository;
import mg.itu.rh.besoin.repository.ValidationRepository;
import mg.itu.rh.besoin.spec.DemandeSpecs;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class DemandeRecrutementService {

    private final DemandeRecrutementRepository repo;
    private final MotifDemandeRepository motifRepo;
    private final ValidationRepository validationRepo;
    private final PosteService posteService;
    private final DepartementService departementService;
    private final AffectationPort affectationPort;
    private final JournalService journal;
    private final NotificationService notifications;
    private final UtilisateurCourant utilisateur;
    private final AccessGuard guard;

    // ------------------------------------------------------------ creation / modification

    /** Cree une demande au statut BROUILLON (le manager la soumet ensuite). */
    public DemandeRecrutement creer(DemandeForm f) {
        guard.requireRole("MANAGER", "RH");
        if (f.getType() == null) {
            throw new RegleMetierException("Le type de demande est obligatoire");
        }
        validerFormulaire(f);

        Departement dep = departementService.getActifById(f.getDepartementId());
        MotifDemande motif = getMotif(f.getMotifId());
        int effectif = f.getType() == TypeDemande.REMPLACEMENT ? 1 : f.getEffectifDemande();

        DemandeRecrutement d = new DemandeRecrutement();
        d.setType(f.getType());
        if (f.getType() == TypeDemande.CREATION) {
            d.setPoste(posteService.creerPropose(dep, f.getNouveauPosteIntitule(), f.getNouveauPosteDescription(),
                    f.getSalaireMin(), f.getSalaireMax(), effectif));
        } else {
            d.setPoste(posteService.getPosteDemandable(f.getPosteId()));
            d.setIdAffectationRemplacee(f.getIdAffectationRemplacee());
        }
        d.setReference(genererReference());
        d.setDepartement(dep);
        d.setEffectifDemande(effectif);
        d.setMotif(motif);
        d.setCommentaireMotif(f.getCommentaireMotif());
        d.setBudgetPropose(f.getBudgetPropose());
        d.setDateSouhaitee(f.getDateSouhaitee());
        d.setIdDemandeur(utilisateur.getId());
        d.setStatut(StatutDemande.BROUILLON);
        d.setDateCreation(LocalDateTime.now());
        d = repo.save(d);

        journal.enregistrer("DEMANDE", d.getId(), "CREER", null, d.getStatut().name(), d.getReference());
        return d;
    }

    /** Seule une demande BROUILLON est modifiable, uniquement par son demandeur. Le type ne change pas. */
    public DemandeRecrutement modifier(Long id, DemandeForm f) {
        guard.requireRole("MANAGER", "RH");
        DemandeRecrutement d = getById(id);
        exigerDemandeur(d);
        if (d.getStatut() != StatutDemande.BROUILLON) {
            throw new RegleMetierException("Seule une demande en BROUILLON peut etre modifiee");
        }
        f.setType(d.getType());
        validerFormulaire(f);

        Departement dep = departementService.getActifById(f.getDepartementId());
        int effectif = d.getType() == TypeDemande.REMPLACEMENT ? 1 : f.getEffectifDemande();

        if (d.getType() == TypeDemande.CREATION) {
            posteService.majPropose(d.getPoste(), dep, f.getNouveauPosteIntitule(), f.getNouveauPosteDescription(),
                    f.getSalaireMin(), f.getSalaireMax(), effectif);
        } else {
            d.setPoste(posteService.getPosteDemandable(f.getPosteId()));
            d.setIdAffectationRemplacee(f.getIdAffectationRemplacee());
        }
        d.setDepartement(dep);
        d.setEffectifDemande(effectif);
        d.setMotif(getMotif(f.getMotifId()));
        d.setCommentaireMotif(f.getCommentaireMotif());
        d.setBudgetPropose(f.getBudgetPropose());
        d.setDateSouhaitee(f.getDateSouhaitee());
        d = repo.save(d);

        journal.enregistrer("DEMANDE", id, "MODIFIER", null, null, d.getReference());
        return d;
    }

    // ------------------------------------------------------------ cycle de vie cote demandeur

    /** BROUILLON -> SOUMISE : ouvre l'etape 1 (RH) et previent la RH. */
    public DemandeRecrutement soumettre(Long id) {
        guard.requireRole("MANAGER", "RH");
        DemandeRecrutement d = getById(id);
        exigerDemandeur(d);
        if (d.getStatut() != StatutDemande.BROUILLON) {
            throw new RegleMetierException("Seule une demande en BROUILLON peut etre soumise");
        }
        if (d.getDateSouhaitee().isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date souhaitee est depassee : modifiez la demande avant de la soumettre");
        }
        StatutDemande ancien = d.getStatut();
        d.setStatut(StatutDemande.SOUMISE);
        repo.save(d);

        Validation etape = new Validation();
        etape.setDemande(d);
        etape.setOrdreEtape(1);
        etape.setRoleRequis(RoleValidation.RH);
        etape.setDecision(DecisionValidation.EN_ATTENTE);
        etape.setDateCreation(LocalDateTime.now());
        validationRepo.save(etape);

        journal.enregistrer("DEMANDE", id, "SOUMETTRE", ancien.name(), d.getStatut().name(), d.getReference());
        notifications.notifierRole("RH", "Nouvelle demande a valider : " + d.getReference(), "/demandes/" + id);
        return d;
    }

    /** BROUILLON ou SOUMISE -> ANNULEE, par le demandeur uniquement. */
    public DemandeRecrutement annuler(Long id) {
        guard.requireRole("MANAGER", "RH");
        DemandeRecrutement d = getById(id);
        exigerDemandeur(d);
        if (d.getStatut() != StatutDemande.BROUILLON && d.getStatut() != StatutDemande.SOUMISE) {
            throw new RegleMetierException("Une demande ne peut etre annulee qu'en BROUILLON ou SOUMISE");
        }
        StatutDemande ancien = d.getStatut();
        d.setStatut(StatutDemande.ANNULEE);
        repo.save(d);
        if (d.getType() == TypeDemande.CREATION) {
            posteService.supprimerSiPropose(d.getPoste());
        }
        journal.enregistrer("DEMANDE", id, "ANNULER", ancien.name(), d.getStatut().name(), d.getReference());
        notifications.notifierRole("RH", "Demande annulee : " + d.getReference(), "/demandes/" + id);
        return d;
    }

    // ------------------------------------------------------------ lecture

    @Transactional(readOnly = true)
    public DemandeRecrutement getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Demande introuvable : " + id));
    }

    /** Un MANAGER ne voit que ses propres demandes ; les autres roles voient tout. */
    @Transactional(readOnly = true)
    public Page<DemandeRecrutement> search(DemandeFilter filtre, Pageable pageable) {
        if ("MANAGER".equals(utilisateur.getRole())) {
            filtre.setDemandeurId(utilisateur.getId());
        }
        return repo.findAll(DemandeSpecs.filtre(filtre), pageable);
    }

    @Transactional(readOnly = true)
    public List<MotifDemande> listerMotifs() {
        return motifRepo.findAll(Sort.by("libelle"));
    }

    @Transactional(readOnly = true)
    public DemandeActions actionsPour(DemandeRecrutement d) {
        String role = utilisateur.getRole();
        boolean demandeur = d.getIdDemandeur().equals(utilisateur.getId());
        boolean roleDemandeur = "MANAGER".equals(role) || "RH".equals(role);
        StatutDemande statut = d.getStatut();

        boolean modifier = demandeur && roleDemandeur && statut == StatutDemande.BROUILLON;
        boolean soumettre = modifier;
        boolean annuler = demandeur && roleDemandeur
                && (statut == StatutDemande.BROUILLON || statut == StatutDemande.SOUMISE);

        Optional<Validation> attente = validationRepo
                .findFirstByDemandeIdAndDecisionOrderByIdDesc(d.getId(), DecisionValidation.EN_ATTENTE);
        boolean valider = statut.isEnValidation() && !demandeur && attente.isPresent()
                && attente.get().getRoleRequis().name().equals(role);

        boolean lancer = "RH".equals(role) && statut == StatutDemande.VALIDEE_DIRECTION;
        return new DemandeActions(modifier, soumettre, annuler, valider, lancer);
    }

    /** Remplit le formulaire de modification a partir d'une demande existante. */
    @Transactional(readOnly = true)
    public DemandeForm versForm(DemandeRecrutement d) {
        DemandeForm f = new DemandeForm();
        f.setType(d.getType());
        f.setDepartementId(d.getDepartement().getId());
        f.setEffectifDemande(d.getEffectifDemande());
        f.setMotifId(d.getMotif().getId());
        f.setCommentaireMotif(d.getCommentaireMotif());
        f.setBudgetPropose(d.getBudgetPropose());
        f.setDateSouhaitee(d.getDateSouhaitee());
        if (d.getType() == TypeDemande.CREATION) {
            Poste p = d.getPoste();
            f.setNouveauPosteIntitule(p.getIntitule());
            f.setNouveauPosteDescription(p.getDescription());
            f.setSalaireMin(p.getSalaireMin());
            f.setSalaireMax(p.getSalaireMax());
        } else {
            f.setPosteId(d.getPoste().getId());
            f.setIdAffectationRemplacee(d.getIdAffectationRemplacee());
        }
        return f;
    }

    // ------------------------------------------------------------ regles de validation du formulaire

    private void validerFormulaire(DemandeForm f) {
        if (f.getDateSouhaitee().isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date souhaitee ne peut pas etre dans le passe");
        }
        if (f.getType() == TypeDemande.CREATION) {
            if (f.getNouveauPosteIntitule() == null || f.getNouveauPosteIntitule().isBlank()) {
                throw new RegleMetierException("L'intitule du nouveau poste est obligatoire");
            }
            posteService.validerSalaires(f.getSalaireMin(), f.getSalaireMax());
        } else {
            if (f.getPosteId() == null) {
                throw new RegleMetierException("Le poste a remplacer est obligatoire");
            }
            if (f.getIdAffectationRemplacee() == null) {
                throw new RegleMetierException("L'affectation remplacee est obligatoire pour un remplacement");
            }
            if (!affectationPort.affectationActiveSurPoste(f.getIdAffectationRemplacee(), f.getPosteId())) {
                throw new RegleMetierException("L'affectation indiquee n'est pas active sur ce poste");
            }
        }
    }

    private MotifDemande getMotif(Long id) {
        return motifRepo.findById(id).orElseThrow(() -> new RegleMetierException("Motif introuvable : " + id));
    }

    private void exigerDemandeur(DemandeRecrutement d) {
        if (!d.getIdDemandeur().equals(utilisateur.getId())) {
            throw new RegleMetierException("Seul le demandeur peut effectuer cette action");
        }
    }

    private String genererReference() {
        return String.format("DR-%d-%04d", LocalDate.now().getYear(), repo.prochainNumeroReference());
    }
}
