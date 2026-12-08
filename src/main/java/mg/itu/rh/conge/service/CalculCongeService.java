package mg.itu.rh.conge.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.conge.model.MouvementSolde;
import mg.itu.rh.conge.model.SoldeConge;
import mg.itu.rh.conge.model.DemandeConge;
import mg.itu.rh.conge.repository.SoldeCongeRepository;
import mg.itu.rh.conge.repository.MouvementSoldeRepository;
import mg.itu.rh.conge.repository.DroitCongeRepository;
import mg.itu.rh.conge.repository.DemandeCongeRepository;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutContrat;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.temps.repository.PointageRepository;
import org.springframework.beans.factory.annotation.Value;
import mg.itu.rh.conge.port.AbsencePort;
import mg.itu.rh.temps.port.RegimeTravailPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CalculCongeService {

    private final SoldeCongeRepository soldeCongeRepo;
    private final MouvementSoldeRepository mouvementRepo;
    private final AbsencePort absencePort;
    private final RegimeTravailPort regimeTravailPort;
    private final EmployeRepository employeRepo;
    private final ContratRepository contratRepo;
    private final DroitCongeRepository droitRepo;
    private final DemandeCongeRepository demandeRepo;
    private final PointageRepository pointageRepo;
    private final JournalService journal;

    @Value("${SEUIL_JOURS_MOIS_ACQUISITION:15}")
    private int seuilJoursMois;

    @Value("${SOLDE_CONGE_MAX_JOURS:90}")
    private int soldeMaxJours;

    /**
     * Calcule le nombre de jours d'une demande de congé
     * Exclut les jours non travaillés du régime et les jours fériés
     */
    public BigDecimal calculerNombreJours(Long idEmploye, LocalDate debut, LocalDate fin, boolean demiDebut, boolean demiFin) {
        BigDecimal jours = BigDecimal.ZERO;
        LocalDate current = debut;

        while (!current.isAfter(fin)) {
            // Vérifier si c'est un jour travaillé
            if (regimeTravailPort.estJourTravaille(idEmploye, current)) {
                // Vérifier s'il n'y a pas déjà une absence
                if (!absencePort.estAbsent(idEmploye, current)) {
                    if (current.equals(debut) && current.equals(fin) && demiDebut && demiFin) {
                        jours = jours.add(BigDecimal.ONE);
                    } else if (current.equals(debut) && demiDebut) {
                        jours = jours.add(BigDecimal.valueOf(0.5));
                    } else if (current.equals(fin) && demiFin) {
                        jours = jours.add(BigDecimal.valueOf(0.5));
                    } else {
                        jours = jours.add(BigDecimal.ONE);
                    }
                }
            }
            current = current.plusDays(1);
        }

        return jours;
    }

    /**
     * Retourne le solde disponible pour un type de congé
     * Solde = acquis + reports - pris - en attente
     */
    public BigDecimal soldeDisponible(Long idEmploye, Long idTypeConge, Integer annee) {
        return soldeCongeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(idEmploye, idTypeConge, annee)
                .map(SoldeConge::getSoldeActuel)
                .orElse(BigDecimal.ZERO);
    }

   /**
     * Enregistre un mouvement de solde
     */
    @Transactional
    public void enregistrerMouvement(Long idSolde, MouvementSolde.TypeMouvement type, BigDecimal nombreJours, String commentaire, Long idDemande) {
        if (nombreJours == null || nombreJours.signum() <= 0) {
            throw new IllegalArgumentException("Le nombre de jours doit être positif");
        }
        SoldeConge solde = soldeCongeRepo.findById(idSolde)
                .orElseThrow(() -> new RuntimeException("Solde introuvable"));

        BigDecimal soldeAvant = solde.getSoldeActuel();
        DemandeConge demande = idDemande == null ? null : demandeRepo.findById(idDemande).orElse(null);
        appliquerMouvement(solde, type, nombreJours, commentaire, demande, LocalDate.now());
        journal.enregistrer("SOLDE_CONGE", idSolde, "MOUVEMENT_" + type.name(),
                soldeAvant.toPlainString(), solde.getSoldeActuel().toPlainString(), commentaire);
    }

    /**
     * Acquisition mensuelle des congés (tâche planifiée le 1er du mois)
     */
    @Transactional
    public void acquisitionMensuelle(Integer annee, Integer mois) {
        LocalDate debut = LocalDate.of(annee, mois, 1);
        LocalDate fin = debut.withDayOfMonth(debut.lengthOfMonth());
        for (Employe employe : employeRepo.findByStatut(StatutEmploye.ACTIF)) {
            long joursPointes = pointageRepo.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                    employe.getId(), debut, fin).stream().map(p -> p.getDatePointage()).distinct().count();
            if (joursPointes < seuilJoursMois) {
                continue;
            }
            Contrat contrat = contratRepo.findByEmployeIdOrderByDateDebutDesc(employe.getId()).stream()
                    .filter(c -> c.getStatut() == StatutContrat.SIGNE && c.getDateDebut() != null
                            && !c.getDateDebut().isAfter(fin))
                    .findFirst().orElse(null);
            if (contrat == null) {
                continue;
            }
            for (var droit : droitRepo.findByTypeContratId(contrat.getTypeContrat().getId())) {
                var opt = soldeCongeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(
                        employe.getId(), droit.getTypeConge().getId(), annee);
                SoldeConge solde = opt.orElseGet(() -> creerSolde(employe, droit.getTypeConge(), annee));
                boolean dejaCredite = mouvementRepo.findBySoldeIdAndDateMouvementBetween(
                                solde.getId(), debut, fin).stream()
                        .anyMatch(m -> m.getTypeMouvement() == MouvementSolde.TypeMouvement.ACQUISITION);
                if (dejaCredite) {
                    continue;
                }
                BigDecimal jours = droit.getJoursPerPeriode();
                if (employe.getDateEmbauche() != null && employe.getDateEmbauche().isAfter(debut)
                        && !employe.getDateEmbauche().isAfter(fin)) {
                    long joursEmploi = java.time.temporal.ChronoUnit.DAYS.between(employe.getDateEmbauche(), fin) + 1;
                    jours = jours.multiply(BigDecimal.valueOf(joursEmploi))
                            .divide(BigDecimal.valueOf(fin.lengthOfMonth()), 2, java.math.RoundingMode.HALF_UP);
                }
                appliquerMouvement(solde, MouvementSolde.TypeMouvement.ACQUISITION,
                        jours, "Acquisition mensuelle " + annee + "-" + mois, null, fin);
            }
        }
    }

    /**
     * Report annuel des congés (1er janvier)
     */
    @Transactional
    public void reportAnnuel(Integer annee) {
        if (annee < 2) {
            return;
        }
        LocalDate dateReport = LocalDate.of(annee, 1, 1);
        for (SoldeConge precedent : soldeCongeRepo.findByAnnee(annee - 1)) {
            if (soldeCongeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(precedent.getEmploye().getId(),
                    precedent.getTypeConge().getId(), annee).isPresent()) {
                continue;
            }
            BigDecimal report = precedent.getSoldeActuel().min(
                    BigDecimal.valueOf(Math.max(precedent.getReportMaxJours() == null ? 0 : precedent.getReportMaxJours(), 0)));
            SoldeConge nouveau = creerSolde(precedent.getEmploye(), precedent.getTypeConge(), annee);
            if (report.signum() > 0) {
                appliquerMouvement(nouveau, MouvementSolde.TypeMouvement.REPORT,
                        report, "Report du solde " + (annee - 1), null, dateReport);
            }
        }
    }

    /**
     * Expiration des reports non pris
     */
    @Transactional
    public void expirationReports() {
        for (SoldeConge solde : soldeCongeRepo.findByReportExpireLeLessThanEqualAndSoldeActuelGreaterThan(
                LocalDate.now(), BigDecimal.ZERO)) {
            LocalDate debutAnnee = LocalDate.of(solde.getAnnee(), 1, 1);
            boolean dejaExpire = mouvementRepo.findBySoldeIdAndDateMouvementBetween(
                            solde.getId(), debutAnnee, LocalDate.now()).stream()
                    .anyMatch(m -> m.getTypeMouvement() == MouvementSolde.TypeMouvement.EXPIRATION);
            if (dejaExpire) {
                continue;
            }
            BigDecimal expiration = solde.getSoldeActuel().min(
                    BigDecimal.valueOf(Math.max(solde.getReportMaxJours() == null ? 0 : solde.getReportMaxJours(), 0)));
            if (expiration.signum() > 0) {
                appliquerMouvement(solde, MouvementSolde.TypeMouvement.EXPIRATION,
                        expiration, "Expiration du report", null, LocalDate.now());
            }
        }
    }

    private SoldeConge creerSolde(Employe employe, mg.itu.rh.conge.model.TypeConge type, int annee) {
        SoldeConge solde = new SoldeConge();
        solde.setEmploye(employe);
        solde.setTypeConge(type);
        solde.setAnnee(annee);
        solde.setSoldeInitial(BigDecimal.ZERO);
        solde.setSoldeActuel(BigDecimal.ZERO);
        solde.setReportMaxJours(0);
        return soldeCongeRepo.save(solde);
    }

    private void appliquerMouvement(SoldeConge solde, MouvementSolde.TypeMouvement type,
                                    BigDecimal jours, String commentaire, DemandeConge demande, LocalDate date) {
        if (jours == null || jours.signum() <= 0) {
            throw new IllegalArgumentException("Le nombre de jours doit être positif");
        }
        BigDecimal avant = solde.getSoldeActuel();
        boolean credit = type == MouvementSolde.TypeMouvement.ACQUISITION
                || type == MouvementSolde.TypeMouvement.REPORT
                || type == MouvementSolde.TypeMouvement.ANNULATION;
        BigDecimal apres = credit ? avant.add(jours) : avant.subtract(jours);
        if (apres.signum() < 0) {
            throw new IllegalArgumentException("Le solde de congés ne peut pas devenir négatif");
        }
        if (apres.compareTo(BigDecimal.valueOf(soldeMaxJours)) > 0) {
            throw new IllegalArgumentException("Le solde de congés ne peut pas dépasser " + soldeMaxJours + " jours");
        }
        solde.setSoldeActuel(apres);
        soldeCongeRepo.save(solde);
        MouvementSolde mouvement = new MouvementSolde();
        mouvement.setSolde(solde);
        mouvement.setTypeMouvement(type);
        mouvement.setNombreJours(jours);
        mouvement.setSoldeAvant(avant);
        mouvement.setSoldeApres(apres);
        mouvement.setDateMouvement(date);
        mouvement.setDemandeConge(demande);
        mouvement.setCommentaire(commentaire);
        mouvement.setCreatedAt(java.time.Instant.now());
        mouvementRepo.save(mouvement);
        journal.enregistrer("SOLDE_CONGE", solde.getId(), "MOUVEMENT_" + type.name(),
                avant.toPlainString(), apres.toPlainString(), commentaire);
    }

    /**
     * Calcule l'indemnité de congé pour la paie
     * Formule : salaire brut * nombre de jours pris / 30
     */
    public BigDecimal calculerIndemniteConge(Long employeId, Long typeCongeId, Integer annee) {
        SoldeConge solde = soldeCongeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(employeId, typeCongeId, annee)
                .orElseThrow(() -> new RuntimeException("Solde introuvable"));
        
        // Calculer le salaire brut actuel (à partir du contrat actif)
        Contrat contrat = contratRepo.findByEmployeIdOrderByDateDebutDesc(employeId).stream()
                .filter(c -> c.getStatut() == StatutContrat.SIGNE && c.getDateDebut() != null
                        && !c.getDateDebut().isAfter(LocalDate.now()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Aucun contrat actif trouvé"));
        
        BigDecimal salaireBrut = contrat.getSalaireBase();
        if (salaireBrut == null || salaireBrut.signum() <= 0) {
            throw new RuntimeException("Le salaire de base n'est pas défini");
        }
        
        // Jours pris = solde initial - solde actuel
        BigDecimal joursPris = solde.getSoldeInitial().subtract(solde.getSoldeActuel());
        
        // Indemnité = salaire brut * jours pris / 30
        return salaireBrut.multiply(joursPris).divide(BigDecimal.valueOf(30), 2, java.math.RoundingMode.HALF_UP);
    }
}
