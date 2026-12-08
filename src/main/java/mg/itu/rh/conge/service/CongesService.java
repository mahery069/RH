package mg.itu.rh.conge.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.dto.SimulationConge;
import mg.itu.rh.conge.model.*;
import mg.itu.rh.conge.port.AbsencePort;
import mg.itu.rh.conge.repository.*;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.dossier.service.HistoriqueEmployeService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.temps.port.RegimeTravailPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional
public class CongesService {

    private static final List<DemandeConge.Statut> STATUTS_EN_ATTENTE =
            List.of(DemandeConge.Statut.SOUMISE, DemandeConge.Statut.VALIDEE_MANAGER);

    private final DemandeCongeRepository demandeRepo;
    private final TypeCongeRepository typeRepo;
    private final SoldeCongeRepository soldeRepo;
    private final AbsenceRepository absenceRepo;
    private final ValidationCongeRepository validationRepo;
    private final PeriodeBlocageCongeRepository blocageRepo;
    private final EmployeRepository employeRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final UtilisateurCourant utilisateurCourant;
    private final AccessGuard guard;
    private final CalculCongeService calculService;
    private final AbsencePort absencePort;
    private final RegimeTravailPort regimePort;
    private final JournalService journal;
    private final NotificationService notifications;
    private final HistoriqueEmployeService historiqueEmployeService;
    private final RemplacantService remplacantService;

    @Value("${SEUIL_AUTO_APPROBATION_JOURS:2}")
    private BigDecimal seuilAutoApprobation;

    @Value("${PREAVIS_MINIMUM_CONGE_JOURS:2}")
    private int preavisMinimum;

    @Value("${AUTO_APPROBATION_CONGE:true}")
    private boolean autoApprobationActive;

    @Value("${AUTO_APPROBATION_ANCIENNETE_MOIS:3}")
    private int ancienneteAutoApprobationMois;

    @Value("${AUTO_APPROBATION_MAX_PAR_AN:6}")
    private int maxAutoApprobationsAn;

    @Value("${AUTO_APPROBATION_VETO_HEURES:24}")
    private int delaiVetoHeures;

    @Value("${TAUX_PRESENCE_MIN_EQUIPE:60}")
    private int tauxPresenceMinEquipe;

    public SimulationConge simuler(Long typeId, LocalDate debut, LocalDate fin,
                                   boolean demiDebut, boolean demiFin, Long employeId) {
        Employe employe = employeId == null ? employeCourant() : employeAutorise(employeId);
        TypeConge type = getType(typeId);
        BigDecimal jours = calculerJours(employe.getId(), debut, fin, demiDebut, demiFin);
        BigDecimal avant = soldeDisponible(employe.getId(), type, debut.getYear());
        boolean chevauchement = chevauchement(employe.getId(), debut, fin);
        Long managerId = managerEquipePour(employe);
        int tauxPresence = tauxPresenceEquipe(managerId, debut, fin);
        List<String> motifs = new ArrayList<>();
        if (chevauchement) {
            motifs.add("La période chevauche une absence ou une demande en cours");
        }
        if (Boolean.TRUE.equals(type.getDeduitSolde()) && avant.compareTo(jours) < 0) {
            motifs.add("Le solde disponible est insuffisant");
        }
        if (blocageRepo.findByActifTrueAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(fin, debut).size() > 0) {
            motifs.add("La période comprend un blocage de congés");
        }
        if (tauxPresence < this.tauxPresenceMinEquipe) {
            motifs.add("La présence de l'équipe est inférieure au seuil requis");
        }
        boolean autoApprobation = autoApprobationActive && estEligibleAuto(employe, type, debut, fin,
                jours, avant, chevauchement, tauxPresence, null);
        if (Boolean.TRUE.equals(type.getAutoApprobation()) && !autoApprobation) {
            motifs.add("Les conditions d'approbation automatique ne sont pas toutes réunies");
        }
        BigDecimal apres = Boolean.TRUE.equals(type.getDeduitSolde()) ? avant.subtract(jours) : avant;
        return new SimulationConge(jours, avant, apres, chevauchement, tauxPresence,
                autoApprobation ? "AUTO" : "MANAGER_RH", List.copyOf(motifs));
    }

    public DemandeConge soumettre(Long typeId, LocalDate debut, LocalDate fin,
                                  boolean demiDebut, boolean demiFin, String motif, Long remplacantId,
                                  boolean soumissionDirecteRh) {
        guard.requireRole("EMPLOYE", "MANAGER");
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif de la demande est obligatoire");
        }
        Employe employe = employeCourant();
        TypeConge type = getType(typeId);
        SimulationConge simulation = simuler(typeId, debut, fin, demiDebut, demiFin, employe.getId());
        if (simulation.nbJours().signum() <= 0) {
            throw new RegleMetierException("La période ne contient aucun jour ouvré à demander");
        }
        if (simulation.chevauchement()) {
            throw new RegleMetierException("La demande chevauche une absence ou une autre demande en cours");
        }
        if (simulation.motifs().contains("Le solde disponible est insuffisant")) {
            throw new RegleMetierException("Le solde de congés disponible est insuffisant");
        }
        if (simulation.motifs().stream().anyMatch(m -> m.contains("blocage"))) {
            throw new RegleMetierException("La période demandée est bloquée");
        }
        if (!debut.isAfter(LocalDate.now().plusDays(preavisMinimum - 1L))) {
            throw new RegleMetierException("Le délai de préavis minimal n'est pas respecté");
        }

        // Vérifier la disponibilité du remplaçant si fourni
        Employe remplacant = null;
        if (remplacantId != null) {
            if (!remplacantService.estDisponiblePourRemplacement(remplacantId, debut, fin)) {
                throw new RegleMetierException("Le remplaçant sélectionné n'est pas disponible sur cette période");
            }
            if (remplacantId.equals(employe.getId())) {
                throw new RegleMetierException("Un employé ne peut pas être son propre remplaçant");
            }
            remplacant = employeRepo.findById(remplacantId)
                    .orElseThrow(() -> new RegleMetierException("Remplaçant introuvable"));
        }

