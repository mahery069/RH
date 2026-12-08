package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.event.ContratSigneEvent;
import mg.itu.rh.contrat.model.*;
import mg.itu.rh.contrat.repository.*;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.dossier.service.HistoriqueEmployeService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OnboardingService {

    private final OnboardingRepository repo;
    private final ModeleOnboardingRepository modeleRepo;
    private final ContratService contratService;
    private final JournalService journal;
    private final NotificationService notifications;
    private final AccessGuard guard;
    private final HistoriqueEmployeService historiqueEmployeService;

    public Onboarding creerDepuisContrat(Long contratId, Long modeleId) {
        guard.requireRole("RH", "ADMIN");
        Contrat contrat = contratService.getById(contratId);
        return creerPourContrat(contrat, modeleId);
    }

    @EventListener
    public void onContratSigne(ContratSigneEvent event) {
        Contrat contrat = contratService.getById(event.idContrat());
        if (contrat.getContratPrecedent() != null) {
            return;
        }
        if (repo.findByContratId(contrat.getId()).isPresent()) {
            return;
        }
        creerPourContrat(contrat, null);
    }

    private Onboarding creerPourContrat(Contrat contrat, Long modeleId) {
        if (contrat.getStatut() != StatutContrat.SIGNE) {
            throw new RegleMetierException("L'onboarding ne peut être créé que pour un contrat signé");
        }

        if (repo.findByContratId(contrat.getId()).isPresent()) {
            throw new RegleMetierException("Un onboarding existe déjà pour ce contrat");
        }

        ModeleOnboarding modele = modeleId != null
                ? modeleRepo.findById(modeleId).orElse(null)
                : modeleRepo.findByActifTrue().stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Aucun modèle d'onboarding actif : créez-en un avant de signer un premier contrat"));

        Onboarding onboarding = new Onboarding();
        onboarding.setEmploye(contrat.getEmploye());
        onboarding.setContrat(contrat);
        onboarding.setModele(modele);
        onboarding.setStatut(StatutOnboarding.EN_COURS);
        onboarding.setDateDebut(contrat.getDateDebut());

        // Calculer la date de fin prévue basée sur le délai maximum des tâches
        int maxDelai = modele.getTaches().stream()
                .mapToInt(t -> t.getDelaiJours() != null ? t.getDelaiJours() : 7)
                .max()
                .orElse(7);
        onboarding.setDateFinPrevue(contrat.getDateDebut().plusDays(maxDelai));

        // Générer le numéro de badge
        if (contrat.getEmploye().getNumeroBadge() == null || contrat.getEmploye().getNumeroBadge().isEmpty()) {
            contrat.getEmploye().setNumeroBadge(genererNumeroBadge());
        }

        for (ModeleTache modeleTache : modele.getTaches()) {
            OnboardingTache tache = new OnboardingTache();
            tache.setOnboarding(onboarding);
            tache.setCategorie(modeleTache.getCategorie());
            tache.setLibelle(modeleTache.getLibelle());
            tache.setResponsable(modeleTache.getResponsable());
            tache.setStatut(StatutTache.A_FAIRE);
            tache.setObligatoire(modeleTache.getObligatoire());
            int delai = modeleTache.getDelaiJours() != null ? modeleTache.getDelaiJours() : 7;
            tache.setEcheance(contrat.getDateDebut().plusDays(delai));
            onboarding.getTaches().add(tache);
        }

        onboarding = repo.save(onboarding);
        journal.enregistrer("ONBOARDING", onboarding.getId(), "CREER", null, onboarding.getStatut().name(),
                contrat.getEmploye().getMatricule());
        String nomComplet = contrat.getEmploye().getPrenom() + " " + contrat.getEmploye().getNom();
        notifications.notifierRole("RH", "Nouvel onboarding pour " + nomComplet + " : " + onboarding.getId(), "/onboardings/" + onboarding.getId());
        return onboarding;
    }

    private String genererNumeroBadge() {
        // Format: BADGE-XXXXX
        return "BADGE-" + String.format("%05d", (int)(Math.random() * 99999) + 1);
    }

    public OnboardingTache mettreAJourTache(Long onboardingId, Long tacheId, StatutTache statut, LocalDate dateRealisation) {
        guard.requireRole("RH", "ADMIN");
        
        Onboarding onboarding = getById(onboardingId);
        OnboardingTache tache = onboarding.getTaches().stream()
                .filter(t -> t.getId().equals(tacheId))
                .findFirst()
                .orElseThrow(() -> new RegleMetierException("Tâche introuvable"));
        
        if (statut == StatutTache.FAIT && tache.getObligatoire() == false) {
            // Tâche non obligatoire marquée comme faite
        }
        
        tache.setStatut(statut);
        if (dateRealisation != null) {
            tache.setDateRealisation(dateRealisation);
        } else if (statut == StatutTache.FAIT) {
            tache.setDateRealisation(LocalDate.now());
        }
        
        repo.save(onboarding);
        verifierCompletion(onboarding);
        
        journal.enregistrer("ONBOARDING_TACHE", tacheId, "METTRE_A_JOUR", null, statut.name(), tache.getLibelle());
        return tache;
    }

    public Onboarding terminer(Long id) {
        guard.requireRole("RH", "ADMIN");
        Onboarding onboarding = getById(id);

        if (onboarding.getStatut() != StatutOnboarding.EN_COURS) {
            throw new RegleMetierException("Seul un onboarding en cours peut être terminé");
        }

        boolean toutesObligatoiresFaites = onboarding.getTaches().stream()
                .filter(OnboardingTache::getObligatoire)
                .allMatch(t -> t.getStatut() == StatutTache.FAIT);

        if (!toutesObligatoiresFaites) {
            throw new RegleMetierException("Toutes les tâches obligatoires doivent être faites avant de terminer l'onboarding");
        }

        onboarding.setStatut(StatutOnboarding.TERMINE);
        onboarding.setDateFin(LocalDate.now());

        // Passer l'employé à ACTIF
        if (onboarding.getEmploye().getStatut() != StatutEmploye.ACTIF) {
            onboarding.getEmploye().setStatut(StatutEmploye.ACTIF);
            historiqueEmployeService.enregistrerStatut(onboarding.getEmploye(),
                    StatutEmploye.ACTIF, LocalDate.now());
        }

        onboarding = repo.save(onboarding);

        journal.enregistrer("ONBOARDING", id, "TERMINER", StatutOnboarding.EN_COURS.name(), StatutOnboarding.TERMINE.name(),
                onboarding.getEmploye().getMatricule());
        journal.enregistrer("EMPLOYE", onboarding.getEmploye().getId(), "ACTIVER", null, StatutEmploye.ACTIF.name(),
                onboarding.getEmploye().getMatricule());

        String nomComplet = onboarding.getEmploye().getPrenom() + " " + onboarding.getEmploye().getNom();
        notifications.notifierRole("RH", "Intégration terminée pour " + nomComplet, "/onboardings/" + id);

        return onboarding;
    }

    @Transactional(readOnly = true)
    public Onboarding getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Onboarding introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Onboarding> listerParEmploye(Long employeId) {
        return repo.findByEmployeIdOrderByDateDebutDesc(employeId);
    }

    @Transactional(readOnly = true)
    public List<Onboarding> listerEnCours() {
        return repo.findByStatut(StatutOnboarding.EN_COURS);
    }

    private void verifierCompletion(Onboarding onboarding) {
        boolean toutesObligatoiresFaites = onboarding.getTaches().stream()
                .filter(OnboardingTache::getObligatoire)
                .allMatch(t -> t.getStatut() == StatutTache.FAIT);
        
        if (toutesObligatoiresFaites && onboarding.getStatut() == StatutOnboarding.EN_COURS) {
            // On peut automatiquement terminer ou laisser l'utilisateur le faire
            // Pour l'instant, on laisse l'utilisateur le faire explicitement
        }
    }
}
