package mg.itu.rh.embauche.port;

import mg.itu.rh.besoin.model.Poste;
import mg.itu.rh.besoin.repository.PosteRepository;
import mg.itu.rh.contrat.model.Affectation;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.Onboarding;
import mg.itu.rh.contrat.model.StatutContrat;
import mg.itu.rh.contrat.model.StatutOnboarding;
import mg.itu.rh.contrat.repository.AffectationRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.contrat.repository.OnboardingRepository;
import mg.itu.rh.contrat.repository.TypeContratRepository;
import mg.itu.rh.embauche.model.TypeContrat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Implémentation legacy conservée seulement pour compatibilité, sans être injectée par Spring. */
class StubContratPort implements ContratPort {

    private final ContratRepository contratRepo;
    private final AffectationRepository affectationRepo;
    private final OnboardingRepository onboardingRepo;
    private final EmployeRepository employeRepo;
    private final PosteRepository posteRepo;
    private final TypeContratRepository typeContratRepo;

    public StubContratPort(ContratRepository contratRepo,
                          AffectationRepository affectationRepo,
                          OnboardingRepository onboardingRepo,
                          EmployeRepository employeRepo,
                          PosteRepository posteRepo,
                          TypeContratRepository typeContratRepo) {
        this.contratRepo = contratRepo;
        this.affectationRepo = affectationRepo;
        this.onboardingRepo = onboardingRepo;
        this.employeRepo = employeRepo;
        this.posteRepo = posteRepo;
        this.typeContratRepo = typeContratRepo;
    }

    @Override
    public Long creerContratInitial(Long idEmploye, Long idPoste, TypeContrat type, LocalDate dateDebut,
            BigDecimal salaire, Long idProposition) {
        Employe employe = employeRepo.findById(idEmploye)
                .orElseThrow(() -> new IllegalArgumentException("Employé introuvable : " + idEmploye));
        mg.itu.rh.contrat.model.TypeContrat typeContrat = typeContratRepo.findByCode(type.name())
                .orElseThrow(() -> new IllegalArgumentException("Type de contrat introuvable : " + type));

        Contrat contrat = new Contrat();
        contrat.setNumero(genererNumero());
        contrat.setEmploye(employe);
        contrat.setTypeContrat(typeContrat);
        contrat.setDateDebut(dateDebut);
        contrat.setDateFin(switch (type) {
            case CE -> dateDebut.plusMonths(6).minusDays(1);
            case CDD -> dateDebut.plusMonths(24).minusDays(1);
            case CDI -> null;
        });
        contrat.setSalaireBase(salaire);
        contrat.setStatut(StatutContrat.CREE);

        return contratRepo.save(contrat).getId();
    }

    @Override
    public Long creerAffectation(Long idEmploye, Long idPoste, LocalDate dateDebut, Long idContrat) {
        Employe employe = employeRepo.findById(idEmploye)
                .orElseThrow(() -> new IllegalArgumentException("Employé introuvable : " + idEmploye));
        Poste poste = posteRepo.findById(idPoste)
                .orElseThrow(() -> new IllegalArgumentException("Poste introuvable : " + idPoste));
        Contrat contrat = contratRepo.findById(idContrat)
                .orElseThrow(() -> new IllegalArgumentException("Contrat introuvable : " + idContrat));

        Affectation affectation = new Affectation();
        affectation.setEmploye(employe);
        affectation.setPoste(poste);
        affectation.setContrat(contrat);
        affectation.setDateDebut(dateDebut);
        affectation.setDateFin(null);

        return affectationRepo.save(affectation).getId();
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