package mg.itu.rh.dossier.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.model.Departement;
import mg.itu.rh.besoin.repository.DepartementRepository;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.model.Absence;
import mg.itu.rh.conge.model.MouvementSolde;
import mg.itu.rh.conge.model.SoldeConge;
import mg.itu.rh.conge.repository.AbsenceRepository;
import mg.itu.rh.conge.repository.MouvementSoldeRepository;
import mg.itu.rh.conge.repository.SoldeCongeRepository;
import mg.itu.rh.contrat.model.Affectation;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.AffectationRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.dossier.model.AccesDossierLog;
import mg.itu.rh.dossier.model.ContactUrgence;
import mg.itu.rh.dossier.model.EmployeInfo;
import mg.itu.rh.dossier.model.HabilitationDossier;
import mg.itu.rh.dossier.port.DossierAccessPort;
import mg.itu.rh.dossier.repository.AccesDossierLogRepository;
import mg.itu.rh.dossier.repository.ContactUrgenceRepository;
import mg.itu.rh.dossier.repository.EmployeInfoRepository;
import mg.itu.rh.dossier.repository.HabilitationDossierRepository;
import mg.itu.rh.dossier.repository.HistoriqueManagerEmployeRepository;
import mg.itu.rh.dossier.repository.HistoriqueStatutEmployeRepository;
import mg.itu.rh.temps.model.EmployeRegime;
import mg.itu.rh.temps.repository.EmployeRegimeRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
@Transactional
public class DossierService {

    private final DossierAccessPort access;
    private final UtilisateurCourant utilisateurCourant;
    private final UtilisateurRepository utilisateurRepo;
    private final EmployeRepository employeRepo;
    private final DepartementRepository departementRepo;
    private final EmployeInfoRepository infoRepo;
    private final ContactUrgenceRepository contactRepo;
    private final AccesDossierLogRepository accesLogRepo;
    private final HabilitationDossierRepository habilitationRepo;
    private final HistoriqueManagerEmployeRepository historiqueManagerRepo;
    private final HistoriqueStatutEmployeRepository historiqueStatutRepo;
    private final ContratRepository contratRepo;
    private final AffectationRepository affectationRepo;
    private final EmployeRegimeRepository regimeRepo;
    private final AbsenceRepository absenceRepo;
    private final SoldeCongeRepository soldeRepo;
    private final MouvementSoldeRepository mouvementRepo;
    private final JournalService journal;

    @Transactional(readOnly = true)
    public Page<DossierLigne> rechercher(String recherche, String statut, Long departementId,
                                         int page, int taille) {
        int pageSecurisee = Math.max(page, 0);
        int tailleSecurisee = Math.max(1, Math.min(taille, 100));
        List<Long> ids = access.idEmployesVisibles();
        if (ids.isEmpty()) {
            return Page.empty(PageRequest.of(pageSecurisee, tailleSecurisee));
        }
        String terme = recherche == null ? "" : recherche.trim().toLowerCase(Locale.ROOT);
        List<DossierLigne> filtres = employeRepo.findAllById(ids).stream()
                .filter(e -> terme.isEmpty()
                        || contient(e.getNom(), terme)
                        || contient(e.getPrenom(), terme)
                        || contient(e.getMatricule(), terme))
                .filter(e -> statut == null || statut.isBlank()
                        || e.getStatut().name().equalsIgnoreCase(statut))
                .filter(e -> departementId == null || affectationRepo
                        .findAffectationsActivesPourEmploye(e.getId(), LocalDate.now()).stream()
                        .anyMatch(a -> a.getPoste().getDepartement().getId().equals(departementId)))
                .sorted(Comparator.comparing(Employe::getNom, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Employe::getPrenom, String.CASE_INSENSITIVE_ORDER))
                .map(e -> new DossierLigne(e, calculerCompletude(e)))
                .toList();
        int debut = Math.min(pageSecurisee * tailleSecurisee, filtres.size());
        int fin = Math.min(debut + tailleSecurisee, filtres.size());
        return new PageImpl<>(filtres.subList(debut, fin),
                PageRequest.of(pageSecurisee, tailleSecurisee), filtres.size());
    }