        // Vérification FIFO: priorité aux demandes plus anciennes pour la même période
        List<DemandeConge> demandesConcurrentes = demandeRepo.findByDateDebutBetweenAndStatutIn(
                debut, fin, STATUTS_EN_ATTENTE).stream()
                .filter(d -> !d.getEmploye().getId().equals(employe.getId()))
                .sorted(java.util.Comparator.comparing(DemandeConge::getDateCreation))
                .toList();
        
        if (!demandesConcurrentes.isEmpty()) {
            // Transmission à la RH avec motif FIFO
            soumissionDirecteRh = true;
            String fifoMotif = "Demandes concurrentes plus anciennes en attente: " +
                    demandesConcurrentes.stream()
                            .map(d -> d.getEmploye().getNom() + " " + d.getEmploye().getPrenom() + " (" + d.getDateCreation() + ")")
                            .reduce((a, b) -> a + ", " + b)
                            .orElse("");
            if (simulation.motifs().isEmpty()) {
                simulation = new SimulationConge(simulation.nbJours(), simulation.soldeAvant(),
                        simulation.soldeApres(), simulation.chevauchement(), simulation.tauxPresenceMinEquipe(),
                        "RH", List.of(fifoMotif));
            } else {
                List<String> nouveauxMotifs = new ArrayList<>(simulation.motifs());
                nouveauxMotifs.add(fifoMotif);
                simulation = new SimulationConge(simulation.nbJours(), simulation.soldeAvant(),
                        simulation.soldeApres(), simulation.chevauchement(), simulation.tauxPresenceMinEquipe(),
                        "RH", nouveauxMotifs);
            }
        }

        DemandeConge demande = new DemandeConge();
        demande.setEmploye(employe);
        demande.setTypeConge(type);
        demande.setDateDebut(debut);
        demande.setDateFin(fin);
        demande.setDemiDebut(demiDebut);
        demande.setDemiFin(demiFin);
        demande.setNbJours(simulation.nbJours());
        demande.setMotif(motif.trim());
        demande.setMotifsAuto(String.join("; ", simulation.motifs()));
        demande.setDateCreation(LocalDate.now());
        demande.setRemplacant(remplacant);
        
        // Auto-approbation: solde suffisant + remplaçant disponible
        boolean autoApprobation = autoApprobationActive && estEligibleAuto(employe, type, debut, fin,
                simulation.nbJours(), simulation.soldeAvant(), simulation.chevauchement(),
                simulation.tauxPresenceMinEquipe(), remplacant);
        
        if (autoApprobation) {
            demande.setStatut(DemandeConge.Statut.APPROUVEE);
        } else if (soumissionDirecteRh) {
            // Soumission directe à la RH, bypass manager
            demande.setStatut(DemandeConge.Statut.SOUMISE);
        } else {
            // Circuit normal via manager
            demande.setStatut(DemandeConge.Statut.SOUMISE);
        }
        
        demande = demandeRepo.save(demande);
        
        if (autoApprobation && remplacant != null) {
            remplacantService.assignerRemplacant(demande.getId(), remplacantId);
        }
        
