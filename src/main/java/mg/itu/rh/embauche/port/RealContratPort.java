package mg.itu.rh.embauche.port;

import mg.itu.rh.contrat.repository.AffectationRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.OnboardingRepository;
import mg.itu.rh.contrat.service.AffectationService;
import mg.itu.rh.contrat.service.ContratService;
import mg.itu.rh.embauche.model.TypeContrat;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Implémentation réelle du port module 3 vers le module 4 sans stockage mémoire. */
@Service
public class RealContratPort implements ContratPort {

    private final ContratRepository contratRepo;
    private final AffectationRepository affectationRepo;
    private final OnboardingRepository onboardingRepo;
    private final ContratService contratService;
    private final AffectationService affectationService;

    public RealContratPort(ContratRepository contratRepo,
                          AffectationRepository affectationRepo,
                          OnboardingRepository onboardingRepo,
                          ContratService contratService,
                          AffectationService affectationService) {
        this.contratRepo = contratRepo;
        this.affectationRepo = affectationRepo;
        this.onboardingRepo = onboardingRepo;
        this.contratService = contratService;
        this.affectationService = affectationService;
    }

    @Override
    public Long creerContratInitial(Long idEmploye, Long idPoste, TypeContrat type, LocalDate dateDebut,
            BigDecimal salaire, Long idProposition) {
        return contratService.creerContratInitial(idEmploye, type.name(), dateDebut, salaire).getId();
    }

    @Override
    public Long creerAffectation(Long idEmploye, Long idPoste, LocalDate dateDebut, Long idContrat) {
        return affectationService.creerDepuisEmbauche(idEmploye, idPoste, idContrat, dateDebut).getId();
    }

    @Override
    public List<ContratResume> contratsDe(Long idEmploye) {
        return contratRepo.findByEmployeIdOrderByDateDebutDesc(idEmploye).stream()
                .map(c -> new ContratResume(c.getId(), c.getTypeContrat().getCode(), c.getDateDebut(), c.getDateFin(), c.getStatut().name()))
                .toList();
    }

    @Override
    public List<AffectationResume> affectationsDe(Long idEmploye) {
        return affectationRepo.findByEmployeIdOrderByDateDebutDesc(idEmploye).stream()
                .map(a -> new AffectationResume(a.getId(), a.getPoste().getId(), a.getPoste().getCode() + " - " + a.getPoste().getIntitule(), a.getDateDebut(), a.getDateFin()))
                .toList();
    }

    @Override
    public Optional<String> avancementOnboarding(Long idEmploye) {
        return onboardingRepo.findByEmployeIdOrderByDateDebutDesc(idEmploye).stream()
                .findFirst()
                .map(onboarding -> {
                    long total = onboarding.getTaches().size();
                    long faits = onboarding.getTaches().stream().filter(t -> t.getStatut() != null && t.getStatut().name().equals("FAIT")).count();
                    return total == 0 ? "0 / 0 taches" : faits + " / " + total + " taches";
                });
    }

    private String genererNumero() {
        return String.format("CTR-%04d", contratRepo.prochainNumero());
    }
}
