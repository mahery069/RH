package mg.itu.rh.besoin.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.event.DemandeLanceeEvent;
import mg.itu.rh.besoin.model.*;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.besoin.repository.ValidationRepository;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Circuit de validation : Manager -> RH -> Finance (automatique si budget OK) -> Direction -> lancement par la RH.
 *
 * Chaque transition : verifie le role, change le statut, ecrit une ligne validation, journalise et notifie,
 * le tout dans une seule transaction (si une regle echoue, rien n'est enregistre).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class WorkflowDemandeService {

    private static final String PARAM_PLAFOND = "PLAFOND_BUDGET_VALIDATION_AUTO";

    private final DemandeRecrutementService demandeService;
    private final DemandeRecrutementRepository demandeRepo;
    private final ValidationRepository validationRepo;
    private final PosteService posteService;
    private final ParametreService parametres;
    private final JournalService journal;
    private final NotificationService notifications;
    private final UtilisateurCourant utilisateur;
    private final AccessGuard guard;
    private final ApplicationEventPublisher publisher;

    /** Approuve l'etape en attente (RH, Finance ou Direction selon l'etape). */
    public DemandeRecrutement approuver(Long idDemande, String commentaire) {
        DemandeRecrutement d = demandeService.getById(idDemande);
        Validation etape = controlerValidateur(d);

        etape.setDecision(DecisionValidation.APPROUVEE);
        etape.setIdValidateur(utilisateur.getId());
        etape.setDateDecision(LocalDateTime.now());
        etape.setCommentaire(commentaire);
        validationRepo.save(etape);

        switch (etape.getRoleRequis()) {
            case RH -> {
                changerStatut(d, StatutDemande.VALIDEE_RH, "APPROUVER_RH", commentaire);
                ouvrirEtapeFinance(d);
            }
            case FINANCE -> {
                changerStatut(d, StatutDemande.VALIDEE_FINANCE, "APPROUVER_FINANCE", commentaire);
                ouvrirEtapeDirection(d);
            }
            case DIRECTION -> {
                changerStatut(d, StatutDemande.VALIDEE_DIRECTION, "APPROUVER_DIRECTION", commentaire);
                notifications.notifierRole("RH", "Demande prete a etre lancee : " + d.getReference(), lien(d));
            }
        }
        return d;
    }

    /** Rejet definitif : la demande est terminee. Le commentaire est obligatoire. */
    public DemandeRecrutement rejeter(Long idDemande, String commentaire) {
        exigerCommentaire(commentaire, "rejet");
        DemandeRecrutement d = demandeService.getById(idDemande);
        Validation etape = controlerValidateur(d);

        decider(etape, DecisionValidation.REJETEE, commentaire);
        changerStatut(d, StatutDemande.REJETEE, "REJETER", commentaire);
        if (d.getType() == TypeDemande.CREATION) {
            posteService.supprimerSiPropose(d.getPoste());
        }
        notifications.notifier(d.getIdDemandeur(), "Demande rejetee : " + d.getReference() + " - " + commentaire, lien(d));
        return d;
    }

    /** Renvoi au demandeur : la demande repasse en BROUILLON pour correction. */
    public DemandeRecrutement renvoyer(Long idDemande, String commentaire) {
        exigerCommentaire(commentaire, "renvoi");
        DemandeRecrutement d = demandeService.getById(idDemande);
        Validation etape = controlerValidateur(d);

        decider(etape, DecisionValidation.RENVOYEE, commentaire);
        changerStatut(d, StatutDemande.BROUILLON, "RENVOYER", commentaire);
        notifications.notifier(d.getIdDemandeur(), "Demande renvoyee pour correction : " + d.getReference()
                + " - " + commentaire, lien(d));
        return d;
    }

    /** La RH lance le recrutement d'une demande validee par la Direction. */
    public DemandeRecrutement lancer(Long idDemande) {
        guard.requireRole("RH");
        DemandeRecrutement d = demandeService.getById(idDemande);
        if (d.getStatut() != StatutDemande.VALIDEE_DIRECTION) {
            throw new RegleMetierException("Seule une demande validee par la Direction peut etre lancee");
        }
        changerStatut(d, StatutDemande.LANCEE, "LANCER", null);
        posteService.activerSiPropose(d.getPoste());
        notifications.notifier(d.getIdDemandeur(), "Recrutement lance : " + d.getReference(), lien(d));
        publisher.publishEvent(new DemandeLanceeEvent(d.getId()));
        return d;
    }

    /**
     * Validation Finance automatique si le budget propose ne depasse ni le salaire maximum du poste
     * ni le plafond defini dans les parametres (si le plafond existe).
     */
    @Transactional(readOnly = true)
    public boolean verifierBudgetAuto(DemandeRecrutement d) {
        BigDecimal salaireMax = d.getPoste().getSalaireMax();
        if (salaireMax == null || d.getBudgetPropose().compareTo(salaireMax) > 0) {
            return false;
        }
        Optional<BigDecimal> plafond = parametres.getDecimal(PARAM_PLAFOND);
        return plafond.isEmpty() || d.getBudgetPropose().compareTo(plafond.get()) <= 0;
    }

    // ------------------------------------------------------------ etapes suivantes

    private void ouvrirEtapeFinance(DemandeRecrutement d) {
        Validation finance = creerEtape(d, 2, RoleValidation.FINANCE);
        if (verifierBudgetAuto(d)) {
            finance.setDecision(DecisionValidation.APPROUVEE);
            finance.setAutomatique(true);
            finance.setDateDecision(LocalDateTime.now());
            finance.setCommentaire("Validation automatique : budget conforme au poste et au plafond");
            validationRepo.save(finance);
            changerStatut(d, StatutDemande.VALIDEE_FINANCE, "VALIDATION_AUTO_FINANCE", finance.getCommentaire());
            ouvrirEtapeDirection(d);
        } else {
            notifications.notifierRole("FINANCE", "Budget a valider : " + d.getReference(), lien(d));
        }
    }

    private void ouvrirEtapeDirection(DemandeRecrutement d) {
        creerEtape(d, 3, RoleValidation.DIRECTION);
        notifications.notifierRole("DIRECTION", "Demande a valider : " + d.getReference(), lien(d));
    }

    private Validation creerEtape(DemandeRecrutement d, int ordre, RoleValidation role) {
        Validation v = new Validation();
        v.setDemande(d);
        v.setOrdreEtape(ordre);
        v.setRoleRequis(role);
        v.setDecision(DecisionValidation.EN_ATTENTE);
        v.setDateCreation(LocalDateTime.now());
        return validationRepo.save(v);
    }

    // ------------------------------------------------------------ controles

    /** Retourne l'etape en attente si l'utilisateur a le droit de la traiter. */
    private Validation controlerValidateur(DemandeRecrutement d) {
        if (!d.getStatut().isEnValidation()) {
            throw new RegleMetierException("Cette demande n'est pas en cours de validation (statut " + d.getStatut() + ")");
        }
        Validation etape = validationRepo
                .findFirstByDemandeIdAndDecisionOrderByIdDesc(d.getId(), DecisionValidation.EN_ATTENTE)
                .orElseThrow(() -> new RegleMetierException("Aucune etape de validation en attente pour cette demande"));
        if (!etape.getRoleRequis().name().equals(utilisateur.getRole())) {
            throw new RegleMetierException("Cette etape doit etre traitee par le role " + etape.getRoleRequis());
        }
        if (d.getIdDemandeur().equals(utilisateur.getId())) {
            throw new RegleMetierException("Vous ne pouvez pas valider votre propre demande");
        }
        return etape;
    }

    private void exigerCommentaire(String commentaire, String action) {
        if (commentaire == null || commentaire.isBlank()) {
            throw new RegleMetierException("Un commentaire est obligatoire pour un " + action);
        }
    }

    private void decider(Validation etape, DecisionValidation decision, String commentaire) {
        etape.setDecision(decision);
        etape.setIdValidateur(utilisateur.getId());
        etape.setDateDecision(LocalDateTime.now());
        etape.setCommentaire(commentaire);
        validationRepo.save(etape);
    }

    private void changerStatut(DemandeRecrutement d, StatutDemande nouveau, String action, String commentaire) {
        StatutDemande ancien = d.getStatut();
        d.setStatut(nouveau);
        demandeRepo.save(d);
        journal.enregistrer("DEMANDE", d.getId(), action, ancien.name(), nouveau.name(), commentaire);
    }

    private String lien(DemandeRecrutement d) {
        return "/demandes/" + d.getId();
    }
}