    @Transactional(readOnly = true)
    public List<Departement> departements() {
        return departementRepo.findAll().stream()
                .sorted(Comparator.comparing(Departement::getNom, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private int calculerCompletude(Employe employe) {
        int renseigne = 0;
        if (employe.getDateNaissance() != null) renseigne++;
        if (employe.getDateEmbauche() != null) renseigne++;
        EmployeInfo info = infoRepo.findByEmployeId(employe.getId()).orElse(null);
        if (info != null && info.getTelephone() != null && !info.getTelephone().isBlank()) renseigne++;
        if (info != null && info.getAdresse() != null && !info.getAdresse().isBlank()) renseigne++;
        if (!contactRepo.findByEmployeIdOrderByOrdre(employe.getId()).isEmpty()) renseigne++;
        return renseigne * 20;
    }

    public FicheDossier fiche(Long employeId) {
        Employe employe = employeRepo.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
        verifierAcces(employeId, HabilitationDossier.Rubrique.IDENTITE);
        enregistrerAcces(employe, HabilitationDossier.Rubrique.IDENTITE, AccesDossierLog.Action.LECTURE);

        boolean coordonneesVisibles = access.peutVoir(employeId, HabilitationDossier.Rubrique.COORDONNEES);
        boolean contratsVisibles = access.peutVoir(employeId, HabilitationDossier.Rubrique.CONTRAT_SALAIRE);
        boolean documentsVisibles = access.peutVoir(employeId, HabilitationDossier.Rubrique.DOCUMENTS);
        boolean tempsVisible = access.peutVoir(employeId, HabilitationDossier.Rubrique.TEMPS);
        if (coordonneesVisibles) {
            enregistrerAcces(employe, HabilitationDossier.Rubrique.COORDONNEES,
                    AccesDossierLog.Action.LECTURE);
        }
        if (contratsVisibles) {
            enregistrerAcces(employe, HabilitationDossier.Rubrique.CONTRAT_SALAIRE,
                    AccesDossierLog.Action.LECTURE);
        }
        if (tempsVisible) {
            enregistrerAcces(employe, HabilitationDossier.Rubrique.TEMPS,
                    AccesDossierLog.Action.LECTURE);
        }
        List<Contrat> contrats = contratsVisibles
                ? contratRepo.findByEmployeIdOrderByDateDebutDesc(employeId) : List.of();
        List<Affectation> affectations = tempsVisible
                ? affectationRepo.findByEmployeIdOrderByDateDebutDesc(employeId) : List.of();
        return new FicheDossier(employe, infoRepo.findByEmployeId(employeId).orElse(null),
                coordonneesVisibles ? contactRepo.findByEmployeIdOrderByOrdre(employeId) : List.of(),
                contrats, affectations, coordonneesVisibles,
                access.peutModifier(employeId, HabilitationDossier.Rubrique.COORDONNEES),
                contratsVisibles, documentsVisibles, tempsVisible);
    }

    public void modifierCoordonnees(Long employeId, String situationFamiliale, Integer nombreEnfants,
                                    String nationalite, String numeroPieceIdentite, String adresse, String ville,
                                    String telephone, String emailPerso) {
        verifierAccesModification(employeId, HabilitationDossier.Rubrique.COORDONNEES);
        if (nombreEnfants != null && nombreEnfants < 0
                || longueur(situationFamiliale) > 50 || longueur(nationalite) > 100
                || longueur(adresse) > 4000 || longueur(ville) > 100
                || longueur(numeroPieceIdentite) > 50
                || longueur(telephone) > 20 || longueur(emailPerso) > 150) {
            throw new RegleMetierException("Les coordonnées dépassent les limites autorisées");
        }
        Employe employe = trouverEmploye(employeId);
        EmployeInfo info = infoRepo.findByEmployeId(employeId).orElseGet(EmployeInfo::new);
        String ancienEtat = resumeCoordonnees(info);
        info.setEmploye(employe);
        info.setSituationFamiliale(vider(situationFamiliale));
        info.setNombreEnfants(nombreEnfants);
        info.setNationalite(vider(nationalite));
        info.setNumeroPieceIdentite(vider(numeroPieceIdentite));
        info.setAdresse(vider(adresse));
        info.setVille(vider(ville));
        info.setTelephone(vider(telephone));
        info.setEmailPerso(vider(emailPerso));
        infoRepo.save(info);
        String nouvelEtat = resumeCoordonnees(info);
        enregistrerAcces(employe, HabilitationDossier.Rubrique.COORDONNEES,
                AccesDossierLog.Action.MODIFICATION);
        journal.enregistrer("DOSSIER_EMPLOYE", employeId, "MODIFIER_COORDONNEES",
                ancienEtat, nouvelEtat, null);
    }

    public void ajouterContact(Long employeId, String nom, String lienParente, String telephone) {
        verifierAccesModification(employeId, HabilitationDossier.Rubrique.COORDONNEES);
        if (nom == null || nom.isBlank() || longueur(nom) > 100
                || lienParente == null || lienParente.isBlank() || longueur(lienParente) > 50
                || telephone == null || telephone.isBlank() || longueur(telephone) > 20) {
            throw new RegleMetierException("Les informations du contact d'urgence sont invalides");
        }
        Employe employe = trouverEmploye(employeId);
        List<ContactUrgence> contacts = contactRepo.findByEmployeIdOrderByOrdre(employeId);
        ContactUrgence contact = new ContactUrgence();
        contact.setEmploye(employe);
        contact.setNom(nom.trim());
        contact.setLienParente(lienParente.trim());
        contact.setTelephone(telephone.trim());
        contact.setOrdre(contacts.stream().mapToInt(ContactUrgence::getOrdre).max().orElse(0) + 1);
        contact = contactRepo.save(contact);
        enregistrerAcces(employe, HabilitationDossier.Rubrique.COORDONNEES,
                AccesDossierLog.Action.MODIFICATION);
        journal.enregistrer("CONTACT_URGENCE", contact.getId(), "CREER", null,
                contact.getNom() + " / " + contact.getLienParente() + " / " + contact.getTelephone(),
                employe.getMatricule());
    }

    public void supprimerContact(Long employeId, Long contactId) {
        verifierAccesModification(employeId, HabilitationDossier.Rubrique.COORDONNEES);
        ContactUrgence contact = contactRepo.findById(contactId)
                .filter(c -> c.getEmploye().getId().equals(employeId))
                .orElseThrow(() -> new RegleMetierException("Contact d'urgence introuvable"));
        String ancienEtat = contact.getNom() + " / " + contact.getLienParente() + " / " + contact.getTelephone();
        contactRepo.delete(contact);
        enregistrerAcces(contact.getEmploye(), HabilitationDossier.Rubrique.COORDONNEES,
                AccesDossierLog.Action.MODIFICATION);
        journal.enregistrer("CONTACT_URGENCE", contactId, "SUPPRIMER", ancienEtat, null,
                contact.getEmploye().getMatricule());
    }

    @Transactional(readOnly = true)
    public List<HabilitationDossier> habilitations() {
        exigerRole("ADMIN");
        return habilitationRepo.findAll().stream()
                .sorted(Comparator.comparing(HabilitationDossier::getRole)
                        .thenComparing(HabilitationDossier::getRubrique))
                .toList();
    }

    public void modifierHabilitation(String role, HabilitationDossier.Rubrique rubrique,
                                     HabilitationDossier.NiveauAcces niveau) {
        exigerRole("ADMIN");
        if (role == null || !List.of("RH", "FINANCE", "DIRECTION", "MANAGER", "EMPLOYE", "ADMIN")
                .contains(role) || rubrique == null || niveau == null) {
            throw new RegleMetierException("Habilitation invalide");
        }
        HabilitationDossier habilitation = habilitationRepo.findByRoleAndRubrique(role, rubrique.name())
                .orElseGet(HabilitationDossier::new);
        String ancien = habilitation.getId() == null ? null : habilitation.getNiveau().name();
        habilitation.setRole(role);
        habilitation.setRubrique(rubrique.name());
        habilitation.setNiveau(niveau);
        habilitation = habilitationRepo.save(habilitation);
        journal.enregistrer("HABILITATION_DOSSIER", habilitation.getId(), "MODIFIER",
                ancien, niveau.name(), role + "/" + rubrique.name());
    }

    @Transactional(readOnly = true)
    public List<AccesDossierLog> auditEmploye(Long employeId) {
        exigerRole("RH", "ADMIN");
        if (!employeRepo.existsById(employeId)) {
            throw new RegleMetierException("Employé introuvable");
        }
        return accesLogRepo.findByEmployeIdOrderByDateHeureDesc(employeId);
    }

    @Transactional(readOnly = true)
    public List<Contrat> contratsAlaDate(Long employeId, LocalDate date) {
        verifierAcces(employeId, HabilitationDossier.Rubrique.CONTRAT_SALAIRE);
        return contratRepo.findByEmployeIdOrderByDateDebut(employeId).stream()
                .filter(c -> !c.getDateDebut().isAfter(date)
                        && (c.getDateFin() == null || !c.getDateFin().isBefore(date)))
                .toList();
    }

    public List<EvenementCarriere> carriere(Long employeId) {
        Employe employe = trouverEmploye(employeId);
        verifierAcces(employeId, HabilitationDossier.Rubrique.IDENTITE);
        enregistrerAcces(employe, HabilitationDossier.Rubrique.IDENTITE,
                AccesDossierLog.Action.LECTURE);
        var contrats = access.peutVoir(employeId, HabilitationDossier.Rubrique.CONTRAT_SALAIRE)
                ? contratRepo.findByEmployeIdOrderByDateDebut(employeId).stream()
                .map(c -> new EvenementCarriere(c.getDateDebut(), c.getDateFin(), "CONTRAT",
                        c.getTypeContrat().getLibelle(), c.getNumero(),
                        c.getSalaireBase() == null ? null : c.getSalaireBase().toPlainString()))
                .toList()
                : List.<EvenementCarriere>of();
        if (access.peutVoir(employeId, HabilitationDossier.Rubrique.CONTRAT_SALAIRE)) {
            enregistrerAcces(employe, HabilitationDossier.Rubrique.CONTRAT_SALAIRE,
                    AccesDossierLog.Action.LECTURE);
        }
        var affectations = access.peutVoir(employeId, HabilitationDossier.Rubrique.TEMPS)
                ? affectationRepo.findByEmployeIdOrderByDateDebutDesc(employeId).stream()
                .map(a -> new EvenementCarriere(a.getDateDebut(), a.getDateFin(), "AFFECTATION",
                        a.getPoste().getIntitule(), a.getPoste().getDepartement().getNom(), null))
                .toList()
                : List.<EvenementCarriere>of();
        if (access.peutVoir(employeId, HabilitationDossier.Rubrique.TEMPS)) {
            enregistrerAcces(employe, HabilitationDossier.Rubrique.TEMPS,
                    AccesDossierLog.Action.LECTURE);
        }
        return java.util.stream.Stream.concat(contrats.stream(), affectations.stream())
                .sorted(Comparator.comparing(EvenementCarriere::dateDebut).reversed())
                .toList();
    }

    public EtatDossierHistorique etatAlaDate(Long employeId, LocalDate date) {
        Employe employe = trouverEmploye(employeId);
        verifierAcces(employeId, HabilitationDossier.Rubrique.IDENTITE);
        var affectation = affectationRepo.findAffectationsActivesPourEmploye(employeId, date)
                .stream().findFirst().orElse(null);
        boolean contratsAutorises = access.peutVoir(employeId, HabilitationDossier.Rubrique.CONTRAT_SALAIRE);
        boolean tempsAutorise = access.peutVoir(employeId, HabilitationDossier.Rubrique.TEMPS);
        boolean congesAutorises = access.peutVoir(employeId, HabilitationDossier.Rubrique.CONGES);

        List<ContratHistorique> contrats = contratsAutorises
                ? contratsAlaDate(employeId, date).stream()
                .map(c -> new ContratHistorique(c.getNumero(), c.getTypeContrat().getLibelle(),
                        c.getDateDebut(), c.getDateFin(), c.getSalaireBase()))
                .toList()
                : List.of();
        EmployeRegime regime = tempsAutorise
                ? regimeRepo.trouverRegimeActif(employeId, date).orElse(null) : null;
        List<AbsenceHistorique> absences = congesAutorises
                ? absenceRepo.findByEmployeIdAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                        employeId, date, date).stream()
                .map(a -> new AbsenceHistorique(a.getNature().name(),
                        a.getTypeConge() == null ? null : a.getTypeConge().getLibelle(),
                        a.getDateDebut(), a.getDateFin(), a.getNbJours(),
                        a.getStatutJustificatif().name()))
                .toList()
                : List.of();
        List<SoldeCongeHistorique> soldes = congesAutorises
                ? soldeRepo.findByEmployeIdOrderByAnneeDesc(employeId).stream()
                .filter(s -> s.getAnnee() <= date.getYear())
                .map(s -> soldeHistorique(s, date))
                .toList()
                : List.of();

        boolean horsPeriodeEmploi = employe.getDateEmbauche() != null
                && date.isBefore(employe.getDateEmbauche());
        var statutHistorique = historiqueStatutRepo.trouverAlaDate(employeId, date);
        String statut = horsPeriodeEmploi ? "HORS_PERIODE"
                : statutHistorique.map(h -> h.getStatut().name()).orElse("HISTORIQUE_INDISPONIBLE");
        var managerHistorique = historiqueManagerRepo.trouverAlaDate(employeId, date);
        String manager = managerHistorique.flatMap(h -> java.util.Optional.ofNullable(h.getManager()))
                .map(m -> m.getPrenom() + " " + m.getNom()).orElse(null);
        boolean managerHistoriqueDisponible = managerHistorique.isPresent();

        enregistrerAcces(employe, HabilitationDossier.Rubrique.IDENTITE,
                AccesDossierLog.Action.LECTURE);
        if (contratsAutorises) enregistrerAcces(employe,
                HabilitationDossier.Rubrique.CONTRAT_SALAIRE, AccesDossierLog.Action.LECTURE);
        if (tempsAutorise) enregistrerAcces(employe,
                HabilitationDossier.Rubrique.TEMPS, AccesDossierLog.Action.LECTURE);
        if (congesAutorises) enregistrerAcces(employe,
                HabilitationDossier.Rubrique.CONGES, AccesDossierLog.Action.LECTURE);

        return new EtatDossierHistorique(date,
                affectation == null ? null : affectation.getPoste().getIntitule(),
                affectation == null ? null : affectation.getPoste().getDepartement().getNom(),
                manager, managerHistoriqueDisponible, statutHistorique.isPresent(),
                contratsAutorises, contrats,
                tempsAutorise, regime == null ? null : regime.getRegime().getLibelle(),
                congesAutorises, absences, soldes, statut);
    }

    public ComparaisonDossier comparer(Long employeId, LocalDate dateAvant, LocalDate dateApres) {
        if (dateAvant == null || dateApres == null || !dateAvant.isBefore(dateApres)) {
            throw new RegleMetierException("Choisissez deux dates valides dans l'ordre chronologique");
        }
        EtatDossierHistorique avant = etatAlaDate(employeId, dateAvant);
        EtatDossierHistorique apres = etatAlaDate(employeId, dateApres);
        List<DifferenceDossier> differences = new ArrayList<>();
        ajouterDifference(differences, "Poste", avant.poste(), apres.poste(), null);
        ajouterDifference(differences, "Département", avant.departement(), apres.departement(), null);
        if (avant.managerHistoriqueDisponible() && apres.managerHistoriqueDisponible()) {
            ajouterDifference(differences, "Manager", avant.manager(), apres.manager(), null);
        }
        if (avant.statutHistoriqueDisponible() && apres.statutHistoriqueDisponible()) {
            ajouterDifference(differences, "Statut", avant.statut(), apres.statut(), null);
        }
        if (avant.contratsAutorises() && apres.contratsAutorises()) {
            String contratAvant = avant.contrats().stream().map(ContratHistorique::type)
                    .findFirst().orElse(null);
            String contratApres = apres.contrats().stream().map(ContratHistorique::type)
                    .findFirst().orElse(null);
            ajouterDifference(differences, "Type de contrat", contratAvant, contratApres, null);
            BigDecimal salaireAvant = avant.contrats().stream().map(ContratHistorique::salaire)
                    .filter(java.util.Objects::nonNull).findFirst().orElse(null);
            BigDecimal salaireApres = apres.contrats().stream().map(ContratHistorique::salaire)
                    .filter(java.util.Objects::nonNull).findFirst().orElse(null);
            if (salaireAvant != null && salaireApres != null) {
                BigDecimal variation = salaireAvant.signum() == 0 ? null
                        : salaireApres.subtract(salaireAvant)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(salaireAvant.abs(), 2, java.math.RoundingMode.HALF_UP);
                ajouterDifference(differences, "Salaire de base",
                        salaireAvant.toPlainString(), salaireApres.toPlainString(), variation);
            }
        }
        if (avant.tempsAutorise() && apres.tempsAutorise()) {
            ajouterDifference(differences, "Régime de travail", avant.regime(), apres.regime(), null);
        }
        return new ComparaisonDossier(avant, apres, differences);
    }

    private void ajouterDifference(List<DifferenceDossier> differences, String champ,
                                  String avant, String apres, BigDecimal variation) {
        if (!java.util.Objects.equals(avant, apres)) {
            differences.add(new DifferenceDossier(champ, avant, apres, variation));
        }
    }

    private SoldeCongeHistorique soldeHistorique(SoldeConge solde, LocalDate date) {
        List<MouvementSolde> mouvements = mouvementRepo
                .findBySoldeIdAndDateMouvementLessThanEqualOrderByDateMouvementDescIdDesc(
                        solde.getId(), date);
        BigDecimal montant = mouvements.isEmpty()
                ? solde.getSoldeInitial()
                : mouvements.get(0).getSoldeApres();
        return new SoldeCongeHistorique(solde.getTypeConge().getLibelle(), solde.getAnnee(), montant);
    }

    private void verifierAcces(Long employeId, HabilitationDossier.Rubrique rubrique) {
        if (!access.peutVoir(employeId, rubrique)) {
            throw new RegleMetierException("Vous n'avez pas accès à cette rubrique du dossier");
        }
    }

    private void verifierAccesModification(Long employeId, HabilitationDossier.Rubrique rubrique) {
        if (!access.peutModifier(employeId, rubrique)) {
            throw new RegleMetierException("Vous n'êtes pas autorisé à modifier cette rubrique");
        }
    }

    private Employe trouverEmploye(Long employeId) {
        return employeRepo.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
    }

    private void enregistrerAcces(Employe employe, HabilitationDossier.Rubrique rubrique,
                                  AccesDossierLog.Action action) {
        Utilisateur utilisateur = utilisateurRepo.findById(utilisateurCourant.getId())
                .orElseThrow(() -> new RegleMetierException("Utilisateur courant introuvable"));
        AccesDossierLog log = new AccesDossierLog();
        log.setUtilisateur(utilisateur);
        log.setEmploye(employe);
        log.setRubrique(rubrique.name());
        log.setAction(action);
        log.setDateHeure(LocalDateTime.now());
        accesLogRepo.save(log);
    }

    private void exigerRole(String... roles) {
        String roleCourant = utilisateurCourant.getRole();
        if (!List.of(roles).contains(roleCourant)) {
            throw new RegleMetierException("Action réservée aux rôles " + String.join(", ", roles));
        }
    }

    private boolean contient(String valeur, String terme) {
        return valeur != null && valeur.toLowerCase(Locale.ROOT).contains(terme);
    }

    private int longueur(String valeur) {
        return valeur == null ? 0 : valeur.length();
    }

    private String vider(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }

    private String resumeCoordonnees(EmployeInfo info) {
        return "situation=" + info.getSituationFamiliale()
                + ";enfants=" + info.getNombreEnfants()
                + ";nationalite=" + info.getNationalite()
                + ";pieceIdentite=" + info.getNumeroPieceIdentite()
                + ";adresse=" + info.getAdresse()
                + ";ville=" + info.getVille()
                + ";telephone=" + info.getTelephone()
                + ";email=" + info.getEmailPerso();
    }

    public record FicheDossier(Employe employe, EmployeInfo info, List<ContactUrgence> contacts,
                               List<Contrat> contrats, List<Affectation> affectations,
                               boolean coordonneesVisibles, boolean coordonneesModifiables,
                               boolean contratsVisibles, boolean documentsVisibles,
                               boolean tempsVisible) {
    }

    public record DossierLigne(Employe employe, int completude) {
    }

    public record EvenementCarriere(LocalDate dateDebut, LocalDate dateFin, String type,
                                    String libelle, String detail, String valeurConfidentielle) {
    }

    public record ContratHistorique(String numero, String type, LocalDate dateDebut,
                                    LocalDate dateFin, BigDecimal salaire) {
    }

    public record AbsenceHistorique(String nature, String typeConge, LocalDate dateDebut,
                                    LocalDate dateFin, BigDecimal nombreJours, String justificatif) {
    }

    public record SoldeCongeHistorique(String type, Integer annee, BigDecimal solde) {
    }

    public record EtatDossierHistorique(LocalDate date, String poste, String departement, String manager,
                                        boolean managerHistoriqueDisponible, boolean statutHistoriqueDisponible,
                                        boolean contratsAutorises,
                                        List<ContratHistorique> contrats, boolean tempsAutorise, String regime,
                                        boolean congesAutorises, List<AbsenceHistorique> absences,
                                        List<SoldeCongeHistorique> soldes, String statut) {
    }

    public record DifferenceDossier(String champ, String avant, String apres,
                                    BigDecimal variationPourcent) {
    }

    public record ComparaisonDossier(EtatDossierHistorique avant, EtatDossierHistorique apres,
                                     List<DifferenceDossier> differences) {
    }
}