        if (autoApprobation) {
            Utilisateur demandeur = utilisateurConnecte();
            enregistrerValidationAutomatique(demande, demandeur);
            appliquerApprobation(demande, demandeur);
            Employe manager = employeRepo.findById(employe.getManagerEmployeId()).orElseThrow();
            Long demandeId = demande.getId();
            utilisateurRepo.findByIdEmploye(manager.getId()).ifPresent(compte ->
                    notifications.notifier(compte.getId(),
                            "Congé approuvé automatiquement; veto possible durant " + delaiVetoHeures + " heures",
                            "/conges/demandes/" + demandeId));
        } else if (soumissionDirecteRh) {
            // Notification directe à la RH
            notifications.notifierRole("RH", "Nouvelle demande de congé soumise directement",
                    "/conges/demandes/" + demande.getId());
        } else {
            notifierProchainValidateur(employe, demande);
        }
        journal.enregistrer("DEMANDE_CONGE", demande.getId(), "SOUMETTRE",
                "BROUILLON", demande.getStatut().name(), motif);
        return demande;
    }

    public List<DemandeConge> demandesAValider() {
        String role = utilisateurCourant.getRole();
        if ("RH".equals(role) || "ADMIN".equals(role)) {
            guard.requireRole("RH", "ADMIN");
            return java.util.stream.Stream.concat(
                            demandeRepo.findByStatut(DemandeConge.Statut.SOUMISE).stream()
                                    .filter(d -> d.getEmploye().getManagerEmployeId() == null),
                            demandeRepo.findByStatut(DemandeConge.Statut.VALIDEE_MANAGER).stream())
                    .sorted(java.util.Comparator.comparing(DemandeConge::getDateCreation))
                    .toList();
        }
        guard.requireRole("MANAGER");
        Employe manager = employeCourant();
        return demandeRepo.findByStatut(DemandeConge.Statut.SOUMISE).stream()
                .filter(d -> manager.getId().equals(d.getEmploye().getManagerEmployeId()))
                .sorted(java.util.Comparator.comparing(DemandeConge::getDateCreation))
                .toList();
    }

    public DemandeConge traiterParManager(Long demandeId, boolean approuver, String commentaire) {
        guard.requireRole("MANAGER");
        Employe manager = employeCourant();
        DemandeConge demande = demandeRepo.findById(demandeId)
                .orElseThrow(() -> new RegleMetierException("Demande de congé introuvable"));
        if (!manager.getId().equals(demande.getEmploye().getManagerEmployeId())
                || demande.getStatut() != DemandeConge.Statut.SOUMISE) {
            throw new RegleMetierException("Cette demande ne relève pas de votre validation");
        }
        if (manager.getId().equals(demande.getEmploye().getId())) {
            throw new RegleMetierException("Un manager ne peut pas valider sa propre demande");
        }
        
        // Vérification FIFO: bloquer si une demande plus ancienne est en attente
        final LocalDate dateCreationDemande = demande.getDateCreation();
        List<DemandeConge> demandesPlusAnciennes = demandeRepo.findByStatut(DemandeConge.Statut.SOUMISE).stream()
                .filter(d -> manager.getId().equals(d.getEmploye().getManagerEmployeId()))
                .filter(d -> d.getDateCreation().isBefore(dateCreationDemande))
                .sorted(java.util.Comparator.comparing(DemandeConge::getDateCreation))
                .toList();
        
        if (!demandesPlusAnciennes.isEmpty()) {
            String message = "Validation FIFO: vous devez d'abord traiter la demande plus ancienne de " +
                    demandesPlusAnciennes.get(0).getEmploye().getNom() + " " +
                    demandesPlusAnciennes.get(0).getEmploye().getPrenom() +
                    " soumise le " + demandesPlusAnciennes.get(0).getDateCreation();
            throw new RegleMetierException(message);
        }
        
        if (!approuver && (commentaire == null || commentaire.isBlank())) {
            throw new RegleMetierException("Un commentaire est obligatoire pour refuser une demande");
        }
        ValidationConge validation = new ValidationConge();
        validation.setDemande(demande);
        validation.setEtape(ValidationConge.Etape.MANAGER);
        validation.setValidateur(utilisateurConnecte());
        validation.setDecision(approuver ? ValidationConge.Decision.APPROUVEE : ValidationConge.Decision.REFUSEE);
        validation.setAutomatique(false);
        validation.setCommentaire(commentaire == null ? null : commentaire.trim());
        validation.setDateDecision(java.time.Instant.now());
        validation.setCreatedAt(java.time.Instant.now());
        validationRepo.save(validation);
        demande.setStatut(approuver ? DemandeConge.Statut.VALIDEE_MANAGER : DemandeConge.Statut.REFUSEE);
        demande = demandeRepo.save(demande);
        if (approuver) {
            notifications.notifierRole("RH", "Demande de congé approuvée par le manager",
                    "/conges/demandes/" + demandeId);
        } else {
            notifierEmploye(demande, "Votre demande de congé a été refusée", demandeId);
        }
        journal.enregistrer("DEMANDE_CONGE", demandeId,
                approuver ? "APPROUVER_MANAGER" : "REFUSER_MANAGER",
                DemandeConge.Statut.SOUMISE.name(), demande.getStatut().name(), commentaire);
        return demande;
    }

    public DemandeConge opposerVetoAutomatique(Long demandeId, String commentaire) {
        guard.requireRole("MANAGER");
        if (commentaire == null || commentaire.isBlank()) {
            throw new RegleMetierException("Le motif du veto est obligatoire");
        }
        if (commentaire == null || commentaire.isBlank()) {
            throw new RegleMetierException("Un commentaire est obligatoire pour opposer un veto");
        }
        Employe manager = employeCourant();
        DemandeConge demande = demandeRepo.findById(demandeId)
                .orElseThrow(() -> new RegleMetierException("Demande de congé introuvable"));
        if (!manager.getId().equals(demande.getEmploye().getManagerEmployeId())
                || demande.getStatut() != DemandeConge.Statut.APPROUVEE) {
            throw new RegleMetierException("Cette demande ne relève pas de votre veto");
        }
        ValidationConge validationAuto = validationRepo.findByDemandeIdOrderByDateDecisionAsc(demandeId).stream()
                .filter(v -> Boolean.TRUE.equals(v.getAutomatique())
                        && v.getDecision() == ValidationConge.Decision.APPROUVEE)
                .findFirst().orElseThrow(() -> new RegleMetierException("Cette approbation n'est pas automatique"));
        if (java.time.Duration.between(validationAuto.getDateDecision(), java.time.Instant.now()).toHours()
                > delaiVetoHeures) {
            throw new RegleMetierException("Le délai de veto est dépassé");
        }
        ValidationConge veto = new ValidationConge();
        veto.setDemande(demande);
        veto.setEtape(ValidationConge.Etape.MANAGER);
        veto.setValidateur(utilisateurConnecte());
        veto.setDecision(ValidationConge.Decision.REFUSEE);
        veto.setAutomatique(false);
        veto.setCommentaire(commentaire.trim());
        veto.setDateDecision(java.time.Instant.now());
        veto.setCreatedAt(java.time.Instant.now());
        validationRepo.save(veto);
        if (Boolean.TRUE.equals(demande.getTypeConge().getDeduitSolde())) {
            SoldeConge solde = soldeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(
                            demande.getEmploye().getId(), demande.getTypeConge().getId(),
                            demande.getDateDebut().getYear())
                    .orElseThrow(() -> new RegleMetierException("Solde de congé introuvable"));
            calculService.enregistrerMouvement(solde.getId(), MouvementSolde.TypeMouvement.ANNULATION,
                    demande.getNbJours(), "Veto manager sur l'approbation automatique", demandeId);
        }
        absenceRepo.findByDemandeCongeId(demandeId).forEach(absenceRepo::delete);
        demande.setStatut(DemandeConge.Statut.REVOQUEE);
        demande = demandeRepo.save(demande);
        notifierEmploye(demande, "Votre congé approuvé automatiquement a été révoqué par votre manager",
                demandeId);
        journal.enregistrer("DEMANDE_CONGE", demandeId, "VETO_MANAGER",
                DemandeConge.Statut.APPROUVEE.name(), DemandeConge.Statut.REVOQUEE.name(), commentaire);
        return demande;
    }

    /**
     * Applique la règle FIFO pour les demandes de congés
     * Les demandes sont traitées dans l'ordre chronologique de soumission
     */
    @Transactional
    public void appliquerFIFO(Long employeId, Long typeCongeId, Integer annee) {
        List<DemandeConge> demandesEnAttente = demandeRepo.findByEmployeIdAndTypeCongeIdAndStatutInOrderByDateCreationAsc(
                employeId, typeCongeId, STATUTS_EN_ATTENTE);
        
        BigDecimal soldeDisponible = calculService.soldeDisponible(employeId, typeCongeId, annee);
        
        for (DemandeConge demande : demandesEnAttente) {
            if (soldeDisponible.compareTo(demande.getNbJours()) >= 0) {
                // Solde suffisant, on peut approuver
                soldeDisponible = soldeDisponible.subtract(demande.getNbJours());
                // Le traitement continue via le circuit normal de validation
            }
            // Si solde insuffisant, la demande reste en attente
        }
    }

    /**
     * Génère automatiquement un planning de congés basé sur les demandes approuvées
     * Peut être paramétré pour inclure les demandes en attente avec solde suffisant
     */
    @Transactional(readOnly = true)
    public Map<String, Object> genererPlanningAutomatique(Integer annee, Integer mois, 
                                                          boolean inclureEnAttente) {
        YearMonth periode = mois == null ? YearMonth.of(annee, 1) : YearMonth.of(annee, mois);
        LocalDate debut = periode.atDay(1);
        LocalDate fin = periode.atEndOfMonth();
        
        List<DemandeConge> demandes = demandeRepo.findByDateDebutBetweenAndStatutIn(
                debut, fin, List.of(DemandeConge.Statut.APPROUVEE));
        
        if (inclureEnAttente) {
            List<DemandeConge> enAttente = demandeRepo.findByDateDebutBetweenAndStatutIn(
                    debut, fin, STATUTS_EN_ATTENTE);
            demandes.addAll(enAttente);
        }
        
        // Organiser par employé et par date
        Map<Long, List<DemandeConge>> parEmploye = demandes.stream()
                .collect(java.util.stream.Collectors.groupingBy(d -> d.getEmploye().getId()));
        
        return Map.of(
                "periode", periode.toString(),
                "demandesApprouvees", demandes.stream()
                        .filter(d -> d.getStatut() == DemandeConge.Statut.APPROUVEE).count(),
                "demandesEnAttente", demandes.stream()
                        .filter(d -> STATUTS_EN_ATTENTE.contains(d.getStatut())).count(),
                "planningParEmploye", parEmploye.entrySet().stream()
                        .collect(java.util.stream.Collectors.toMap(
                                Map.Entry::getKey,
                                e -> e.getValue().stream()
                                        .map(d -> Map.of(
                                                "id", d.getId(),
                                                "employe", d.getEmploye().getNom() + " " + d.getEmploye().getPrenom(),
                                                "debut", d.getDateDebut(),
                                                "fin", d.getDateFin(),
                                                "nbJours", d.getNbJours(),
                                                "statut", d.getStatut().name(),
                                                "type", d.getTypeConge().getLibelle()
                                        ))
                                        .toList()
                        ))
        );
    }

    public Absence declarerMaladie(LocalDate debut, LocalDate fin) {
        guard.requireRole("EMPLOYE", "MANAGER");
        if (debut == null || fin == null || fin.isBefore(debut) || fin.isAfter(LocalDate.now())) {
            throw new RegleMetierException("Les dates de l’absence maladie sont invalides");
        }
        Employe employe = employeCourant();
        if (absencePort.estAbsentSurPeriode(employe.getId(), debut, fin)) {
            throw new RegleMetierException("Cette période chevauche déjà une absence enregistrée");
        }
        BigDecimal jours = calculService.calculerNombreJours(employe.getId(), debut, fin, false, false);
        if (jours.signum() <= 0) {
            throw new RegleMetierException("La période ne contient aucun jour de travail");
        }
        Absence absence = new Absence();
        absence.setEmploye(employe);
        absence.setNature(Absence.Nature.MALADIE);
        absence.setDateDebut(debut);
        absence.setDateFin(fin);
        absence.setNbJours(jours);
        absence.setStatutJustificatif(Absence.StatutJustificatif.A_FOURNIR);
        absence.setDeclarePar(utilisateurConnecte());
        absence.setDateDeclaration(LocalDate.now());
        absence = absenceRepo.save(absence);
        notifications.notifierRole("RH", "Une absence maladie nécessite un justificatif",
                "/absences");
        journal.enregistrer("ABSENCE", absence.getId(), "DECLARER_MALADIE", null,
                "A_FOURNIR", debut + " au " + fin);
        return absence;
    }

    public DemandeConge traiterParRh(Long demandeId, boolean approuver, String commentaire) {
        guard.requireRole("RH", "ADMIN");
        DemandeConge demande = demandeRepo.findById(demandeId)
                .orElseThrow(() -> new RegleMetierException("Demande de congé introuvable"));
        if (demande.getStatut() != DemandeConge.Statut.SOUMISE
                && demande.getStatut() != DemandeConge.Statut.VALIDEE_MANAGER) {
            throw new RegleMetierException("Cette demande n'est pas en attente de décision");
        }
        if (demande.getEmploye().getManagerEmployeId() != null
                && demande.getStatut() != DemandeConge.Statut.VALIDEE_MANAGER) {
            throw new RegleMetierException("La validation du manager est requise avant la décision RH");
        }
        
        // Vérification FIFO: bloquer si une demande plus ancienne est en attente
        final LocalDate dateCreationDemande = demande.getDateCreation();
        final Long managerEmployeId = demande.getEmploye().getManagerEmployeId();
        List<DemandeConge> demandesPlusAnciennes;
        if (managerEmployeId != null) {
            // Pour les demandes avec manager: vérifier les demandes plus anciennes du même manager
            demandesPlusAnciennes = demandeRepo.findByStatut(DemandeConge.Statut.VALIDEE_MANAGER).stream()
                    .filter(d -> d.getEmploye().getManagerEmployeId().equals(managerEmployeId))
                    .filter(d -> d.getDateCreation().isBefore(dateCreationDemande))
                    .sorted(java.util.Comparator.comparing(DemandeConge::getDateCreation))
                    .toList();
        } else {
            // Pour les demandes sans manager: vérifier les demandes plus anciennes sans manager
            demandesPlusAnciennes = demandeRepo.findByStatut(DemandeConge.Statut.SOUMISE).stream()
                    .filter(d -> d.getEmploye().getManagerEmployeId() == null)
                    .filter(d -> d.getDateCreation().isBefore(dateCreationDemande))
                    .sorted(java.util.Comparator.comparing(DemandeConge::getDateCreation))
                    .toList();
        }
        
        if (!demandesPlusAnciennes.isEmpty()) {
            String message = "Validation FIFO: vous devez d'abord traiter la demande plus ancienne de " +
                    demandesPlusAnciennes.get(0).getEmploye().getNom() + " " +
                    demandesPlusAnciennes.get(0).getEmploye().getPrenom() +
                    " soumise le " + demandesPlusAnciennes.get(0).getDateCreation();
            throw new RegleMetierException(message);
        }
        
        if (!approuver && (commentaire == null || commentaire.isBlank())) {
            throw new RegleMetierException("Un commentaire est obligatoire pour refuser une demande");
        }
        if (estPropreDemande(demande)) {
            throw new RegleMetierException("Vous ne pouvez pas valider votre propre demande");
        }
        Utilisateur validateur = utilisateurConnecte();
        ValidationConge validation = new ValidationConge();
        validation.setDemande(demande);
        validation.setEtape(ValidationConge.Etape.RH);
        validation.setValidateur(validateur);
        validation.setDecision(approuver ? ValidationConge.Decision.APPROUVEE : ValidationConge.Decision.REFUSEE);
        validation.setAutomatique(false);
        validation.setCommentaire(commentaire == null ? null : commentaire.trim());
        validation.setDateDecision(java.time.Instant.now());
        validation.setCreatedAt(java.time.Instant.now());
        validationRepo.save(validation);

        DemandeConge.Statut ancien = demande.getStatut();
        if (approuver) {
            appliquerApprobation(demande, validateur);
        } else {
            demande.setStatut(DemandeConge.Statut.REFUSEE);
        }
        demande = demandeRepo.save(demande);
        notifierEmploye(demande, "Votre demande de congé a été "
                + (approuver ? "approuvée" : "refusée"), demandeId);
        journal.enregistrer("DEMANDE_CONGE", demandeId, approuver ? "APPROUVER_RH" : "REFUSER_RH",
                ancien.name(), demande.getStatut().name(), commentaire);
        return demande;
    }

    public DemandeConge annuler(Long id, String motif) {
        DemandeConge demande = demandeRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Demande de congé introuvable"));
        boolean rh = List.of("RH", "ADMIN").contains(utilisateurCourant.getRole());
        if (!rh && !employeCourant().getId().equals(demande.getEmploye().getId())) {
            throw new RegleMetierException("Accès non autorisé à cette demande");
        }
        DemandeConge.Statut ancien = demande.getStatut();
        if (ancien == DemandeConge.Statut.APPROUVEE) {
            if (demande.getDateDebut().isBefore(LocalDate.now())) {
                throw new RegleMetierException("Un congé déjà commencé ne peut pas être annulé");
            }
            if (Boolean.TRUE.equals(demande.getTypeConge().getDeduitSolde())) {
                SoldeConge solde = soldeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(
                                demande.getEmploye().getId(), demande.getTypeConge().getId(),
                                demande.getDateDebut().getYear())
                        .orElseThrow(() -> new RegleMetierException("Solde de congé introuvable"));
                calculService.enregistrerMouvement(solde.getId(), MouvementSolde.TypeMouvement.ANNULATION,
                        demande.getNbJours(), "Annulation du congé approuvé", id);
            }
            List<Absence> absences = absenceRepo.findByDemandeCongeId(id);
            if (absences.isEmpty()) {
                throw new RegleMetierException("L'absence liée au congé est introuvable; contactez la RH");
            }
            absenceRepo.deleteAll(absences);
        } else if (ancien != DemandeConge.Statut.SOUMISE && ancien != DemandeConge.Statut.BROUILLON
                && ancien != DemandeConge.Statut.VALIDEE_MANAGER) {
            throw new RegleMetierException("Cette demande ne peut plus être annulée");
        }
        demande.setStatut(DemandeConge.Statut.ANNULEE);
        demande = demandeRepo.save(demande);
        journal.enregistrer("DEMANDE_CONGE", id, "ANNULER", ancien.name(), "ANNULEE", motif);
        if (ancien == DemandeConge.Statut.APPROUVEE) {
            notifierEmploye(demande, "Votre congé approuvé a été annulé et votre solde restitué", id);
        }
        return demande;
    }

    public boolean peutAnnuler(Long demandeId) {
        DemandeConge demande = demandeRepo.findById(demandeId).orElse(null);
        if (demande == null) {
            return false;
        }
        boolean rh = List.of("RH", "ADMIN").contains(utilisateurCourant.getRole());
        if (!rh && (employeCourant().getId() == null
                || !employeCourant().getId().equals(demande.getEmploye().getId()))) {
            return false;
        }
        return demande.getStatut() == DemandeConge.Statut.SOUMISE
                || demande.getStatut() == DemandeConge.Statut.BROUILLON
                || demande.getStatut() == DemandeConge.Statut.VALIDEE_MANAGER
                || (demande.getStatut() == DemandeConge.Statut.APPROUVEE
                && !demande.getDateDebut().isBefore(LocalDate.now()));
    }

    @Transactional(readOnly = true)
    public List<DemandeConge> mesDemandes() {
        return demandeRepo.findByEmployeIdOrderByDateCreationDesc(employeCourant().getId());
    }

    @Transactional(readOnly = true)
    public List<DemandeConge> demandesEnAttente() {
        return demandesAValider();
    }

    @Transactional(readOnly = true)
    public List<SoldeConge> mesSoldes() {
        return soldeRepo.findByEmployeIdOrderByAnneeDesc(employeCourant().getId());
    }

    @Transactional(readOnly = true)
    public List<TypeConge> typesActifs() {
        return typeRepo.findAll();
    }

    @Transactional(readOnly = true)
    public DemandeConge getDemande(Long id) {
        DemandeConge demande = demandeRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Demande de congé introuvable"));
        if (!List.of("RH", "ADMIN").contains(utilisateurCourant.getRole())
                && !employeCourant().getId().equals(demande.getEmploye().getId())
                && !estManagerDemande(demande)) {
            throw new RegleMetierException("Accès non autorisé à cette demande");
        }
        return demande;
    }

    public boolean peutOpposerVeto(Long demandeId) {
        if (!"MANAGER".equals(utilisateurCourant.getRole())) {
            return false;
        }
        DemandeConge demande = demandeRepo.findById(demandeId).orElse(null);
        if (demande == null || demande.getStatut() != DemandeConge.Statut.APPROUVEE
                || !estManagerDemande(demande)) {
            return false;
        }
        return validationRepo.findByDemandeIdOrderByDateDecisionAsc(demandeId).stream()
                .filter(v -> Boolean.TRUE.equals(v.getAutomatique())
                        && v.getDecision() == ValidationConge.Decision.APPROUVEE)
                .anyMatch(v -> java.time.Duration.between(v.getDateDecision(), java.time.Instant.now()).toHours()
                        <= delaiVetoHeures);
    }

    @Transactional(readOnly = true)
    public List<TauxPresenceJour> presenceEquipe(YearMonth mois) {
        guard.requireRole("EMPLOYE", "MANAGER", "RH", "ADMIN");
        Employe employe = switch (utilisateurCourant.getRole()) {
            case "RH", "ADMIN" -> null;
            default -> employeCourant();
        };
        Long managerId = employe == null ? null : managerEquipePour(employe);
        List<TauxPresenceJour> presence = new ArrayList<>();
        for (LocalDate date = mois.atDay(1); !date.isAfter(mois.atEndOfMonth()); date = date.plusDays(1)) {
            int taux = tauxPresenceEquipe(managerId, date, date);
            presence.add(new TauxPresenceJour(date, taux));
        }
        return List.copyOf(presence);
    }

    @Transactional(readOnly = true)
    public List<SuggestionConge> suggererPeriodes(Long typeId, int nbJours, LocalDate apres) {
        guard.requireRole("EMPLOYE", "MANAGER");
        if (nbJours < 1 || nbJours > 30 || apres == null || apres.isBefore(LocalDate.now())) {
            throw new RegleMetierException("La durée doit être comprise entre 1 et 30 jours et la date de départ ne peut pas être passée");
        }
        Employe employe = employeCourant();
        Long managerId = managerEquipePour(employe);
        TypeConge type = getType(typeId);
        LocalDate finRecherche = apres.plusDays(90);
        List<SuggestionConge> suggestions = new ArrayList<>();
        for (LocalDate debut = apres; !debut.isAfter(finRecherche); debut = debut.plusDays(1)) {
            LocalDate fin = debut;
            BigDecimal jours = BigDecimal.ZERO;
            while (!fin.isAfter(finRecherche) && jours.compareTo(BigDecimal.valueOf(nbJours)) < 0) {
                jours = calculerJours(employe.getId(), debut, fin, false, false);
                if (jours.compareTo(BigDecimal.valueOf(nbJours)) < 0) {
                    fin = fin.plusDays(1);
                }
            }
            if (jours.compareTo(BigDecimal.valueOf(nbJours)) != 0
                    || chevauchement(employe.getId(), debut, fin)
                    || !blocageRepo.findByActifTrueAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(fin, debut).isEmpty()) {
                continue;
            }
            BigDecimal disponible = soldeDisponible(employe.getId(), type, debut.getYear());
            if (Boolean.TRUE.equals(type.getDeduitSolde()) && disponible.compareTo(jours) < 0) {
                continue;
            }
            int tauxPresence = tauxPresenceEquipe(managerId, debut, fin);
            if (tauxPresence < tauxPresenceMinEquipe) {
                continue;
            }
            int reposAvant = joursReposAdjacents(employe.getId(), debut, -1);
            int reposApres = joursReposAdjacents(employe.getId(), fin, 1);
            long joursCalendaires = ChronoUnit.DAYS.between(debut, fin) + 1;
            int joursRepos = Math.toIntExact(joursCalendaires + reposAvant + reposApres);
            BigDecimal score = BigDecimal.valueOf(joursRepos)
                    .divide(BigDecimal.valueOf(nbJours), 2, java.math.RoundingMode.HALF_UP);
            suggestions.add(new SuggestionConge(debut, fin, jours, joursRepos, tauxPresence, score,
                    nbJours + " jours de congé pour " + joursRepos + " jours de repos"));
        }
        return suggestions.stream()
                .sorted(java.util.Comparator.comparing(SuggestionConge::score).reversed()
                        .thenComparing(SuggestionConge::debut))
                .limit(3).toList();
    }

    public List<Employe> employesPourAffectationManager() {
        guard.requireRole("RH", "ADMIN");
        return employeRepo.findByStatut(StatutEmploye.ACTIF);
    }

    public void affecterManager(Long employeId, Long managerId) {
        guard.requireRole("RH", "ADMIN");
        Employe employe = employeRepo.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
        Employe manager = employeRepo.findById(managerId)
                .orElseThrow(() -> new RegleMetierException("Manager introuvable"));
        if (employeId.equals(managerId) || manager.getStatut() != StatutEmploye.ACTIF) {
            throw new RegleMetierException("Le manager doit être un autre employé actif");
        }
        Employe ascendant = manager;
        while (ascendant.getManagerEmployeId() != null) {
            if (employeId.equals(ascendant.getManagerEmployeId())) {
                throw new RegleMetierException("Cette affectation créerait une boucle hiérarchique");
            }
            ascendant = employeRepo.findById(ascendant.getManagerEmployeId())
                    .orElseThrow(() -> new RegleMetierException("La hiérarchie du manager est invalide"));
        }
        if (utilisateurRepo.findByIdEmploye(managerId)
                .filter(u -> u.isActif() && "MANAGER".equals(u.getRole().getCode())).isEmpty()) {
            throw new RegleMetierException("Le manager doit disposer d'un compte actif avec le rôle MANAGER");
        }
        employe.setManagerEmployeId(managerId);
        employeRepo.save(employe);
        historiqueEmployeService.enregistrerManager(employe, manager, LocalDate.now());
        journal.enregistrer("EMPLOYE", employeId, "AFFECTER_MANAGER", null,
                manager.getMatricule(), "Affectation hiérarchique pour les validations de congés");
    }

    @Transactional(readOnly = true)
    public List<Absence> mesAbsences() {
        return absenceRepo.findByEmployeIdOrderByDateDebutDesc(employeCourant().getId());
    }

    private BigDecimal calculerJours(Long employeId, LocalDate debut, LocalDate fin,
                                     boolean demiDebut, boolean demiFin) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new RegleMetierException("La date de fin doit être égale ou postérieure à la date de début");
        }
        if (debut.isBefore(LocalDate.now()) && !List.of("RH", "ADMIN").contains(utilisateurCourant.getRole())) {
            throw new RegleMetierException("Une demande rétroactive est réservée aux RH");
        }
        return calculService.calculerNombreJours(employeId, debut, fin, demiDebut, demiFin);
    }

    private BigDecimal soldeDisponible(Long employeId, TypeConge type, int annee) {
        if (!Boolean.TRUE.equals(type.getDeduitSolde())) {
            return BigDecimal.ZERO;
        }
        SoldeConge solde = soldeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(employeId, type.getId(), annee)
                .orElse(null);
        if (solde == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal enAttente = demandeRepo.findByEmployeId(employeId).stream()
                .filter(d -> STATUTS_EN_ATTENTE.contains(d.getStatut()))
                .filter(d -> d.getTypeConge().getId().equals(type.getId()))
                .filter(d -> d.getDateDebut().getYear() == solde.getAnnee())
                .map(DemandeConge::getNbJours).reduce(BigDecimal.ZERO, BigDecimal::add);
        return solde.getSoldeActuel().subtract(enAttente).max(BigDecimal.ZERO);
    }

    private boolean chevauchement(Long employeId, LocalDate debut, LocalDate fin) {
        return absencePort.estAbsentSurPeriode(employeId, debut, fin)
                || demandeRepo.findByEmployeId(employeId).stream()
                .filter(d -> STATUTS_EN_ATTENTE.contains(d.getStatut()))
                .anyMatch(d -> !debut.isAfter(d.getDateFin()) && !fin.isBefore(d.getDateDebut()));
    }

    private boolean estEligibleAuto(Employe employe, TypeConge type, LocalDate debut, LocalDate fin,
                                    BigDecimal jours, BigDecimal solde, boolean chevauchement,
                                    int tauxPresenceEquipe, Employe remplacant) {
        if (!autoApprobationActive || !Boolean.TRUE.equals(type.getAutoApprobation())
                || employe.getManagerEmployeId() == null || jours.signum() <= 0
                || jours.compareTo(seuilAutoApprobation.min(
                        "AUTH".equals(type.getCode()) ? BigDecimal.ONE : seuilAutoApprobation)) > 0 || chevauchement
                || (Boolean.TRUE.equals(type.getDeduitSolde()) && solde.compareTo(jours) < 0)
                || !debut.isAfter(LocalDate.now().plusDays(preavisMinimum - 1L))
                || employe.getDateEmbauche() == null
                || employe.getDateEmbauche().isAfter(LocalDate.now().minusMonths(ancienneteAutoApprobationMois))
                || utilisateurRepo.findByIdEmploye(employe.getManagerEmployeId())
                        .filter(u -> u.isActif() && u.getRole() != null
                                && "MANAGER".equals(u.getRole().getCode())).isEmpty()
                || !blocageRepo.findByActifTrueAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(fin, debut).isEmpty()
                || tauxPresenceEquipe < this.tauxPresenceMinEquipe) {
            return false;
        }
        
        // Vérifier la disponibilité du remplaçant pour l'approbation automatique
        if (remplacant != null) {
            if (!remplacantService.estDisponiblePourRemplacement(remplacant.getId(), debut, fin)) {
                return false;
            }
        }
        
        java.time.Instant debutAnnee = LocalDate.of(debut.getYear(), 1, 1)
                .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
        java.time.Instant debutAnneeSuivante = LocalDate.of(debut.getYear() + 1, 1, 1)
                .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant();
        long dejaApprouvees = validationRepo
                .findByAutomatiqueTrueAndDecisionAndDemandeEmployeIdAndDateDecisionGreaterThanEqualAndDateDecisionLessThan(
                        ValidationConge.Decision.APPROUVEE, employe.getId(), debutAnnee, debutAnneeSuivante)
                .size();
        return dejaApprouvees < maxAutoApprobationsAn;
    }

    private int tauxPresenceEquipe(Long managerId, LocalDate debut, LocalDate fin) {
        List<Employe> equipe = (managerId == null)
                ? employeRepo.findByStatut(StatutEmploye.ACTIF)
                : employeRepo.findByManagerEmployeId(managerId).stream()
                        .filter(e -> e.getStatut() == StatutEmploye.ACTIF)
                        .toList();
        if (equipe.isEmpty()) {
            return 100;
        }
        int tauxMinimum = 100;
        for (LocalDate date = debut; !date.isAfter(fin); date = date.plusDays(1)) {
            final LocalDate dateCourante = date;
            int attendus = 0;
            int presents = 0;
            for (Employe membre : equipe) {
                if (!regimePort.estJourTravaille(membre.getId(), dateCourante)) {
                    continue;
                }
                attendus++;
                final Long membreId = membre.getId();
                boolean estAbsent = absencePort.estAbsent(membreId, dateCourante);
                boolean estEnConge = demandeRepo.findByEmployeId(membreId).stream()
                        .filter(d -> d.getStatut() == DemandeConge.Statut.APPROUVEE
                                || d.getStatut() == DemandeConge.Statut.VALIDEE_MANAGER)
                        .anyMatch(d -> !dateCourante.isBefore(d.getDateDebut()) && !dateCourante.isAfter(d.getDateFin()));
                if (!estAbsent && !estEnConge) {
                    presents++;
                }
            }
            if (attendus > 0) {
                tauxMinimum = Math.min(tauxMinimum, (int) Math.floor(presents * 100.0 / attendus));
            }
        }
        return tauxMinimum;
    }

    private int joursReposAdjacents(Long employeId, LocalDate date, int direction) {
        int jours = 0;
        LocalDate courant = date.plusDays(direction);
        while (jours < 7 && !regimePort.estJourTravaille(employeId, courant)) {
            jours++;
            courant = courant.plusDays(direction);
        }
        return jours;
    }

    private Long managerEquipePour(Employe employe) {
        String role = utilisateurCourant.getRole();
        if (List.of("RH", "ADMIN").contains(role)) {
            return null;
        }
        return "MANAGER".equals(role) ? employe.getId() : employe.getManagerEmployeId();
    }

    public record TauxPresenceJour(LocalDate date, int tauxPresence) {
    }

    public record SuggestionConge(LocalDate debut, LocalDate fin, BigDecimal joursConge,
                                  int joursRepos, int tauxPresenceMin, BigDecimal score,
                                  String message) {
    }

    private void enregistrerValidationAutomatique(DemandeConge demande, Utilisateur demandeur) {
        ValidationConge validation = new ValidationConge();
        validation.setDemande(demande);
        validation.setEtape(ValidationConge.Etape.MANAGER);
        validation.setValidateur(demandeur);
        validation.setDecision(ValidationConge.Decision.APPROUVEE);
        validation.setAutomatique(true);
        validation.setCommentaire("Approuvé automatiquement; veto manager possible pendant "
                + delaiVetoHeures + " heures");
        validation.setDateDecision(java.time.Instant.now());
        validation.setCreatedAt(java.time.Instant.now());
        validationRepo.save(validation);
    }

    private void appliquerApprobation(DemandeConge demande, Utilisateur validateur) {
        if (Boolean.TRUE.equals(demande.getTypeConge().getDeduitSolde())) {
            SoldeConge solde = soldeRepo.findByEmployeIdAndTypeCongeIdAndAnnee(
                            demande.getEmploye().getId(), demande.getTypeConge().getId(),
                            demande.getDateDebut().getYear())
                    .orElseThrow(() -> new RegleMetierException("Aucun solde disponible pour cette année"));
            calculService.enregistrerMouvement(solde.getId(), MouvementSolde.TypeMouvement.PRISE,
                    demande.getNbJours(), "Congé approuvé", demande.getId());
        }
        demande.setStatut(DemandeConge.Statut.APPROUVEE);
        creerAbsence(demande, validateur);
    }

    private void notifierProchainValidateur(Employe employe, DemandeConge demande) {
        if (employe.getManagerEmployeId() == null) {
            notifications.notifierRole("RH", "Nouvelle demande de congé à traiter",
                    "/conges/demandes/" + demande.getId());
            return;
        }
        utilisateurRepo.findByIdEmploye(employe.getManagerEmployeId()).ifPresentOrElse(
                manager -> notifications.notifier(manager.getId(), "Nouvelle demande de congé à valider",
                        "/conges/demandes/" + demande.getId()),
                () -> notifications.notifierRole("RH", "Nouvelle demande de congé à traiter",
                        "/conges/demandes/" + demande.getId()));
    }

    private void notifierEmploye(DemandeConge demande, String message, Long demandeId) {
        utilisateurRepo.findByIdEmploye(demande.getEmploye().getId()).ifPresentOrElse(
                employe -> notifications.notifier(employe.getId(), message, "/conges/demandes/" + demandeId),
                () -> notifications.notifierRole("EMPLOYE", message, "/conges/demandes/" + demandeId));
    }

    private boolean estManagerDemande(DemandeConge demande) {
        Utilisateur utilisateur = utilisateurConnecte();
        if (utilisateur == null || utilisateur.getIdEmploye() == null) {
            return false;
        }
        return Objects.equals(utilisateur.getIdEmploye(), demande.getEmploye().getManagerEmployeId());
    }

    private void creerAbsence(DemandeConge demande, Utilisateur validateur) {
        Absence absence = new Absence();
        absence.setEmploye(demande.getEmploye());
        absence.setTypeConge(demande.getTypeConge());
        absence.setDemandeConge(demande);
        absence.setNature(Absence.Nature.CONGE);
        absence.setDateDebut(demande.getDateDebut());
        absence.setDateFin(demande.getDateFin());
        absence.setNbJours(demande.getNbJours());
        absence.setStatutJustificatif("MALADIE".equals(demande.getTypeConge().getCode())
                ? Absence.StatutJustificatif.A_FOURNIR : Absence.StatutJustificatif.NON_REQUIS);
        absence.setDeclarePar(validateur);
        absence.setDateDeclaration(LocalDate.now());
        absenceRepo.save(absence);
    }

    private TypeConge getType(Long id) {
        return typeRepo.findById(id).orElseThrow(() -> new RegleMetierException("Type de congé introuvable"));
    }

    private Employe employeAutorise(Long id) {
        if (!List.of("RH", "ADMIN").contains(utilisateurCourant.getRole())
                && !employeCourant().getId().equals(id)) {
            throw new RegleMetierException("Accès non autorisé au dossier de congés");
        }
        return employeRepo.findById(id).orElseThrow(() -> new RegleMetierException("Employé introuvable"));
    }

    private Employe employeCourant() {
        Utilisateur user = utilisateurConnecte();
        if (user == null || user.getIdEmploye() == null) {
            throw new RegleMetierException("Aucun employé n'est associé au compte");
        }
        return employeRepo.findById(user.getIdEmploye())
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
    }

    private Utilisateur utilisateurConnecte() {
        Long id = utilisateurCourant.getId();
        return id == null ? null : utilisateurRepo.findById(id).orElse(null);
    }

    private boolean estPropreDemande(DemandeConge demande) {
        Utilisateur utilisateur = utilisateurConnecte();
        return utilisateur != null && utilisateur.getIdEmploye() != null
                && utilisateur.getIdEmploye().equals(demande.getEmploye().getId());
    }
}
