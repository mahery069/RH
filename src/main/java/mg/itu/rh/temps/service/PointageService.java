package mg.itu.rh.temps.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.commun.paie.VariablePaieDto;
import mg.itu.rh.conge.port.AbsencePort;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.temps.dto.PointageMobileRequest;
import mg.itu.rh.temps.dto.PointageResultat;
import mg.itu.rh.temps.dto.ControleClotureTemps;
import mg.itu.rh.temps.model.*;
import mg.itu.rh.temps.port.RegimeTravailPort;
import mg.itu.rh.temps.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class PointageService {

    private static final double TERRE_RAYON_METRES = 6_371_000;

    private final PointageRepository pointageRepo;
    private final AnomaliePointageRepository anomalieRepo;
    private final EmployeRepository employeRepo;
    private final EmployeSiteRepository employeSiteRepo;
    private final AppareilEmployeRepository appareilRepo;
    private final JetonQrUtiliseRepository jetonRepo;
    private final ClotureTempsRepository clotureRepo;
    private final RegimeTravailPort regimePort;
    private final AbsencePort absencePort;
    private final UtilisateurCourant utilisateurCourant;
    private final UtilisateurRepository utilisateurRepo;
    private final NotificationService notifications;
    private final AccessGuard guard;
    private final JournalService journal;
    private final JetonQrService jetonQrService;
    private final PointageFlux pointageFlux;

    @Value("${POINTAGE_PRECISION_MAX_M:80}")
    private double precisionMaxMetres;

    @Value("${POINTAGE_INTERVALLE_MIN_SECONDES:60}")
    private long intervalleMinSecondes;

    @Value("${POINTAGE_RAYON_DEFAUT_M:100}")
    private double rayonDefautMetres;

    @Value("${POINTAGE_APPAREILS_MAX:2}")
    private long appareilsMax;

    @Value("${rh.temps.gps-obligatoire:true}")
    private boolean gpsObligatoire;

    @Transactional(readOnly = true)
    public List<Pointage> mesPointages(YearMonth mois) {
        Employe employe = employeCourant();
        return pointageRepo.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                employe.getId(), mois.atDay(1), mois.atEndOfMonth());
    }

    public PointageResultat pointerMobile(PointageMobileRequest demande) {
        guard.requireRole("EMPLOYE");
        Employe employe = employeCourant();
        LocalDateTime maintenant = LocalDateTime.now();
        LocalDate date = maintenant.toLocalDate();
        verifierEmployeEtRegime(employe, date);
        verifierMoisOuvert(date);

        if (demande.precision() != null && demande.precision().doubleValue() > precisionMaxMetres) {
            throw new RegleMetierException("La précision GPS est insuffisante");
        }
        if (demande.mode() == Pointage.Mode.MANUEL) {
            throw new RegleMetierException("Le pointage manuel est réservé aux RH");
        }

        String nonce = null;
        if (demande.mode() == Pointage.Mode.QR) {
            if (demande.jeton() == null || demande.jeton().isBlank()) {
                throw new RegleMetierException("Le jeton QR est obligatoire");
            }
            try {
                nonce = jetonQrService.verifierEtExtraireNonce(demande.jeton());
            } catch (IllegalArgumentException | IllegalStateException e) {
                throw new RegleMetierException(e.getMessage());
            }
            if (jetonRepo.existsById(nonce)) {
                throw new RegleMetierException("Ce QR a déjà été utilisé");
            }
        } else if (gpsObligatoire && (demande.latitude() == null || demande.longitude() == null)) {
            throw new RegleMetierException("La position GPS est obligatoire");
        }

        SiteDistance siteDistance = trouverSiteAutorise(employe, date, demande.latitude(), demande.longitude());
        if (siteDistance == null || siteDistance.distanceMetres() > siteDistance.rayonMetres()) {
            enregistrerAnomalie(employe, null, date, AnomaliePointage.TypeAnomalie.HORS_ZONE,
                    "Pointage refusé : position hors du rayon autorisé");
            return new PointageResultat(false, "Vous êtes hors de la zone de pointage autorisée", null, false);
        }

        LocalDateTime dernierPointage = dernierEvenement(employe.getId(), date);
        if (dernierPointage != null && Duration.between(dernierPointage, maintenant).getSeconds() < intervalleMinSecondes) {
            enregistrerAnomalie(employe, null, date, AnomaliePointage.TypeAnomalie.SCAN_TROP_RAPIDE,
                    "Pointage refusé : intervalle minimal non respecté");
            return new PointageResultat(false, "Attendez avant de pointer à nouveau", null, false);
        }

        AppareilEmploye appareil = trouverOuEnregistrerAppareil(employe, demande);
        boolean appareilInconnu = appareil.getStatut() != AppareilEmploye.Statut.ACTIF;
        Pointage pointage = enregistrerEvenement(employe, appareil, siteDistance,
                demande.precision(), maintenant, appareilInconnu, demande.mode());
        if (nonce != null) {
            JetonQrUtilise utilise = new JetonQrUtilise();
            utilise.setNonce(nonce);
            utilise.setEmploye(employe);
            utilise.setDateUtilisation(maintenant);
            jetonRepo.save(utilise);
        }
        if (appareilInconnu) {
            enregistrerAnomalie(employe, pointage, date, AnomaliePointage.TypeAnomalie.APPAREIL_INCONNU,
                    "Appareil en attente d'approbation RH");
        }
        pointageFlux.publier(new PointageFlux.EvenementPointage(employe.getMatricule(),
                pointage.getHeureSortie() == null ? "Entrée enregistrée" : "Sortie enregistrée"));
        journal.enregistrer("POINTAGE", pointage.getId(), "POINTER", null,
                pointage.getHeureSortie() == null ? "ENTREE" : "SORTIE", employe.getMatricule());
        return new PointageResultat(true,
                pointage.getHeureSortie() == null ? "Entrée enregistrée" : "Sortie enregistrée",
                pointage.getId(), appareilInconnu);
    }

    public Pointage pointerManuellement(Long employeId, LocalDateTime horodatage, String motif) {
        guard.requireRole("RH", "ADMIN");
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Un motif est obligatoire pour un pointage manuel");
        }
        if (horodatage == null || horodatage.isAfter(LocalDateTime.now())) {
            throw new RegleMetierException("La date du pointage ne peut pas être dans le futur");
        }
        Employe employe = employeRepo.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
        verifierMoisOuvert(horodatage.toLocalDate());
        Pointage p = enregistrerEvenement(employe, null, null, null, horodatage, false, Pointage.Mode.MANUEL);
        p.setSaisiPar(utilisateurConnecte());
        p.setCommentaire(motif.trim());
        p.setStatut(Pointage.Statut.CORRIGE);
        p = pointageRepo.save(p);
        journal.enregistrer("POINTAGE", p.getId(), "CORRIGER_MANUELLEMENT", null,
                p.getDatePointage() + " " + p.getHeureEntree(), motif);
        return p;
    }

    public AppareilEmploye validerAppareil(Long appareilId) {
        guard.requireRole("RH", "ADMIN");
        AppareilEmploye appareil = appareilRepo.findById(appareilId)
                .orElseThrow(() -> new RegleMetierException("Appareil introuvable"));
        long actifs = appareilRepo.findByEmployeIdAndStatut(
                appareil.getEmploye().getId(), AppareilEmploye.Statut.ACTIF).size();
        if (appareil.getStatut() != AppareilEmploye.Statut.EN_ATTENTE) {
            throw new RegleMetierException("Seul un appareil en attente peut être validé");
        }
        if (actifs >= appareilsMax) {
            throw new RegleMetierException("L'employé a déjà atteint le nombre maximal d'appareils actifs");
        }
        appareil.setStatut(AppareilEmploye.Statut.ACTIF);
        appareil = appareilRepo.save(appareil);
        journal.enregistrer("APPAREIL_EMPLOYE", appareilId, "VALIDER", "EN_ATTENTE", "ACTIF",
                appareil.getEmploye().getMatricule());
        return appareil;
    }

    public AnomaliePointage traiterAnomalie(Long anomalieId, boolean corriger, String commentaire) {
        return traiterAnomalie(anomalieId, corriger, commentaire, null);
    }

    public AnomaliePointage traiterAnomalie(Long anomalieId, boolean corriger, String commentaire,
                                             LocalTime heureSortieCorrigee) {
        guard.requireRole("RH", "ADMIN");
        AnomaliePointage anomalie = anomalieRepo.findById(anomalieId)
                .orElseThrow(() -> new RegleMetierException("Anomalie introuvable"));
        if (anomalie.getStatut() != AnomaliePointage.Statut.OUVERTE) {
            throw new RegleMetierException("Cette anomalie a déjà été traitée");
        }
        if (commentaire == null || commentaire.isBlank()) {
            throw new RegleMetierException("Un commentaire est obligatoire");
        }
        if (anomalie.getType() == AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE) {
            if (!corriger) {
                throw new RegleMetierException("La sortie proposée doit être confirmée ou corrigée avant clôture");
            }
            Pointage pointage = anomalie.getPointage();
            if (pointage == null) {
                throw new RegleMetierException("Le pointage lié à cette sortie automatique est introuvable");
            }
            if (heureSortieCorrigee != null) {
                if (!heureSortieCorrigee.isAfter(pointage.getHeureEntree())) {
                    throw new RegleMetierException("La sortie doit être postérieure à l'entrée");
                }
                pointage.setHeureSortie(heureSortieCorrigee);
            }
            pointage.setAVerifier(false);
            pointage.setStatut(Pointage.Statut.CORRIGE);
            pointage.setCommentaire(commentaire.trim());
            pointageRepo.save(pointage);
        }
        anomalie.setStatut(corriger ? AnomaliePointage.Statut.CORRIGEE : AnomaliePointage.Statut.IGNOREE);
        anomalie.setTraitant(utilisateurConnecte());
        anomalie.setCommentaire(commentaire.trim());
        anomalie = anomalieRepo.save(anomalie);
        journal.enregistrer("ANOMALIE_POINTAGE", anomalieId, corriger ? "CORRIGER" : "IGNORER",
                "OUVERTE", anomalie.getStatut().name(), commentaire);
        return anomalie;
    }

    public Pointage confirmerSortieAutomatique(Long pointageId) {
        guard.requireRole("EMPLOYE");
        Employe employe = employeCourant();
        Pointage pointage = pointageRepo.findById(pointageId)
                .orElseThrow(() -> new RegleMetierException("Pointage introuvable"));
        if (!employe.getId().equals(pointage.getEmploye().getId())) {
            throw new RegleMetierException("Ce pointage ne vous appartient pas");
        }
        if (!pointage.getDatePointage().equals(LocalDate.now().minusDays(1))
                || !Boolean.TRUE.equals(pointage.getAVerifier())) {
            throw new RegleMetierException("Cette sortie automatique n'est plus à confirmer");
        }
        AnomaliePointage anomalie = anomalieRepo
                .findByPointageIdAndTypeAndStatut(pointageId,
                        AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE,
                        AnomaliePointage.Statut.OUVERTE).stream().findFirst()
                .orElseThrow(() -> new RegleMetierException("Aucune sortie automatique à confirmer"));
        pointage.setAVerifier(false);
        pointage.setStatut(Pointage.Statut.VALIDE);
        pointage.setCommentaire("Sortie automatique confirmée par l'employé");
        pointageRepo.save(pointage);
        anomalie.setStatut(AnomaliePointage.Statut.CORRIGEE);
        anomalie.setTraitant(utilisateurConnecte());
        anomalie.setCommentaire("Sortie automatique confirmée par l'employé");
        anomalieRepo.save(anomalie);
        journal.enregistrer("POINTAGE", pointageId, "CONFIRMER_SORTIE_AUTO",
                "A_VERIFIER", "VALIDE", anomalie.getCommentaire());
        return pointage;
    }

    @Transactional(readOnly = true)
    public List<Pointage> tousLesPointages(YearMonth periode) {
        guard.requireRole("RH", "ADMIN");
        return pointageRepo.findByDatePointageBetween(periode.atDay(1), periode.atEndOfMonth());
    }

    @Transactional(readOnly = true)
    public List<AppareilEmploye> appareilsEnAttente() {
        guard.requireRole("RH", "ADMIN");
        return appareilRepo.findAll().stream()
                .filter(a -> a.getStatut() == AppareilEmploye.Statut.EN_ATTENTE).toList();
    }

    public ClotureTemps cloturerMois(int annee, int mois) {
        guard.requireRole("RH", "ADMIN");
        ControleClotureTemps controle = precontrolerCloture(periodeCloture(annee, mois));
        YearMonth periode = controle.periode();
        if (controle.anomaliesOuvertes() > 0) {
            throw new RegleMetierException("Impossible de clôturer : des anomalies restent à traiter");
        }
        if (controle.sessionsOuvertes() > 0) {
            throw new RegleMetierException("Impossible de clôturer : des sessions de pointage restent ouvertes");
        }
        if (controle.pointagesAConfirmer() > 0) {
            throw new RegleMetierException("Impossible de clôturer : des pointages restent à confirmer par la RH ou l'employé");
        }
        ClotureTemps cloture = clotureRepo.findByAnneeAndMois(annee, mois).orElseGet(ClotureTemps::new);
        cloture.setAnnee(annee);
        cloture.setMois(mois);
        cloture.setStatut(ClotureTemps.Statut.CLOTURE);
        cloture.setDateCloture(LocalDateTime.now());
        cloture.setCloturePar(utilisateurConnecte());
        cloture = clotureRepo.save(cloture);
        journal.enregistrer("CLOTURE_TEMPS", cloture.getId(), "CLOTURER", "OUVERT", "CLOTURE", periode.toString());
        return cloture;
    }

    @Transactional(readOnly = true)
    public ControleClotureTemps precontrolerCloture(int annee, int mois) {
        guard.requireRole("RH", "ADMIN");
        return precontrolerCloture(periodeCloture(annee, mois));
    }

    private YearMonth periodeCloture(int annee, int mois) {
        try {
            return YearMonth.of(annee, mois);
        } catch (RuntimeException e) {
            throw new RegleMetierException("Période invalide");
        }
    }

    private ControleClotureTemps precontrolerCloture(YearMonth periode) {
        int anomaliesOuvertes = (int) anomalieRepo.findByDateBetween(
                        periode.atDay(1), periode.atEndOfMonth()).stream()
                .filter(a -> a.getStatut() == AnomaliePointage.Statut.OUVERTE).count();
        List<Pointage> pointages = pointageRepo.findByDatePointageBetween(
                periode.atDay(1), periode.atEndOfMonth());
        int sessionsOuvertes = (int) pointages.stream()
                .filter(p -> p.getHeureSortie() == null).count();
        int pointagesAConfirmer = (int) pointages.stream()
                .filter(p -> Boolean.TRUE.equals(p.getAVerifier())).count();
        return new ControleClotureTemps(periode, anomaliesOuvertes, sessionsOuvertes, pointagesAConfirmer);
    }

    @Transactional(readOnly = true)
    public List<AnomaliePointage> anomaliesOuvertes() {
        guard.requireRole("RH", "ADMIN");
        return anomalieRepo.findByStatut(AnomaliePointage.Statut.OUVERTE);
    }

    @Scheduled(cron = "0 5 1 * * *")
    public void detecterAbsencesSansPointage() {
        LocalDate date = LocalDate.now().minusDays(1);
        if (clotureRepo.findByAnneeAndMois(date.getYear(), date.getMonthValue())
                .filter(c -> c.getStatut() == ClotureTemps.Statut.CLOTURE).isPresent()) {
            return;
        }
        for (Employe employe : employeRepo.findByStatut(StatutEmploye.ACTIF)) {
            if (!regimePort.estJourTravaille(employe.getId(), date)
                    || absencePort.estAbsent(employe.getId(), date)
                    || !pointageRepo.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                            employe.getId(), date, date).isEmpty()
                    || anomalieRepo.existsByEmployeIdAndDateAndType(employe.getId(), date,
                            AnomaliePointage.TypeAnomalie.ABSENCE_NON_JUSTIFIEE)) {
                continue;
            }
            enregistrerAnomalie(employe, null, date,
                    AnomaliePointage.TypeAnomalie.ABSENCE_NON_JUSTIFIEE,
                    "Jour travaillé sans pointage ni absence approuvée");
        }
    }

    @Scheduled(cron = "0 10 1 * * *")
    public void proposerSortiesAutomatiquesOubliees() {
        LocalDate date = LocalDate.now().minusDays(1);
        if (clotureRepo.findByAnneeAndMois(date.getYear(), date.getMonthValue())
                .filter(c -> c.getStatut() == ClotureTemps.Statut.CLOTURE).isPresent()) {
            return;
        }
        for (Pointage pointage : pointageRepo.findByDatePointageBetween(date, date)) {
            if (pointage.getHeureSortie() != null
                    || anomalieRepo.existsByEmployeIdAndDateAndType(pointage.getEmploye().getId(), date,
                    AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE)) {
                continue;
            }
            regimePort.heureFinTheorique(pointage.getEmploye().getId(), date)
                    .filter(fin -> fin.isAfter(pointage.getHeureEntree()))
                    .ifPresent(fin -> {
                        pointage.setHeureSortie(fin);
                        pointage.setAVerifier(true);
                        pointage.setStatut(Pointage.Statut.ANOMALIE);
                        pointage.setCommentaire("AUTO_CLOTURE_SORTIE_OUBLIEE: sortie proposée à l'heure théorique");
                        pointageRepo.save(pointage);
                        enregistrerAnomalie(pointage.getEmploye(), pointage, date,
                                AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE,
                                "Sortie oubliée : proposition automatique à confirmer par l'employé");
                    });
        }
    }

    @Scheduled(cron = "0 20 1 * * *")
    public void alerterRetardsRecurrentAuManager() {
        LocalDate fin = LocalDate.now().minusDays(1);
        LocalDate debut = fin.minusDays(29);
        for (Employe employe : employeRepo.findByStatut(StatutEmploye.ACTIF)) {
            if (employe.getManagerEmployeId() == null
                    || anomalieRepo.existsByEmployeIdAndDateBetweenAndType(employe.getId(), debut, fin,
                    AnomaliePointage.TypeAnomalie.RETARD_RECURRENT)
                    || compterRetards(employe.getId(), debut, fin) < 3) {
                continue;
            }
            utilisateurRepo.findByIdEmploye(employe.getManagerEmployeId())
                    .filter(u -> u.isActif() && u.getRole() != null
                            && "MANAGER".equals(u.getRole().getCode()))
                    .ifPresent(manager -> {
                        enregistrerAnomalie(employe, null, fin,
                                AnomaliePointage.TypeAnomalie.RETARD_RECURRENT,
                                "Au moins trois retards constatés sur les 30 derniers jours");
                        notifications.notifier(manager.getId(),
                                "Retards récurrents : " + employe.getPrenom() + " " + employe.getNom()
                                        + " compte au moins trois retards sur les 30 derniers jours",
                                "/temps/pointages");
                    });
        }
    }

    private long compterRetards(Long employeId, LocalDate debut, LocalDate fin) {
        List<Pointage> pointages = pointageRepo
                .findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                        employeId, debut, fin);
        java.util.Set<LocalDate> joursTraites = new java.util.HashSet<>();
        long retards = 0;
        for (Pointage pointage : pointages) {
            if (pointage.getHeureEntree() == null || Boolean.TRUE.equals(pointage.getAVerifier())
                    || !joursTraites.add(pointage.getDatePointage())) {
                continue;
            }
            var regime = regimePort.regimeActif(employeId, pointage.getDatePointage());
            if (regime.isEmpty()) {
                continue;
            }
            var horaires = regimePort.horairesDuJour(regime.get().id(),
                    pointage.getDatePointage().getDayOfWeek().getValue());
            if (horaires.isEmpty()) {
                continue;
            }
            LocalTime limite = horaires.get().getHeureDebut().plusMinutes(
                    regime.get().toleranceRetardMinutes() == null
                            ? 0 : regime.get().toleranceRetardMinutes());
            if (pointage.getHeureEntree().isAfter(limite)) {
                retards++;
            }
        }
        return retards;
    }

    @Transactional(readOnly = true)
    public List<Long> sortiesAutomatiquesAConfirmer(List<Pointage> pointages) {
        Long employeId = employeCourant().getId();
        return pointages.stream()
                .filter(p -> p.getEmploye().getId().equals(employeId))
                .filter(p -> Boolean.TRUE.equals(p.getAVerifier()))
                .filter(p -> !anomalieRepo.findByPointageIdAndTypeAndStatut(p.getId(),
                        AnomaliePointage.TypeAnomalie.AUTO_CLOTURE_SORTIE_OUBLIEE,
                        AnomaliePointage.Statut.OUVERTE).isEmpty())
                .map(Pointage::getId)
                .toList();
    }

    @Transactional(readOnly = true)
    public Recapitulatif recapitulatif(Long employeId, YearMonth periode) {
        guard.requireRole("RH", "ADMIN", "EMPLOYE");
        if ("EMPLOYE".equals(utilisateurCourant.getRole()) && !employeCourant().getId().equals(employeId)) {
            throw new RegleMetierException("Accès non autorisé au récapitulatif d'un autre employé");
        }
        List<Pointage> pointages = pointageRepo.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                employeId, periode.atDay(1), periode.atEndOfMonth());
        BigDecimal heures = BigDecimal.ZERO;
        BigDecimal retard = BigDecimal.ZERO;
        BigDecimal heuresSupp = BigDecimal.ZERO;
        for (LocalDate jour = periode.atDay(1); !jour.isAfter(periode.atEndOfMonth()); jour = jour.plusDays(1)) {
            LocalDate dateCourante = jour;
            List<Pointage> duJour = pointages.stream().filter(p -> p.getDatePointage().equals(dateCourante)).toList();
            if (duJour.isEmpty()) {
                if (regimePort.estJourTravaille(employeId, jour) && !absencePort.estAbsent(employeId, jour)) {
                    // L'absence de pointage est laissée à la tâche de contrôle quotidien.
                }
                continue;
            }
            BigDecimal duree = calculerHeuresTravaillees(employeId, jour, duJour);
            heures = heures.add(duree);
            double theorique = regimePort.heuresTheoriques(employeId, jour);
            heuresSupp = heuresSupp.add(duree.subtract(BigDecimal.valueOf(theorique)).max(BigDecimal.ZERO));
            retard = retard.add(calculerRetard(employeId, jour, duJour));
        }
        return new Recapitulatif(employeId, periode, heures, retard, heuresSupp);
    }

    public List<VariablePaieDto> variablesPaie(Long employeId, YearMonth periode) {
        Recapitulatif r = recapitulatif(employeId, periode);
        Employe employe = employeRepo.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
        return List.of(
                VariablePaieDto.builder().idEmploye(employeId).matricule(employe.getMatricule())
                        .annee(periode.getYear()).mois(periode.getMonthValue()).source("HEURES_SUP")
                        .code("HEURES_SUP").libelle("Heures supplémentaires").valeur(r.heuresSupplementaires())
                        .unite("HEURES").build(),
                VariablePaieDto.builder().idEmploye(employeId).matricule(employe.getMatricule())
                        .annee(periode.getYear()).mois(periode.getMonthValue()).source("MINUTES_RETARD")
                        .code("RETARD").libelle("Minutes de retard")
                        .valeur(r.minutesRetard().setScale(0, RoundingMode.HALF_UP)).unite("MINUTES").build());
    }

    private BigDecimal calculerHeuresTravaillees(Long employeId, LocalDate date, List<Pointage> pointages) {
        BigDecimal minutes = BigDecimal.ZERO;
        for (Pointage p : pointages) {
            if (p.getHeureSortie() == null) {
                continue;
            }
            long duree = Duration.between(p.getHeureEntree(), p.getHeureSortie()).toMinutes();
            var regime = regimePort.regimeActif(employeId, date);
            if (regime.isPresent()) {
                var horaires = regimePort.horairesDuJour(regime.get().id(), date.getDayOfWeek().getValue());
                if (horaires.isPresent() && !p.getHeureEntree().isAfter(horaires.get().getHeureDebut())
                        && !p.getHeureSortie().isBefore(horaires.get().getHeureFin())) {
                    duree -= horaires.get().getPauseMinutes() == null ? 0 : horaires.get().getPauseMinutes();
                }
            }
            minutes = minutes.add(BigDecimal.valueOf(Math.max(duree, 0)));
        }
        return minutes.divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculerRetard(Long employeId, LocalDate date, List<Pointage> pointages) {
        var regime = regimePort.regimeActif(employeId, date);
        if (regime.isEmpty()) {
            return BigDecimal.ZERO;
        }
        var horaires = regimePort.horairesDuJour(regime.get().id(), date.getDayOfWeek().getValue());
        if (horaires.isEmpty()) {
            return BigDecimal.ZERO;
        }
        LocalTime entree = pointages.stream().map(Pointage::getHeureEntree).min(LocalTime::compareTo).orElseThrow();
        long minutes = Duration.between(horaires.get().getHeureDebut(), entree).toMinutes()
                - (regime.get().toleranceRetardMinutes() == null ? 0 : regime.get().toleranceRetardMinutes());
        return BigDecimal.valueOf(Math.max(minutes, 0));
    }

    private SiteDistance trouverSiteAutorise(Employe employe, LocalDate date, BigDecimal lat, BigDecimal lon) {
        if (lat == null || lon == null) {
            return null;
        }
        List<SiteTravail> sites = employeSiteRepo.findByEmployeIdAndDateDebutLessThanEqual(employe.getId(), date)
                .stream().filter(es -> es.getDateFin() == null || !es.getDateFin().isBefore(date))
                .map(EmployeSite::getSite).filter(s -> Boolean.TRUE.equals(s.getActif())).toList();
        return sites.stream().map(s -> new SiteDistance(s, distance(lat.doubleValue(), lon.doubleValue(),
                        s.getLatitude().doubleValue(), s.getLongitude().doubleValue()),
                        s.getRayonMetres() == null ? (int) rayonDefautMetres : s.getRayonMetres()))
                .min(Comparator.comparingDouble(SiteDistance::distanceMetres)).orElse(null);
    }

    private AppareilEmploye trouverOuEnregistrerAppareil(Employe employe, PointageMobileRequest demande) {
        String hash = hacher(demande.identifiantAppareil());
        AppareilEmploye appareil = appareilRepo.findByIdentifiantHash(hash).orElse(null);
        if (appareil != null && !appareil.getEmploye().getId().equals(employe.getId())) {
            throw new RegleMetierException("Cet appareil est déjà associé à un autre compte");
        }
        if (appareil == null) {
            appareil = new AppareilEmploye();
            appareil.setEmploye(employe);
            appareil.setIdentifiantHash(hash);
            appareil.setNomAppareil(demande.nomAppareil());
            appareil.setPlateforme(demande.plateforme());
            appareil.setStatut(AppareilEmploye.Statut.EN_ATTENTE);
            appareil.setDateEnregistrement(LocalDateTime.now());
            appareil = appareilRepo.save(appareil);
        }
        return appareil;
    }

    private Pointage enregistrerEvenement(Employe employe, AppareilEmploye appareil, SiteDistance site,
                                           BigDecimal precision, LocalDateTime maintenant, boolean aVerifier,
                                           Pointage.Mode mode) {
        LocalDate date = maintenant.toLocalDate();
        List<Pointage> pointages = pointageRepo.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                employe.getId(), date, date);
        Pointage pointage = pointages.stream().filter(p -> p.getHeureSortie() == null)
                .max(Comparator.comparing(Pointage::getHeureEntree)).orElse(null);
        if (pointage == null) {
            pointage = new Pointage();
            pointage.setEmploye(employe);
            pointage.setDatePointage(date);
            pointage.setHeureEntree(maintenant.toLocalTime());
            pointage.setSource(mode == Pointage.Mode.MANUEL ? Pointage.Source.MANUEL : Pointage.Source.BORNE);
            pointage.setStatut(aVerifier ? Pointage.Statut.ANOMALIE : Pointage.Statut.SAISI);
        } else {
            if (!maintenant.toLocalTime().isAfter(pointage.getHeureEntree())) {
                throw new RegleMetierException("L'heure de sortie doit être après l'entrée");
            }
            pointage.setHeureSortie(maintenant.toLocalTime());
            pointage.setSource(mode == Pointage.Mode.MANUEL ? Pointage.Source.MANUEL : Pointage.Source.BORNE);
            pointage.setStatut(aVerifier ? Pointage.Statut.ANOMALIE : Pointage.Statut.SAISI);
        }
        pointage.setMode(mode);
        pointage.setSite(site == null ? null : site.site());
        pointage.setDistanceM(site == null ? null : BigDecimal.valueOf(site.distanceMetres()).setScale(2, RoundingMode.HALF_UP));
        pointage.setPrecisionM(precision);
        pointage.setAppareil(appareil);
        pointage.setAVerifier(aVerifier);
        return pointageRepo.save(pointage);
    }

    private LocalDateTime dernierEvenement(Long employeId, LocalDate date) {
        return pointageRepo.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(employeId, date, date)
                .stream().map(p -> LocalDateTime.of(date, p.getHeureSortie() == null ? p.getHeureEntree() : p.getHeureSortie()))
                .max(LocalDateTime::compareTo).orElse(null);
    }

    private Employe employeCourant() {
        Long userId = utilisateurCourant.getId();
        Utilisateur user = userId == null ? null : utilisateurRepo.findById(userId).orElse(null);
        if (user == null || user.getIdEmploye() == null) {
            throw new RegleMetierException("Aucun dossier employé n'est associé à ce compte");
        }
        return employeRepo.findById(user.getIdEmploye())
                .orElseThrow(() -> new RegleMetierException("Dossier employé introuvable"));
    }

    private Utilisateur utilisateurConnecte() {
        Long id = utilisateurCourant.getId();
        return id == null ? null : utilisateurRepo.findById(id).orElse(null);
    }

    private void verifierEmployeEtRegime(Employe employe, LocalDate date) {
        if (employe.getStatut() != StatutEmploye.ACTIF) {
            throw new RegleMetierException("Seuls les employés actifs peuvent pointer");
        }
        if (regimePort.regimeActif(employe.getId(), date).isEmpty()) {
            throw new RegleMetierException("Aucun régime de travail n'est affecté à cet employé");
        }
    }

    private void verifierMoisOuvert(LocalDate date) {
        if (clotureRepo.findByAnneeAndMois(date.getYear(), date.getMonthValue())
                .filter(c -> c.getStatut() == ClotureTemps.Statut.CLOTURE).isPresent()) {
            throw new RegleMetierException("Le mois est clôturé et ne peut plus être modifié");
        }
    }

    private void enregistrerAnomalie(Employe employe, Pointage pointage, LocalDate date,
                                     AnomaliePointage.TypeAnomalie type, String commentaire) {
        AnomaliePointage anomalie = new AnomaliePointage();
        anomalie.setEmploye(employe);
        anomalie.setPointage(pointage);
        anomalie.setDate(date);
        anomalie.setType(type);
        anomalie.setStatut(AnomaliePointage.Statut.OUVERTE);
        anomalie.setDateDetection(LocalDateTime.now());
        anomalie.setCommentaire(commentaire);
        anomalieRepo.save(anomalie);
    }

    private String hacher(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de sécuriser l'identifiant de l'appareil", e);
        }
    }

    private double distance(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return TERRE_RAYON_METRES * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private record SiteDistance(SiteTravail site, double distanceMetres, int rayonMetres) {
    }

    public record Recapitulatif(Long employeId, YearMonth periode, BigDecimal heuresTravaillees,
                                BigDecimal minutesRetard, BigDecimal heuresSupplementaires) {
    }
}
