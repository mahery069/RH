package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.dto.ContratForm;
import mg.itu.rh.contrat.dto.ContratVue;
import mg.itu.rh.contrat.dto.KpiContrat;
import mg.itu.rh.contrat.event.ContratSigneEvent;
import mg.itu.rh.contrat.model.*;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.contrat.repository.ModeleOnboardingRepository;
import mg.itu.rh.contrat.repository.OnboardingRepository;
import mg.itu.rh.contrat.repository.TypeContratRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.ParametreService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class ContratService {

    private final ContratRepository repo;
    private final EmployeRepository employeRepo;
    private final TypeContratRepository typeContratRepo;
    private final OnboardingRepository onboardingRepo;
    private final ModeleOnboardingRepository modeleOnboardingRepo;
    private final JournalService journal;
    private final ParametreService parametreService;
    private final ApplicationEventPublisher publisher;
    private final AccessGuard guard;

    public Contrat creer(ContratForm f) {
        guard.requireRole("RH", "ADMIN");
        return creerInterne(f);
    }

    public Contrat creerDepuisRecrutement(ContratForm f) {
        return creerInterne(f);
    }

    public Contrat creerContratInitial(Long idEmploye, String codeType, LocalDate dateDebut, BigDecimal salaire) {
        Employe employe = employeRepo.findById(idEmploye)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
        if (employe.getStatut() != StatutEmploye.ACTIF) {
            throw new RegleMetierException("Un employé non ACTIF ne peut pas créer un contrat");
        }

        TypeContrat typeContrat = typeContratRepo.findByCode(codeType)
                .orElseThrow(() -> new RegleMetierException("Type de contrat introuvable : " + codeType));

        LocalDate dateFin = switch (codeType) {
            case "CE" -> dateDebut.plusMonths(parametreService.getInt("DUREE_MAX_CE_MOIS", 6)).minusDays(1);
            case "CDD" -> dateDebut.plusMonths(parametreService.getInt("DUREE_MAX_CDD_MOIS", 24)).minusDays(1);
            default -> null;
        };

        validerDuree(typeContrat, dateDebut, dateFin);
        validerNonChevauchement(idEmploye, dateDebut, dateFin, null);

        Contrat contrat = new Contrat();
        contrat.setNumero(genererNumero());
        contrat.setEmploye(employe);
        contrat.setTypeContrat(typeContrat);
        contrat.setDateDebut(dateDebut);
        contrat.setDateFin(dateFin);
        contrat.setSalaireBase(salaire);
        contrat.setStatut(StatutContrat.CREE);

        contrat = repo.save(contrat);
        journal.enregistrer("CONTRAT", contrat.getId(), "CREER", null, contrat.getStatut().name(), contrat.getNumero());
        return contrat;
    }

    private Contrat creerInterne(ContratForm f) {
        Employe employe = employeRepo.findById(f.getEmployeId())
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));

        if (employe.getStatut() != StatutEmploye.ACTIF) {
            throw new RegleMetierException("Un employé non ACTIF ne peut pas recevoir un contrat");
        }

        TypeContrat typeContrat = typeContratRepo.findById(f.getTypeContratId())
                .orElseThrow(() -> new RegleMetierException("Type de contrat introuvable"));

        validerDuree(typeContrat, f.getDateDebut(), f.getDateFin());
        validerNonChevauchement(employe.getId(), f.getDateDebut(), f.getDateFin(), null);

        Contrat contrat = new Contrat();
        contrat.setNumero(genererNumero());
        contrat.setEmploye(employe);
        contrat.setTypeContrat(typeContrat);
        contrat.setDateDebut(f.getDateDebut());
        contrat.setDateFin(f.getDateFin());
        contrat.setSalaireBase(f.getSalaireBase());
        contrat.setStatut(StatutContrat.CREE);

        if (f.getContratPrecedentId() != null) {
            Contrat precedent = repo.findById(f.getContratPrecedentId())
                    .orElseThrow(() -> new RegleMetierException("Contrat précédent introuvable"));
            if (!precedent.getEmploye().getId().equals(employe.getId())) {
                throw new RegleMetierException("Le contrat précédent doit appartenir au même employé");
            }
            contrat.setContratPrecedent(precedent);
        }

        contrat = repo.save(contrat);
        journal.enregistrer("CONTRAT", contrat.getId(), "CREER", null, contrat.getStatut().name(), contrat.getNumero());
        return contrat;
    }

    public Contrat modifier(Long id, ContratForm f) {
        guard.requireRole("RH", "ADMIN");
        Contrat contrat = getById(id);

        if (contrat.getStatut() != StatutContrat.CREE) {
            throw new RegleMetierException("Seul un contrat au statut CREE peut être modifié (M4-RG04)");
        }

        TypeContrat typeContrat = typeContratRepo.findById(f.getTypeContratId())
                .orElseThrow(() -> new RegleMetierException("Type de contrat introuvable"));

        validerDuree(typeContrat, f.getDateDebut(), f.getDateFin());
        validerNonChevauchement(contrat.getEmploye().getId(), f.getDateDebut(), f.getDateFin(), contrat.getId());

        contrat.setTypeContrat(typeContrat);
        contrat.setDateDebut(f.getDateDebut());
        contrat.setDateFin(f.getDateFin());
        contrat.setSalaireBase(f.getSalaireBase());

        contrat = repo.save(contrat);
        journal.enregistrer("CONTRAT", contrat.getId(), "MODIFIER", contrat.getStatut().name(), contrat.getStatut().name(), contrat.getNumero());
        return contrat;
    }

    public Contrat valider(Long id) {
        guard.requireRole("RH", "ADMIN");
        Contrat contrat = getById(id);
        
        if (contrat.getStatut() != StatutContrat.CREE) {
            throw new RegleMetierException("Seul un contrat CREE peut être validé");
        }
        
        contrat.setStatut(StatutContrat.VALIDE);
        contrat = repo.save(contrat);
        journal.enregistrer("CONTRAT", id, "VALIDER", StatutContrat.CREE.name(), StatutContrat.VALIDE.name(), contrat.getNumero());
        return contrat;
    }

    public Contrat signer(Long id, LocalDate dateSignature) {
        guard.requireRole("RH", "ADMIN");
        Contrat contrat = getById(id);
        
        if (contrat.getStatut() != StatutContrat.VALIDE) {
            throw new RegleMetierException("Seul un contrat VALIDE peut être signé");
        }
        
        contrat.setDateSignature(dateSignature);
        contrat.setStatut(StatutContrat.SIGNE);
        contrat = repo.save(contrat);
        publisher.publishEvent(new ContratSigneEvent(contrat.getId(), contrat.getEmploye().getId()));
        journal.enregistrer("CONTRAT", id, "SIGNER", StatutContrat.VALIDE.name(), StatutContrat.SIGNE.name(), contrat.getNumero());
        return contrat;
    }

    public Contrat terminer(Long id, String motif) {
        guard.requireRole("RH", "ADMIN");
        Contrat contrat = getById(id);
        
        if (contrat.getStatut() != StatutContrat.SIGNE) {
            throw new RegleMetierException("Seul un contrat SIGNE peut être terminé");
        }
        
        contrat.setMotifFin(motif);
        contrat.setStatut(StatutContrat.TERMINE);
        contrat = repo.save(contrat);
        journal.enregistrer("CONTRAT", id, "TERMINER", StatutContrat.SIGNE.name(), StatutContrat.TERMINE.name(), contrat.getNumero());
        return contrat;
    }

    public Contrat rompre(Long id, String motif) {
        guard.requireRole("RH", "ADMIN");
        Contrat contrat = getById(id);
        
        if (contrat.getStatut() != StatutContrat.SIGNE) {
            throw new RegleMetierException("Seul un contrat SIGNE peut être rompu");
        }
        
        contrat.setMotifFin(motif);
        contrat.setStatut(StatutContrat.ROMPU);
        contrat = repo.save(contrat);
        journal.enregistrer("CONTRAT", id, "ROMPRE", StatutContrat.SIGNE.name(), StatutContrat.ROMPU.name(), contrat.getNumero());
        return contrat;
    }

    public Contrat renouveler(Long id, ContratForm f) {
        guard.requireRole("RH", "ADMIN");
        Contrat contratPrecedent = getById(id);

        if (contratPrecedent.getStatut() != StatutContrat.SIGNE) {
            throw new RegleMetierException("Seul un contrat SIGNE peut être renouvelé");
        }

        if (contratPrecedent.getDateFin() == null) {
            throw new RegleMetierException("Un CDI ne peut pas être renouvelé");
        }

        TypeContrat typeContrat = f.getTypeContratId() != null
                ? typeContratRepo.findById(f.getTypeContratId()).orElseThrow(() -> new RegleMetierException("Type de contrat introuvable"))
                : contratPrecedent.getTypeContrat();

        String codeType = typeContrat.getCode();
        int nombreRenouvellements = compterRenouvellementsDuMemeType(contratPrecedent, codeType);
        int maxRenouvellements = switch (codeType) {
            case "CE" -> parametreService.getInt("MAX_RENOUVELLEMENT_CE", 1);
            case "CDD" -> parametreService.getInt("MAX_RENOUVELLEMENT_CDD", 1);
            default -> 0;
        };
        if (("CE".equals(codeType) || "CDD".equals(codeType)) && nombreRenouvellements >= maxRenouvellements) {
            throw new RegleMetierException("Ce contrat a déjà atteint le nombre maximum de renouvellements (" + maxRenouvellements + ")");
        }

        LocalDate dateDebut = contratPrecedent.getDateFin().plusDays(1);
        Employe employe = contratPrecedent.getEmploye();

        validerDuree(typeContrat, dateDebut, f.getDateFin());
        validerNonChevauchement(employe.getId(), dateDebut, f.getDateFin(), null);

        Contrat nouveauContrat = new Contrat();
        nouveauContrat.setNumero(genererNumero());
        nouveauContrat.setEmploye(employe);
        nouveauContrat.setTypeContrat(typeContrat);
        nouveauContrat.setContratPrecedent(contratPrecedent);
        nouveauContrat.setDateDebut(dateDebut);
        nouveauContrat.setDateFin(f.getDateFin());
        nouveauContrat.setSalaireBase(f.getSalaireBase() != null ? f.getSalaireBase() : contratPrecedent.getSalaireBase());
        nouveauContrat.setStatut(StatutContrat.CREE);

        nouveauContrat = repo.save(nouveauContrat);
        journal.enregistrer("CONTRAT", nouveauContrat.getId(), "RENOUVELER", contratPrecedent.getNumero(), nouveauContrat.getNumero(), "Renouvellement");

        return nouveauContrat;
    }

    @Transactional(readOnly = true)
    public boolean peutRenouveler(Contrat contrat) {
        if (contrat == null) {
            return false;
        }
        if (contrat.getStatut() != StatutContrat.SIGNE) {
            return false;
        }
        if (contrat.getDateFin() == null || contrat.getContratPrecedent() != null) {
            return false;
        }

        String codeType = contrat.getTypeContrat().getCode();
        if (!"CE".equals(codeType) && !"CDD".equals(codeType)) {
            return false;
        }

        int nombreRenouvellements = compterRenouvellementsDuMemeType(contrat, codeType);
        int maxRenouvellements = switch (codeType) {
            case "CE" -> parametreService.getInt("MAX_RENOUVELLEMENT_CE", 1);
            case "CDD" -> parametreService.getInt("MAX_RENOUVELLEMENT_CDD", 1);
            default -> 0;
        };

        return nombreRenouvellements < maxRenouvellements;
    }

    private int compterRenouvellementsDuMemeType(Contrat contrat, String codeType) {
        int count = 0;
        Contrat courant = contrat;

        while (courant.getContratPrecedent() != null) {
            Contrat precedent = courant.getContratPrecedent();
            if (!codeType.equals(precedent.getTypeContrat().getCode())) {
                break;
            }
            count++;
            courant = precedent;
        }

        return count;
    }

    @Transactional(readOnly = true)
    public Contrat getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Contrat introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Contrat> listerParEmploye(Long employeId) {
        return repo.findByEmployeIdOrderByDateDebutDesc(employeId);
    }

    @Transactional(readOnly = true)
    public List<Contrat> listerTous() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public ContratVue vue(Contrat c) {
        return new ContratVue(c);
    }

    @Transactional(readOnly = true)
    public Contrat getContratEnCours(Long employeId) {
        LocalDate aujourdHui = LocalDate.now();
        List<Contrat> contrats = repo.findByEmployeIdOrderByDateDebutDesc(employeId);
        return contrats.stream()
                .filter(c -> c.getStatut() == StatutContrat.SIGNE)
                .filter(c -> c.getDateDebut().isBefore(aujourdHui) || c.getDateDebut().isEqual(aujourdHui))
                .filter(c -> c.getDateFin() == null || c.getDateFin().isAfter(aujourdHui))
                .findFirst()
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<Contrat> listerContratsExpirantBientot(int jours) {
        LocalDate debut = LocalDate.now();
        LocalDate fin = debut.plusDays(jours);
        return repo.findContratsExpirantBientot(StatutContrat.SIGNE, debut, fin);
    }

    @Transactional(readOnly = true)
    public KpiContrat calculerKpi() {
        LocalDate aujourdHui = LocalDate.now();
        
        // KPI 1: Nombre de contrats actifs par type
        List<Contrat> contratsActifs = repo.findAll().stream()
                .filter(c -> c.getStatut() == StatutContrat.SIGNE)
                .filter(c -> c.getDateDebut().isBefore(aujourdHui) || c.getDateDebut().isEqual(aujourdHui))
                .filter(c -> c.getDateFin() == null || c.getDateFin().isAfter(aujourdHui))
                .toList();
        
        long nombreContratsActifsTotal = contratsActifs.size();
        
        Map<String, Long> nombreContratsActifsParType = new HashMap<>();
        for (TypeContrat type : typeContratRepo.findAll()) {
            long count = contratsActifs.stream()
                    .filter(c -> c.getTypeContrat().getId().equals(type.getId()))
                    .count();
            nombreContratsActifsParType.put(type.getLibelle(), count);
        }
        
        // KPI 2: Nombre de contrats expirant dans 30 jours
        int delaiAlerte = parametreService.getIntObligatoire("ALERTE_FIN_CONTRAT_JOURS_30");
        long nombreContratsExpirantDans30Jours = contratsActifs.stream()
                .filter(c -> c.getDateFin() != null)
                .filter(c -> {
                    long joursRestants = ChronoUnit.DAYS.between(aujourdHui, c.getDateFin());
                    return joursRestants >= 0 && joursRestants <= delaiAlerte;
                })
                .count();
        
        // KPI 3: Durée moyenne des contrats
        double dureeMoyenneContratsJours = contratsActifs.stream()
                .filter(c -> c.getDateFin() != null)
                .mapToLong(c -> ChronoUnit.DAYS.between(c.getDateDebut(), c.getDateFin()))
                .average()
                .orElse(0.0);
        
        // KPI 4: Taux de renouvellement
        long nombreContratsRenouvelles = contratsActifs.stream()
                .filter(c -> c.getContratPrecedent() != null)
                .count();
        double tauxRenouvellement = nombreContratsActifsTotal > 0 
                ? (double) nombreContratsRenouvelles / nombreContratsActifsTotal * 100 
                : 0.0;
        
        // KPI 5: Nombre d'onboardings en cours
        long nombreOnboardingsEnCours = onboardingRepo.findByStatut(StatutOnboarding.EN_COURS).size();
        
        // KPI 6: Taux d'avancement moyen des onboardings
        double tauxAvancementMoyenOnboardings = 0.0;
        var onboardingsEnCours = onboardingRepo.findByStatut(StatutOnboarding.EN_COURS);
        if (!onboardingsEnCours.isEmpty()) {
            double totalAvancement = onboardingsEnCours.stream()
                    .mapToDouble(o -> {
                        long totalTaches = o.getTaches().size();
                        if (totalTaches == 0) return 0.0;
                        long tachesFaites = o.getTaches().stream()
                                .filter(t -> t.getStatut() == StatutTache.FAIT)
                                .count();
                        return (double) tachesFaites / totalTaches * 100;
                    })
                    .average()
                    .orElse(0.0);
            tauxAvancementMoyenOnboardings = totalAvancement;
        }
        
        // KPI 7: Nombre de tâches en retard
        long nombreTachesEnRetard = onboardingRepo.findByStatut(StatutOnboarding.EN_COURS).stream()
                .flatMap(o -> o.getTaches().stream())
                .filter(t -> t.getStatut() != StatutTache.FAIT && t.getEcheance() != null && t.getEcheance().isBefore(aujourdHui))
                .count();
        
        return new KpiContrat(
                nombreContratsActifsTotal,
                nombreContratsActifsParType,
                nombreContratsExpirantDans30Jours,
                dureeMoyenneContratsJours,
                tauxRenouvellement,
                nombreOnboardingsEnCours,
                tauxAvancementMoyenOnboardings,
                nombreTachesEnRetard
        );
    }

    private void validerDuree(TypeContrat typeContrat, LocalDate debut, LocalDate fin) {
        if (debut == null) {
            throw new RegleMetierException("La date de début est obligatoire");
        }

        if (typeContrat.getADateFin() && fin == null) {
            throw new RegleMetierException("Ce type de contrat nécessite une date de fin");
        }

        if (!typeContrat.getADateFin() && fin != null) {
            throw new RegleMetierException("Ce type de contrat ne doit pas avoir de date de fin");
        }

        if (fin != null && fin.isBefore(debut)) {
            throw new RegleMetierException("La date de fin ne peut pas être avant la date de début");
        }

        if (fin != null) {
            String code = typeContrat.getCode();
            if ("CE".equals(code) || "CDD".equals(code)) {
                int dureeMaxMois = parametreService.getIntObligatoire("DUREE_MAX_" + code + "_MOIS");
                LocalDate dateLimite = debut.plusMonths(dureeMaxMois).minusDays(1);
                if (fin.isAfter(dateLimite)) {
                    throw new RegleMetierException("Le contrat " + code + " ne peut pas dépasser " + dureeMaxMois + " mois");
                }
            }
        }
    }

    private void validerNonChevauchement(Long employeId, LocalDate debut, LocalDate fin) {
        validerNonChevauchement(employeId, debut, fin, null);
    }

    private void validerNonChevauchement(Long employeId, LocalDate debut, LocalDate fin, Long contratIgnoreId) {
        List<Contrat> contratsExistants = repo.findByEmployeIdOrderByDateDebutDesc(employeId);

        for (Contrat c : contratsExistants) {
            if (contratIgnoreId != null && c.getId().equals(contratIgnoreId)) {
                continue;
            }
            if (c.getStatut() == StatutContrat.ROMPU || c.getStatut() == StatutContrat.TERMINE) {
                continue;
            }

            LocalDate finExistante = c.getDateFin() != null ? c.getDateFin() : LocalDate.MAX;
            LocalDate finNouvelle = fin != null ? fin : LocalDate.MAX;

            if (debut.isBefore(finExistante) && finNouvelle.isAfter(c.getDateDebut())) {
                throw new RegleMetierException("Chevauchement de contrats détecté avec le contrat " + c.getNumero());
            }
        }
    }

    private String genererNumero() {
        return String.format("CTR-%04d", repo.prochainNumero());
    }
}
