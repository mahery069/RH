package mg.itu.rh.dashboard.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.contrat.model.StatutContrat;
import mg.itu.rh.contrat.model.StatutOnboarding;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.OnboardingRepository;
import mg.itu.rh.dashboard.dto.DashboardMetrics;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.embauche.repository.PropositionEmbaucheRepository;
import mg.itu.rh.embauche.model.StatutPropositionEnum;
import mg.itu.rh.socle.ParametreService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final DemandeRecrutementRepository demandeRepo;
    private final OffreRecrutementRepository offreRepo;
    private final CandidatureRepository candidatureRepo;
    private final ContratRepository contratRepo;
    private final OnboardingRepository onboardingRepo;
    private final mg.itu.rh.besoin.repository.ValidationRepository validationRepo;
    private final PropositionEmbaucheRepository propositionRepo;
    private final ParametreService parametreService;

    public DashboardMetrics calculer() {
        return new DashboardMetrics(
                demandesEnAttenteParEtape(),
                offresOuvertes(),
                candidaturesParStatut(),
                tauxCandidatureVersEmbauche(),
                contratsExpirantBientot(),
                onboardingsEnCours(),
                delaiMoyenValidationJours()
        );
    }

    public Map<String, Long> demandesEnAttenteParEtape() {
        Map<String, Long> resultat = new LinkedHashMap<>();
        List<StatutDemande> etapes = List.of(
                StatutDemande.SOUMISE,
                StatutDemande.VALIDEE_RH,
                StatutDemande.VALIDEE_FINANCE,
                StatutDemande.VALIDEE_DIRECTION
        );
        for (StatutDemande statut : etapes) {
            resultat.put(statut.name(), 0L);
        }

        for (DemandeRecrutement demande : demandeRepo.findAll()) {
            if (resultat.containsKey(demande.getStatut().name())) {
                resultat.merge(demande.getStatut().name(), 1L, Long::sum);
            }
        }
        return resultat;
    }

    public long offresOuvertes() {
        LocalDate aujourdHui = LocalDate.now();
        return offreRepo.findByStatut(StatutOffre.PUBLIEE).stream()
                .filter(offre -> offre.getDatePublication() != null && !offre.getDatePublication().isAfter(aujourdHui))
                .filter(offre -> offre.getDateCloture() == null || !offre.getDateCloture().isBefore(aujourdHui))
                .count();
    }

    public Map<StatutCandidature, Long> candidaturesParStatut() {
        Map<StatutCandidature, Long> resultat = new EnumMap<>(StatutCandidature.class);
        for (StatutCandidature statut : StatutCandidature.values()) {
            resultat.put(statut, 0L);
        }
        for (Candidature candidature : candidatureRepo.findAll()) {
            resultat.merge(candidature.getStatut(), 1L, Long::sum);
        }
        return resultat;
    }

    public Double tauxCandidatureVersEmbauche() {
        List<Candidature> candidatures = candidatureRepo.findAll();
        if (candidatures.isEmpty()) {
            return 0.0;
        }
        long embauches = propositionRepo.countByStatut(StatutPropositionEnum.ACCEPTEE);
        return arrondi(100.0 * embauches / candidatures.size());
    }

    public long contratsExpirantBientot() {
        LocalDate debut = LocalDate.now();
        int delaiAlerte = parametreService.getIntObligatoireAvecFallback(
                30,
                "ALERTE_FIN_CONTRAT_JOURS_30",
                "DELAI_ALERTE_FIN_CONTRAT_JOURS"
        );
        LocalDate fin = debut.plusDays(delaiAlerte);
        return contratRepo.findByStatutAndDateFinBetween(StatutContrat.SIGNE, debut, fin).size();
    }

    public long onboardingsEnCours() {
        return onboardingRepo.findByStatut(StatutOnboarding.EN_COURS).size();
    }

    public Double delaiMoyenValidationJours() {
        List<DemandeRecrutement> demandes = demandeRepo.findAll().stream()
                .filter(d -> d.getDateCreation() != null)
                .filter(d -> Set.of(
                        StatutDemande.VALIDEE_RH,
                        StatutDemande.VALIDEE_FINANCE,
                        StatutDemande.VALIDEE_DIRECTION,
                        StatutDemande.LANCEE,
                        StatutDemande.REJETEE,
                        StatutDemande.ANNULEE
                ).contains(d.getStatut()))
                .toList();
        if (demandes.isEmpty()) {
            return null;
        }
        double moyenne = demandes.stream()
                .mapToLong(d -> {
                    List<mg.itu.rh.besoin.model.Validation> validations = validationRepo.findByDemandeIdOrderByIdAsc(d.getId());
                    java.time.LocalDateTime dateValidation = validations.stream()
                            .filter(v -> v.getDecision() == mg.itu.rh.besoin.model.DecisionValidation.APPROUVEE)
                            .map(mg.itu.rh.besoin.model.Validation::getDateDecision)
                            .filter(java.util.Objects::nonNull)
                            .max(java.time.LocalDateTime::compareTo)
                            .orElse(d.getDateCreation());
                    return java.time.temporal.ChronoUnit.DAYS.between(d.getDateCreation().toLocalDate(), dateValidation.toLocalDate());
                })
                .average()
                .orElse(0.0);
        return arrondi(moyenne);
    }

    private double arrondi(double valeur) {
        return Math.round(valeur * 10.0) / 10.0;
    }
}
