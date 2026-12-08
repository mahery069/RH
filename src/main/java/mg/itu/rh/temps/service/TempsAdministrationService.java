package mg.itu.rh.temps.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.temps.model.EmployeRegime;
import mg.itu.rh.temps.model.EmployeSite;
import mg.itu.rh.temps.model.JourFerie;
import mg.itu.rh.temps.model.PlanningException;
import mg.itu.rh.temps.model.RegimeJour;
import mg.itu.rh.temps.model.RegimeTravail;
import mg.itu.rh.temps.model.SiteTravail;
import mg.itu.rh.temps.repository.EmployeRegimeRepository;
import mg.itu.rh.temps.repository.EmployeSiteRepository;
import mg.itu.rh.temps.repository.JourFerieRepository;
import mg.itu.rh.temps.repository.PlanningExceptionRepository;
import mg.itu.rh.temps.repository.RegimeJourRepository;
import mg.itu.rh.temps.repository.RegimeTravailRepository;
import mg.itu.rh.temps.repository.SiteTravailRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class TempsAdministrationService {

    private final AccessGuard guard;
    private final SiteTravailRepository siteRepo;
    private final RegimeTravailRepository regimeRepo;
    private final RegimeJourRepository jourRepo;
    private final EmployeSiteRepository employeSiteRepo;
    private final EmployeRegimeRepository employeRegimeRepo;
    private final EmployeRepository employeRepo;
    private final JournalService journal;
    private final JourFerieRepository jourFerieRepo;
    private final PlanningExceptionRepository planningExceptionRepo;

    @Transactional(readOnly = true)
    public List<JourFerie> joursFeries() {
        guard.requireRole("RH", "ADMIN");
        return jourFerieRepo.findAllByOrderByDateAsc();
    }

    @Transactional(readOnly = true)
    public List<PlanningException> exceptionsPlanning() {
        guard.requireRole("RH", "ADMIN");
        return planningExceptionRepo.findAllByOrderByDateAsc();
    }

    public void enregistrerJourFerie(Long id, LocalDate date, String libelle) {
        guard.requireRole("RH", "ADMIN");
        LocalDate aujourdHui = LocalDate.now();
        if (date == null || date.isBefore(aujourdHui) || libelle == null
                || libelle.isBlank() || libelle.trim().length() > 100) {
            throw new RegleMetierException("La date ou le libellé du jour férié est invalide");
        }
        JourFerie jour = id == null ? new JourFerie() : jourFerieRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Jour férié introuvable"));
        if (id != null && jour.getDate().isBefore(aujourdHui)) {
            throw new RegleMetierException("Un jour férié passé ne peut pas être modifié");
        }
        jourFerieRepo.findByDate(date).filter(existant -> !existant.getId().equals(id))
                .ifPresent(existant -> {
                    throw new RegleMetierException("Un jour férié existe déjà à cette date");
                });
        String ancien = id == null ? null : jour.getDate() + " : " + jour.getLibelle();
        jour.setDate(date);
        jour.setLibelle(libelle.trim());
        jour = jourFerieRepo.save(jour);
        journal.enregistrer("JOUR_FERIE", jour.getId(), id == null ? "CREER" : "MODIFIER",
                ancien, date + " : " + libelle.trim(), null);
    }

    public void supprimerJourFerie(Long id) {
        guard.requireRole("RH", "ADMIN");
        JourFerie jour = jourFerieRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Jour férié introuvable"));
        if (jour.getDate().isBefore(LocalDate.now())) {
            throw new RegleMetierException("Un jour férié passé ne peut pas être supprimé");
        }
        jourFerieRepo.delete(jour);
        journal.enregistrer("JOUR_FERIE", id, "SUPPRIMER",
                jour.getDate() + " : " + jour.getLibelle(), null, null);
    }

    public void enregistrerException(Long id, Long employeId, LocalDate date,
                                     PlanningException.TypeException type, LocalTime heureDebut,
                                     LocalTime heureFin, String motif) {
        guard.requireRole("RH", "ADMIN");
        LocalDate aujourdHui = LocalDate.now();
        if (date == null || date.isBefore(aujourdHui) || type == null
                || motif != null && motif.trim().length() > 200
                || type == PlanningException.TypeException.TRAVAIL_SPECIAL
                && (heureDebut == null || heureFin == null || !heureFin.isAfter(heureDebut))) {
            throw new RegleMetierException("Les informations de l'exception de planning sont invalides");
        }
        Employe employe = employeActif(employeId);
        PlanningException exception = id == null ? new PlanningException()
                : planningExceptionRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Exception de planning introuvable"));
        if (id != null && exception.getDate().isBefore(aujourdHui)) {
            throw new RegleMetierException("Une exception de planning passée ne peut pas être modifiée");
        }
        planningExceptionRepo.findByEmployeIdAndDate(employeId, date)
                .filter(existante -> !existante.getId().equals(id))
                .ifPresent(existante -> {
                    throw new RegleMetierException("Une exception existe déjà pour cet employé à cette date");
                });

        String ancien = id == null ? null : exception.getDate() + " : " + exception.getType();
        exception.setEmploye(employe);
        exception.setDate(date);
        exception.setType(type);
        exception.setHeureDebut(type == PlanningException.TypeException.TRAVAIL_SPECIAL ? heureDebut : null);
        exception.setHeureFin(type == PlanningException.TypeException.TRAVAIL_SPECIAL ? heureFin : null);
        exception.setMotif(motif == null || motif.isBlank() ? null : motif.trim());
        exception = planningExceptionRepo.save(exception);
        journal.enregistrer("PLANNING_EXCEPTION", exception.getId(), id == null ? "CREER" : "MODIFIER",
                ancien, date + " : " + type, employe.getMatricule());
    }

    public void supprimerException(Long id) {
        guard.requireRole("RH", "ADMIN");
        PlanningException exception = planningExceptionRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Exception de planning introuvable"));
        if (exception.getDate().isBefore(LocalDate.now())) {
            throw new RegleMetierException("Une exception de planning passée ne peut pas être supprimée");
        }
        planningExceptionRepo.delete(exception);
        journal.enregistrer("PLANNING_EXCEPTION", id, "SUPPRIMER",
                exception.getDate() + " : " + exception.getType(), null,
                exception.getEmploye().getMatricule());
    }

    @Transactional(readOnly = true)
    public List<SiteTravail> sites() {
        guard.requireRole("RH", "ADMIN");
        return siteRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<RegimeTravail> regimes() {
        guard.requireRole("RH", "ADMIN");
        return regimeRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<RegimeTravail> regimesActifs() {
        guard.requireRole("RH", "ADMIN");
        return regimeRepo.findByActifTrue();
    }

    @Transactional(readOnly = true)
    public List<SiteTravail> sitesActifs() {
        guard.requireRole("RH", "ADMIN");
        return siteRepo.findByActifTrue();
    }

    @Transactional(readOnly = true)
    public List<Employe> employesActifs() {
        guard.requireRole("RH", "ADMIN");
        return employeRepo.findByStatut(StatutEmploye.ACTIF);
    }

    @Transactional(readOnly = true)
    public List<RegimeJour> horaires(Long regimeId) {
        guard.requireRole("RH", "ADMIN");
        return jourRepo.findByRegimeId(regimeId).stream()
                .sorted(java.util.Comparator.comparing(RegimeJour::getJourSemaine)).toList();
    }

    @Transactional(readOnly = true)
    public List<EmployeRegime> affectationsRegime() {
        guard.requireRole("RH", "ADMIN");
        return employeRegimeRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<EmployeSite> affectationsSite() {
        guard.requireRole("RH", "ADMIN");
        return employeSiteRepo.findAll();
    }

    public SiteTravail creerSite(String nom, BigDecimal latitude, BigDecimal longitude, Integer rayonMetres) {
        guard.requireRole("RH", "ADMIN");
        validerSite(nom, latitude, longitude, rayonMetres);
        if (siteRepo.findByNomIgnoreCase(nom.trim()).isPresent()) {
            throw new RegleMetierException("Un site porte déjà ce nom");
        }
        SiteTravail site = new SiteTravail();
        site.setNom(nom.trim());
        site.setLatitude(latitude);
        site.setLongitude(longitude);
        site.setRayonMetres(rayonMetres);
        site.setActif(true);
        site = siteRepo.save(site);
        journal.enregistrer("SITE_TRAVAIL", site.getId(), "CREER", null, site.getNom(), null);
        return site;
    }

    public void modifierSite(Long siteId, String nom, BigDecimal latitude,
                             BigDecimal longitude, Integer rayonMetres) {
        guard.requireRole("RH", "ADMIN");
        validerSite(nom, latitude, longitude, rayonMetres);
        SiteTravail site = siteRepo.findById(siteId)
                .orElseThrow(() -> new RegleMetierException("Site introuvable"));
        siteRepo.findByNomIgnoreCase(nom.trim())
                .filter(existant -> !existant.getId().equals(siteId))
                .ifPresent(existant -> {
                    throw new RegleMetierException("Un site porte déjà ce nom");
                });
        if (employeSiteRepo.existsBySiteIdAndDateDebutBefore(siteId, LocalDate.now().plusDays(1))) {
            throw new RegleMetierException("Un site déjà utilisé ne peut pas être modifié ; créez un nouveau site pour préserver l'historique");
        }
        String ancien = site.getNom() + " / " + site.getLatitude() + " / "
                + site.getLongitude() + " / " + site.getRayonMetres();
        site.setNom(nom.trim());
        site.setLatitude(latitude);
        site.setLongitude(longitude);
        site.setRayonMetres(rayonMetres);
        siteRepo.save(site);
        journal.enregistrer("SITE_TRAVAIL", siteId, "MODIFIER", ancien,
                site.getNom() + " / " + latitude + " / " + longitude + " / " + rayonMetres, null);
    }

    public void changerStatutSite(Long siteId, boolean actif) {
        guard.requireRole("RH", "ADMIN");
        SiteTravail site = siteRepo.findById(siteId)
                .orElseThrow(() -> new RegleMetierException("Site introuvable"));
        site.setActif(actif);
        siteRepo.save(site);
        journal.enregistrer("SITE_TRAVAIL", siteId, "CHANGER_STATUT",
                Boolean.toString(!actif), Boolean.toString(actif), null);
    }

    public RegimeTravail creerRegime(String code, String libelle, BigDecimal heuresParJour,
                                     BigDecimal heuresParSemaine, Integer toleranceRetardMinutes,
                                     List<Integer> jours, LocalTime heureDebut,
                                     LocalTime heureFin, Integer pauseMinutes) {
        guard.requireRole("RH", "ADMIN");
        validerRegime(code, libelle, heuresParJour, heuresParSemaine, toleranceRetardMinutes,
                jours, heureDebut, heureFin, pauseMinutes);
        String codeNormalise = code.trim().toUpperCase(java.util.Locale.ROOT);
        if (regimeRepo.findByCode(codeNormalise).isPresent()) {
            throw new RegleMetierException("Ce code de régime existe déjà");
        }

        RegimeTravail regime = new RegimeTravail();
        regime.setCode(codeNormalise);
        regime.setLibelle(libelle.trim());
        regime.setHeuresParJour(heuresParJour);
        regime.setHeuresParSemaine(heuresParSemaine);
        regime.setToleranceRetardMinutes(toleranceRetardMinutes);
        regime.setActif(true);
        regime = regimeRepo.save(regime);
        for (Integer jour : new HashSet<>(jours)) {
            RegimeJour horaire = new RegimeJour();
            horaire.setRegime(regime);
            horaire.setJourSemaine(jour);
            horaire.setHeureDebut(heureDebut);
            horaire.setHeureFin(heureFin);
            horaire.setPauseMinutes(pauseMinutes);
            jourRepo.save(horaire);
        }
        journal.enregistrer("REGIME_TRAVAIL", regime.getId(), "CREER", null, codeNormalise, libelle.trim());
        return regime;
    }

    public void modifierRegime(Long regimeId, String code, String libelle, BigDecimal heuresParJour,
                               BigDecimal heuresParSemaine, Integer toleranceRetardMinutes,
                               List<Integer> jours, LocalTime heureDebut,
                               LocalTime heureFin, Integer pauseMinutes) {
        guard.requireRole("RH", "ADMIN");
        validerRegime(code, libelle, heuresParJour, heuresParSemaine, toleranceRetardMinutes,
                jours, heureDebut, heureFin, pauseMinutes);
        RegimeTravail regime = regimeRepo.findById(regimeId)
                .orElseThrow(() -> new RegleMetierException("Régime introuvable"));
        String codeNormalise = code.trim().toUpperCase(java.util.Locale.ROOT);
        regimeRepo.findByCode(codeNormalise).filter(existant -> !existant.getId().equals(regimeId))
                .ifPresent(existant -> {
                    throw new RegleMetierException("Ce code de régime existe déjà");
                });
        if (employeRegimeRepo.existsByRegimeIdAndDateDebutBefore(regimeId, LocalDate.now().plusDays(1))) {
            throw new RegleMetierException("Un régime déjà utilisé ne peut pas être modifié ; créez un nouveau régime pour préserver l'historique");
        }
        String ancien = regime.getCode() + " / " + regime.getLibelle() + " / "
                + regime.getHeuresParJour() + " h/jour / " + regime.getHeuresParSemaine() + " h/semaine";
        regime.setCode(codeNormalise);
        regime.setLibelle(libelle.trim());
        regime.setHeuresParJour(heuresParJour);
        regime.setHeuresParSemaine(heuresParSemaine);
        regime.setToleranceRetardMinutes(toleranceRetardMinutes);
        regimeRepo.save(regime);
        jourRepo.deleteAll(jourRepo.findByRegimeId(regimeId));
        for (Integer jour : new HashSet<>(jours)) {
            RegimeJour horaire = new RegimeJour();
            horaire.setRegime(regime);
            horaire.setJourSemaine(jour);
            horaire.setHeureDebut(heureDebut);
            horaire.setHeureFin(heureFin);
            horaire.setPauseMinutes(pauseMinutes);
            jourRepo.save(horaire);
        }
        journal.enregistrer("REGIME_TRAVAIL", regimeId, "MODIFIER", ancien,
                codeNormalise + " / " + libelle.trim() + " / " + heuresParJour
                        + " h/jour / " + heuresParSemaine + " h/semaine", null);
    }

    public void changerStatutRegime(Long regimeId, boolean actif) {
        guard.requireRole("RH", "ADMIN");
        RegimeTravail regime = regimeRepo.findById(regimeId)
                .orElseThrow(() -> new RegleMetierException("Régime introuvable"));
        regime.setActif(actif);
        regimeRepo.save(regime);
        journal.enregistrer("REGIME_TRAVAIL", regimeId, "CHANGER_STATUT",
                Boolean.toString(!actif), Boolean.toString(actif), null);
    }

    public void affecterRegime(Long employeId, Long regimeId, LocalDate dateDebut) {
        guard.requireRole("RH", "ADMIN");
        if (dateDebut == null || dateDebut.isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date de début d'affectation ne peut pas être passée");
        }
        Employe employe = employeActif(employeId);
        RegimeTravail regime = regimeRepo.findById(regimeId)
                .filter(r -> Boolean.TRUE.equals(r.getActif()))
                .orElseThrow(() -> new RegleMetierException("Régime actif introuvable"));
        List<EmployeRegime> affectations = employeRegimeRepo.findByEmployeIdOrderByDateDebutDesc(employeId);
        fermerAffectationPrecedente(affectations, dateDebut,
                EmployeRegime::getDateDebut, EmployeRegime::getDateFin,
                (affectation, fin) -> affectation.setDateFin(fin));
        EmployeRegime affectation = new EmployeRegime();
        affectation.setEmploye(employe);
        affectation.setRegime(regime);
        affectation.setDateDebut(dateDebut);
        employeRegimeRepo.save(affectation);
        journal.enregistrer("EMPLOYE_REGIME", affectation.getId(), "AFFECTER", null,
                regime.getCode(), employe.getMatricule() + " à partir du " + dateDebut);
    }

    public void affecterSite(Long employeId, Long siteId, LocalDate dateDebut) {
        guard.requireRole("RH", "ADMIN");
        if (dateDebut == null || dateDebut.isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date de début d'affectation ne peut pas être passée");
        }
        Employe employe = employeActif(employeId);
        SiteTravail site = siteRepo.findById(siteId)
                .filter(s -> Boolean.TRUE.equals(s.getActif()))
                .orElseThrow(() -> new RegleMetierException("Site actif introuvable"));
        List<EmployeSite> affectations = employeSiteRepo.findByEmployeIdOrderByDateDebutDesc(employeId);
        fermerAffectationPrecedente(affectations, dateDebut,
                EmployeSite::getDateDebut, EmployeSite::getDateFin,
                (affectation, fin) -> affectation.setDateFin(fin));
        EmployeSite affectation = new EmployeSite();
        affectation.setEmploye(employe);
        affectation.setSite(site);
        affectation.setDateDebut(dateDebut);
        employeSiteRepo.save(affectation);
        journal.enregistrer("EMPLOYE_SITE", affectation.getId(), "AFFECTER", null,
                site.getNom(), employe.getMatricule() + " à partir du " + dateDebut);
    }

    private Employe employeActif(Long employeId) {
        return employeRepo.findById(employeId)
                .filter(e -> e.getStatut() == StatutEmploye.ACTIF)
                .orElseThrow(() -> new RegleMetierException("Employé actif introuvable"));
    }

    private void validerSite(String nom, BigDecimal latitude, BigDecimal longitude, Integer rayonMetres) {
        if (nom == null || nom.isBlank() || nom.trim().length() > 100
                || latitude == null || latitude.compareTo(BigDecimal.valueOf(-90)) < 0
                || latitude.compareTo(BigDecimal.valueOf(90)) > 0
                || longitude == null || longitude.compareTo(BigDecimal.valueOf(-180)) < 0
                || longitude.compareTo(BigDecimal.valueOf(180)) > 0
                || rayonMetres == null || rayonMetres < 10 || rayonMetres > 50_000) {
            throw new RegleMetierException("Les informations du site sont invalides");
        }
    }

    private <T> void fermerAffectationPrecedente(List<T> affectations, LocalDate dateDebut,
                                                  java.util.function.Function<T, LocalDate> debut,
                                                  java.util.function.Function<T, LocalDate> fin,
                                                  java.util.function.BiConsumer<T, LocalDate> setFin) {
        for (T affectation : affectations) {
            LocalDate dateFin = fin.apply(affectation);
            if (!debut.apply(affectation).isBefore(dateDebut)
                    && (dateFin == null || !dateFin.isBefore(dateDebut))) {
                throw new RegleMetierException("Une affectation ultérieure existe déjà pour cet employé");
            }
            if (debut.apply(affectation).isBefore(dateDebut)
                    && (dateFin == null || !dateFin.isBefore(dateDebut))) {
                setFin.accept(affectation, dateDebut.minusDays(1));
            }
        }
    }

    private void validerRegime(String code, String libelle, BigDecimal heuresParJour,
                               BigDecimal heuresParSemaine, Integer tolerance, List<Integer> jours,
                               LocalTime heureDebut, LocalTime heureFin, Integer pauseMinutes) {
        if (code == null || code.isBlank() || code.trim().length() > 50
                || libelle == null || libelle.isBlank() || libelle.trim().length() > 100
                || heuresParJour == null || heuresParJour.signum() <= 0
                || heuresParJour.compareTo(BigDecimal.valueOf(24)) > 0
                || heuresParSemaine == null || heuresParSemaine.signum() <= 0
                || heuresParSemaine.compareTo(BigDecimal.valueOf(168)) > 0
                || tolerance == null || tolerance < 0 || tolerance > 180
                || jours == null || jours.isEmpty() || jours.stream().anyMatch(j -> j == null || j < 1 || j > 7)
                || heureDebut == null || heureFin == null || !heureFin.isAfter(heureDebut)
                || pauseMinutes == null || pauseMinutes < 0
                || Duration.between(heureDebut, heureFin).toMinutes() < pauseMinutes) {
            throw new RegleMetierException("Les informations du régime sont invalides");
        }
        if (new HashSet<>(jours).size() != jours.size()) {
            throw new RegleMetierException("Un même jour ne peut apparaître qu'une fois dans le régime");
        }
        long dureeNetteMinutes = Duration.between(heureDebut, heureFin).toMinutes() - pauseMinutes;
        BigDecimal dureeNette = BigDecimal.valueOf(dureeNetteMinutes)
                .divide(BigDecimal.valueOf(60), 2, java.math.RoundingMode.HALF_UP);
        BigDecimal dureeSemaine = dureeNette.multiply(BigDecimal.valueOf(jours.size()));
        if (dureeNette.compareTo(heuresParJour) != 0
                || dureeSemaine.compareTo(heuresParSemaine) != 0) {
            throw new RegleMetierException("Les horaires quotidiens et hebdomadaires ne correspondent pas aux durées déclarées");
        }
    }
}
