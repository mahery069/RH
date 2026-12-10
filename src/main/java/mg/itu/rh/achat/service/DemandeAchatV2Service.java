package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.model.DemandeAchatV2.Statut;
import mg.itu.rh.achat.model.LigneDemandeAchatV2;
import mg.itu.rh.achat.port.DispatchService;
import mg.itu.rh.achat.port.StockQueryPort;
import mg.itu.rh.achat.repository.DemandeAchatV2Repository;
import mg.itu.rh.achat.repository.LigneDemandeAchatV2Repository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.model.CentreCout;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.port.BudgetPort;
import mg.itu.rh.socle.repository.CentreCoutRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.socle.service.ApprobationService;
import mg.itu.rh.socle.service.NumerotationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.util.*;

/**
 * Module 1 : Demande d'achat et workflow d'approbation.
 * BROUILLON -> SOUMISE -> APPROUVEE | REJETEE -> SERVIE_PAR_STOCK | EN_CONSULTATION -> COMMANDEE -> CLOTUREE ; ANNULEE avant commande.
 * Chaque transition : journal + notification du prochain acteur dans la meme transaction, puis mise a jour en direct (SSE).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DemandeAchatV2Service {

    public static final String TYPE_DOC = "DA";
    private static final String ENTITE = "DEMANDE_ACHAT";
    /** Role des etapes "chef hierarchique du demandeur". */
    public static final String ROLE_CHEF = "MANAGER";

    private final DemandeAchatV2Repository daRepo;
    private final LigneDemandeAchatV2Repository ligneRepo;
    private final NumerotationService numerotationService;
    private final ApprobationService approbationService;
    private final BudgetPort budgetPort;

    // Dependances "socle" : optionnelles pour garder le service testable en unitaire
    @Autowired(required = false) private JournalService journal;
    @Autowired(required = false) private NotificationService notifications;
    @Autowired(required = false) private UtilisateurCourant courant;
    @Autowired(required = false) private UtilisateurRepository utilisateurRepo;
    @Autowired(required = false) private EmployeRepository employeRepo;
    @Autowired(required = false) private CentreCoutRepository centreCoutRepo;
    @Autowired(required = false) private StockQueryPort stockQuery;
    @Autowired(required = false) private DispatchService dispatchService;
    @Autowired(required = false) private EmailService emailService;
    @Autowired(required = false) private JetonApprobationService jetons;
    @Autowired(required = false) private DaFluxService flux;
    @Autowired(required = false) private mg.itu.rh.conge.port.AbsencePort absencePort;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl = "http://localhost:8080";

    /** Destinataire(s) de demo supplementaire(s) des e-mails d'approbation (separes par des virgules). */
    @Value("${app.achat.email-approbateurs:}")
    private String emailsDemo = "";

    // ------------------------------------------------------------------ creation / modification

    @Transactional
    public DemandeAchatV2 creer(DemandeAchatV2 da, List<LigneDemandeAchatV2> lignes) {
        if (da.getIdDemandeur() == null && courant != null) {
            da.setIdDemandeur(courant.getId());
        }
        verifierNature(da.getNature());
        valider(da, lignes);
        completerDepartement(da);
        da.setMontantEstime(total(lignes));
        da.setReference(numerotationService.genererNumero(TYPE_DOC));
        da.setStatut(Statut.BROUILLON);
        for (LigneDemandeAchatV2 l : lignes) {
            da.addLigne(l);
        }
        DemandeAchatV2 saved = daRepo.save(da);
        for (LigneDemandeAchatV2 l : saved.getLignes()) {
            l.setIdDa(saved.getId());
        }
        journaliser(saved.getId(), "CREATION", null, Statut.BROUILLON, saved.getReference());
        return saved;
    }

    /** Modification possible tant que la DA est en BROUILLON (creation ou apres renvoi). */
    @Transactional
    public DemandeAchatV2 modifier(Long id, DemandeAchatV2 donnees, List<LigneDemandeAchatV2> lignes) {
        DemandeAchatV2 da = charger(id);
        verifierProprietaire(da);
        if (da.getStatut() != Statut.BROUILLON) {
            throw new IllegalStateException("Seule une demande en brouillon est modifiable (statut actuel : " + da.getStatut() + ").");
        }
        verifierNature(donnees.getNature());
        valider(donnees, lignes);
        da.setIdCentreCout(donnees.getIdCentreCout());
        da.setNature(donnees.getNature());
        da.setUrgence(donnees.getUrgence());
        da.setJustification(donnees.getJustification());
        da.setDateSouhaitee(donnees.getDateSouhaitee());
        completerDepartement(da);
        da.getLignes().clear();
        for (LigneDemandeAchatV2 l : lignes) {
            da.addLigne(l);
            l.setIdDa(da.getId());
        }
        da.setMontantEstime(total(lignes));
        journaliser(id, "MODIFICATION", Statut.BROUILLON, Statut.BROUILLON, null);
        return daRepo.save(da);
    }

    // ------------------------------------------------------------------ workflow

    @Transactional
    public DemandeAchatV2 soumettre(Long idDA) {
        DemandeAchatV2 da = charger(idDA);
        verifierProprietaire(da);
        if (da.getStatut() != Statut.BROUILLON) {
            throw new IllegalStateException("Seule une demande en brouillon peut être soumise");
        }
        valider(da, da.getLignes());

        if (da.getIdCentreCout() != null && da.getMontantEstime() != null
                && !budgetPort.verifierDisponibilite(da.getIdCentreCout(), Year.now().getValue(), da.getMontantEstime())) {
            throw new IllegalStateException("Budget insuffisant pour cette demande : disponible "
                    + budgetPort.getBudgetDisponible(da.getIdCentreCout(), Year.now().getValue()) + " Ar.");
        }

        // Un nouveau circuit a chaque soumission (l'historique des renvois reste dans le journal)
        approbationService.reinitialiserWorkflow(TYPE_DOC, idDA);
        List<ApprovalStep> etapes = approbationService.initialiserWorkflow(TYPE_DOC, idDA, da.getMontantEstime());

        da.setStatut(Statut.SOUMISE);
        DemandeAchatV2 saved = daRepo.save(da);
        journaliser(idDA, "SOUMISSION", Statut.BROUILLON, Statut.SOUMISE,
                etapes.size() + " niveau(x) de validation, montant " + da.getMontantEstime() + " Ar");
        notifierProchain(saved);
        publier(idDA);
        return saved;
    }

    /** Approbation par l'utilisateur connecte. */
    @Transactional
    public DemandeAchatV2 approuver(Long idDA, String commentaire) {
        return approuver(idDA, idCourant(), roleCourant(), commentaire);
    }

    @Transactional
    public DemandeAchatV2 approuver(Long idDA, Long idApprobateur, String role, String commentaire) {
        DemandeAchatV2 da = charger(idDA);
        ApprovalStep etape = etapeCourante(da);
        verifierDroit(da, etape, idApprobateur, role);

        approbationService.approuver(etape.getId(), idApprobateur, commentaire);
        journaliser(idDA, "APPROBATION_N" + etape.getLevel(), Statut.SOUMISE, Statut.SOUMISE,
                etape.getRoleRequis() + (commentaire == null || commentaire.isBlank() ? "" : " : " + commentaire));

        if (approbationService.estApprouve(TYPE_DOC, idDA)) {
            da.setStatut(Statut.APPROUVEE);
            if (da.getIdCentreCout() != null && da.getMontantEstime() != null) {
                budgetPort.reserverBudget(da.getIdCentreCout(), Year.now().getValue(), da.getMontantEstime());
            }
            journaliser(idDA, "APPROUVEE", Statut.SOUMISE, Statut.APPROUVEE, "Toutes les validations obtenues");
            notifierDemandeur(da, "Votre demande " + da.getReference() + " est approuvée.");
            notifierRole("ACHETEUR", "DA " + da.getReference() + " approuvée : contrôle de disponibilité en stock à faire.", da);
        } else {
            notifierProchain(da);
        }
        DemandeAchatV2 saved = daRepo.save(da);
        publier(idDA);
        return saved;
    }

    @Transactional
    public DemandeAchatV2 rejeter(Long idDA, String motif) {
        return rejeter(idDA, idCourant(), roleCourant(), motif);
    }

    @Transactional
    public DemandeAchatV2 rejeter(Long idDA, Long idApprobateur, String role, String motif) {
        if (motif == null || motif.trim().isEmpty()) {
            throw new IllegalArgumentException("Un motif est obligatoire pour un rejet");
        }
        DemandeAchatV2 da = charger(idDA);
        ApprovalStep etape = etapeCourante(da);
        verifierDroit(da, etape, idApprobateur, role);

        approbationService.rejeter(etape.getId(), idApprobateur, motif);
        da.setStatut(Statut.REJETEE);
        journaliser(idDA, "REJET_N" + etape.getLevel(), Statut.SOUMISE, Statut.REJETEE, motif);
        notifierDemandeur(da, "Votre demande " + da.getReference() + " a été rejetée : " + motif);
        DemandeAchatV2 saved = daRepo.save(da);
        publier(idDA);
        return saved;
    }

    /** Renvoi pour correction : la DA repasse en BROUILLON, le demandeur la modifie et la resoumet. */
    @Transactional
    public DemandeAchatV2 renvoyer(Long idDA, String motif) {
        if (motif == null || motif.trim().isEmpty()) {
            throw new IllegalArgumentException("Un motif est obligatoire pour un renvoi");
        }
        Long idApprobateur = idCourant();
        DemandeAchatV2 da = charger(idDA);
        ApprovalStep etape = etapeCourante(da);
        verifierDroit(da, etape, idApprobateur, roleCourant());

        approbationService.renvoyer(etape.getId(), idApprobateur, motif);
        da.setStatut(Statut.BROUILLON);
        journaliser(idDA, "RENVOI_N" + etape.getLevel(), Statut.SOUMISE, Statut.BROUILLON, motif);
        notifierDemandeur(da, "Votre demande " + da.getReference() + " vous est renvoyée pour correction : " + motif);
        DemandeAchatV2 saved = daRepo.save(da);
        publier(idDA);
        return saved;
    }

    @Transactional
    public DemandeAchatV2 annuler(Long idDA) {
        DemandeAchatV2 da = charger(idDA);
        verifierProprietaire(da);
        Statut avant = da.getStatut();
        if (avant == Statut.COMMANDEE || avant == Statut.CLOTUREE || avant == Statut.ANNULEE
                || avant == Statut.REJETEE || avant == Statut.SERVIE_PAR_STOCK) {
            throw new IllegalStateException("Une demande au statut " + avant + " ne peut plus être annulée");
        }
        if ((avant == Statut.APPROUVEE || avant == Statut.EN_CONSULTATION)
                && da.getIdCentreCout() != null && da.getMontantEstime() != null) {
            budgetPort.libererReservation(da.getIdCentreCout(), Year.now().getValue(), montantRestant(da));
        }
        da.setStatut(Statut.ANNULEE);
        // Les etapes encore en attente n'ont plus d'objet
        approbationService.getEtapesEnAttente(TYPE_DOC, idDA).forEach(s -> approbationService.renvoyer(s.getId(), idCourant(), "DA annulée"));
        journaliser(idDA, "ANNULATION", avant, Statut.ANNULEE, null);
        DemandeAchatV2 saved = daRepo.save(da);
        publier(idDA);
        return saved;
    }

    /**
     * Controle de disponibilite par l'acheteur (StockQueryPort, M5) :
     * ligne servie par le stock si possible, dispatch partiel possible (ex. 6 en stock, 4 a acheter).
     * Tout servi -> SERVIE_PAR_STOCK ; sinon EN_CONSULTATION (lignes a acheter transmises a M2).
     */
    @Transactional
    public DemandeAchatV2 dispatchStock(Long idDA) {
        String role = roleCourant();
        if (role != null && !Set.of("ACHETEUR", "MAGASINIER", "ADMIN").contains(role)) {
            throw new IllegalStateException("Seul l'acheteur ou le magasinier contrôle la disponibilité en stock.");
        }
        DemandeAchatV2 da = charger(idDA);
        if (da.getStatut() != Statut.APPROUVEE) {
            throw new IllegalStateException("Seule une demande approuvée peut être traitée par le service achat");
        }

        Map<Long, BigDecimal> aSortir = new LinkedHashMap<>();
        BigDecimal montantServi = BigDecimal.ZERO;
        boolean resteAAcheter = false;
        for (LigneDemandeAchatV2 l : da.getLignes()) {
            BigDecimal dispo = (l.getIdArticle() != null && stockQuery != null)
                    ? stockQuery.disponible(l.getIdArticle(), null) : BigDecimal.ZERO;
            BigDecimal servie = dispo.min(l.getQuantite()).max(BigDecimal.ZERO);
            BigDecimal reste = l.getQuantite().subtract(servie);
            l.setQteDispatchee(servie);
            l.setQteAcheter(reste);
            if (servie.signum() > 0) {
                aSortir.merge(l.getIdArticle(), servie, BigDecimal::add);
                if (l.getPrixEstime() != null) montantServi = montantServi.add(servie.multiply(l.getPrixEstime()));
            }
            if (reste.signum() > 0) {
                resteAAcheter = true;
                l.setStatutLigne(servie.signum() > 0 ? "PARTIELLEMENT_SERVIE" : "A_ACHETER");
            } else {
                l.setStatutLigne("SERVIE");
            }
        }
        if (!aSortir.isEmpty() && dispatchService != null) {
            dispatchService.dispatcher(idDA, aSortir);
        }
        // Le budget n'est engage que pour ce qui sera achete
        if (montantServi.signum() > 0 && da.getIdCentreCout() != null) {
            budgetPort.libererReservation(da.getIdCentreCout(), Year.now().getValue(), montantServi);
        }

        Statut nouveau = resteAAcheter ? Statut.EN_CONSULTATION : Statut.SERVIE_PAR_STOCK;
        da.setStatut(nouveau);
        journaliser(idDA, nouveau == Statut.SERVIE_PAR_STOCK ? "SERVIE_PAR_STOCK" : "TRANSMISE_ACHAT",
                Statut.APPROUVEE, nouveau,
                aSortir.isEmpty() ? "Aucun article disponible en stock" : "Dispatch stock : " + aSortir);
        notifierDemandeur(da, nouveau == Statut.SERVIE_PAR_STOCK
                ? "Votre demande " + da.getReference() + " est servie par le stock."
                : "Votre demande " + da.getReference() + " part en consultation fournisseurs.");
        DemandeAchatV2 saved = daRepo.save(da);
        publier(idDA);
        return saved;
    }

    // ------------------------------------------------------------------ lecture

    @Transactional(readOnly = true)
    public DemandeAchatV2 findById(Long id) {
        DemandeAchatV2 da = daRepo.findById(id).orElse(null);
        if (da != null) da.getLignes().size();
        return da;
    }

    public List<DemandeAchatV2> findAll() {
        return daRepo.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "id"));
    }

    public List<DemandeAchatV2> findSoumisesEnAttente() {
        return daRepo.findSoumisesEnAttente();
    }

    public List<DemandeAchatV2> findByIdDemandeur(Long idDemandeur) {
        return daRepo.findByIdDemandeur(idDemandeur);
    }

    /** "Mes validations" : DA dont l'etape courante attend le role de l'utilisateur (et pas creees par lui). */
    @Transactional(readOnly = true)
    public List<DemandeAchatV2> mesValidations() {
        Long moi = idCourant();
        String role = roleCourant();
        List<DemandeAchatV2> res = new ArrayList<>();
        for (ApprovalStep s : approbationService.getEtapesCourantesPourRole(TYPE_DOC, role)) {
            daRepo.findById(s.getDocumentId())
                    .filter(da -> da.getStatut() == Statut.SOUMISE)
                    .filter(da -> !Objects.equals(da.getIdDemandeur(), moi))
                    .filter(da -> !ROLE_CHEF.equals(s.getRoleRequis()) || "ADMIN".equals(role) || estChefDe(moi, da))
                    .ifPresent(res::add);
        }
        return res;
    }

    /** L'utilisateur connecte peut-il decider de l'etape courante ? (pour afficher les boutons) */
    public boolean peutDecider(DemandeAchatV2 da) {
        if (da.getStatut() != Statut.SOUMISE) return false;
        ApprovalStep etape = approbationService.getEtapeCourante(TYPE_DOC, da.getId());
        if (etape == null) return false;
        try {
            verifierDroit(da, etape, idCourant(), roleCourant());
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public String loginDe(Long idUtilisateur) {
        if (idUtilisateur == null || utilisateurRepo == null) return "—";
        return utilisateurRepo.findById(idUtilisateur).map(Utilisateur::getLogin).orElse("#" + idUtilisateur);
    }

    // ------------------------------------------------------------------ regles

    private void valider(DemandeAchatV2 da, List<LigneDemandeAchatV2> lignes) {
        if (lignes == null || lignes.isEmpty()) {
            throw new IllegalArgumentException("La demande doit contenir au moins une ligne");
        }
        for (LigneDemandeAchatV2 ligne : lignes) {
            if (ligne.getQuantite() == null || ligne.getQuantite().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("La quantité doit être positive");
            }
            if (ligne.getIdArticle() == null && (ligne.getDescriptionLibre() == null || ligne.getDescriptionLibre().isBlank())) {
                throw new IllegalArgumentException("Chaque ligne doit indiquer un article ou une description");
            }
        }
        if (da.getIdCentreCout() == null) {
            throw new IllegalArgumentException("Le centre de coût est obligatoire");
        }
        if (da.getJustification() == null || da.getJustification().trim().isEmpty()) {
            throw new IllegalArgumentException("La justification est obligatoire");
        }
        if (da.getDateSouhaitee() == null) {
            throw new IllegalArgumentException("La date souhaitée est obligatoire");
        }
        if (da.getDateSouhaitee().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La date souhaitée ne peut pas être passée");
        }
        if (da.getNature() == null) {
            throw new IllegalArgumentException("La nature de la demande est obligatoire");
        }
    }

    /** Une DA de matiere premiere ne peut etre creee que par ACHETEUR ou PRODUCTION. */
    private void verifierNature(DemandeAchatV2.Nature nature) {
        String role = roleCourant();
        if (nature == DemandeAchatV2.Nature.MATIERE_PREMIERE && role != null
                && !Set.of("ACHETEUR", "PRODUCTION", "ADMIN").contains(role)) {
            throw new IllegalStateException("Une demande de matière première ne peut être créée que par l'acheteur ou la production.");
        }
    }

    private void verifierProprietaire(DemandeAchatV2 da) {
        Long moi = idCourant();
        if (moi != null && !moi.equals(da.getIdDemandeur()) && !"ADMIN".equals(roleCourant())) {
            throw new IllegalStateException("Seul le demandeur peut effectuer cette action.");
        }
    }

    private void verifierDroit(DemandeAchatV2 da, ApprovalStep etape, Long idApprobateur, String role) {
        if (da.getStatut() != Statut.SOUMISE) {
            throw new IllegalStateException("La demande n'est pas en attente de validation (statut " + da.getStatut() + ").");
        }
        if (idApprobateur != null && idApprobateur.equals(da.getIdDemandeur())) {
            throw new IllegalStateException("Le créateur ne peut pas approuver sa propre demande");
        }
        approbationService.verifierDroitDecision(etape, idApprobateur, role, da.getIdDemandeur());
        if (ROLE_CHEF.equals(etape.getRoleRequis()) && !"ADMIN".equals(role)) {
            Chef chef = chefEffectif(da);
            if (chef != null && !chef.idUtilisateur().equals(idApprobateur)) {
                throw new IllegalStateException("Seul le chef hiérarchique du demandeur valide ce niveau.");
            }
            if (chef != null && chef.delegue()) {
                journaliser(da.getId(), "DELEGATION", da.getStatut(), da.getStatut(),
                        "Chef hiérarchique absent (employé " + chef.idEmployeTitulaire()
                                + ") : validation transmise à son supérieur");
            }
        }
    }

    /**
     * Chef hierarchique : manager de l'employe du demandeur (employe.manager_employe_id).
     * Si le demandeur n'a pas de manager connu, tout MANAGER peut valider.
     */
    boolean estChefDe(Long idUtilisateur, DemandeAchatV2 da) {
        Chef chef = chefEffectif(da);
        return chef == null || chef.idUtilisateur().equals(idUtilisateur);
    }

    /** Chef qui doit valider : titulaire, ou son superieur s'il est absent (AbsencePort) ; delegue=true dans ce cas. */
    record Chef(Long idUtilisateur, boolean delegue, Long idEmployeTitulaire) {}

    Chef chefEffectif(DemandeAchatV2 da) {
        if (utilisateurRepo == null || employeRepo == null || da.getIdDemandeur() == null) return null;
        Long idManager = utilisateurRepo.findById(da.getIdDemandeur())
                .map(Utilisateur::getIdEmploye)
                .flatMap(employeRepo::findById)
                .map(Employe::getManagerEmployeId)
                .orElse(null);
        if (idManager == null) return null;
        Long titulaire = idManager;
        LocalDate today = LocalDate.now();
        for (int i = 0; i < 5 && absencePort != null && absencePort.estAbsent(idManager, today); i++) {
            Long superieur = employeRepo.findById(idManager).map(Employe::getManagerEmployeId).orElse(null);
            if (superieur == null) break;
            idManager = superieur;
        }
        boolean delegue = !idManager.equals(titulaire);
        return utilisateurRepo.findByIdEmploye(idManager)
                .map(u -> new Chef(u.getId(), delegue, titulaire))
                .orElse(null);
    }

    private ApprovalStep etapeCourante(DemandeAchatV2 da) {
        ApprovalStep etape = approbationService.getEtapeCourante(TYPE_DOC, da.getId());
        if (etape == null) {
            throw new IllegalStateException("Aucune étape d'approbation en attente");
        }
        return etape;
    }

    private DemandeAchatV2 charger(Long id) {
        return daRepo.findById(id).orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));
    }

    private BigDecimal total(List<LigneDemandeAchatV2> lignes) {
        return lignes.stream()
                .map(l -> l.getPrixEstime() != null ? l.getPrixEstime().multiply(l.getQuantite()) : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal montantRestant(DemandeAchatV2 da) {
        if (da.getStatut() != Statut.EN_CONSULTATION) return da.getMontantEstime();
        return da.getLignes().stream()
                .map(l -> l.getPrixEstime() == null || l.getQteAcheter() == null ? BigDecimal.ZERO
                        : l.getPrixEstime().multiply(l.getQteAcheter()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void completerDepartement(DemandeAchatV2 da) {
        if (centreCoutRepo != null && da.getIdCentreCout() != null) {
            CentreCout cc = centreCoutRepo.findById(da.getIdCentreCout())
                    .orElseThrow(() -> new IllegalArgumentException("Centre de coût introuvable"));
            if (cc.getDepartement() != null) {
                da.setIdDepartement(cc.getDepartement().getId());
            }
        }
    }

    private Long idCourant() {
        return courant == null ? null : courant.getId();
    }

    private String roleCourant() {
        return courant == null ? null : courant.getRole();
    }

    // ------------------------------------------------------------------ journal, notifications, e-mail, SSE

    private void journaliser(Long id, String action, Statut avant, Statut apres, String commentaire) {
        if (journal != null) {
            journal.enregistrer(ENTITE, id, action, avant == null ? null : avant.name(),
                    apres == null ? null : apres.name(), commentaire);
        }
    }

    private void publier(Long idDA) {
        if (flux != null) flux.publierApresCommit(idDA);
    }

    private String lien(DemandeAchatV2 da) {
        return "/da/" + da.getId();
    }

    private void notifierDemandeur(DemandeAchatV2 da, String message) {
        if (notifications != null) notifications.notifier(da.getIdDemandeur(), message, lien(da));
    }

    private void notifierRole(String role, String message, DemandeAchatV2 da) {
        if (notifications != null) notifications.notifierRole(role, message, lien(da));
    }

    /** Notifie (application + e-mail avec boutons Approuver / Rejeter) les approbateurs de l'etape courante. */
    private void notifierProchain(DemandeAchatV2 da) {
        ApprovalStep etape = approbationService.getEtapeCourante(TYPE_DOC, da.getId());
        if (etape == null || utilisateurRepo == null) return;
        String message = "DA " + da.getReference() + " (" + da.getMontantEstime() + " Ar) à valider — niveau "
                + etape.getLevel() + " (" + etape.getRoleRequis() + ")";

        List<Utilisateur> approbateurs = new ArrayList<>();
        Chef chefNotif = ROLE_CHEF.equals(etape.getRoleRequis()) ? chefEffectif(da) : null;
        Long idChef = chefNotif == null ? null : chefNotif.idUtilisateur();
        if (idChef != null) {
            utilisateurRepo.findById(idChef).ifPresent(approbateurs::add);
        } else {
            approbateurs.addAll(utilisateurRepo.findByRoleCodeAndActifTrue(etape.getRoleRequis()));
        }
        approbateurs.removeIf(u -> u.getId().equals(da.getIdDemandeur()));

        for (Utilisateur u : approbateurs) {
            if (notifications != null) notifications.notifier(u.getId(), message, lien(da));
            String email = emailDe(u);
            if (email != null) envoyerEmailApprobation(da, etape, u, email);
        }
        if (!emailsDemo.isBlank() && !approbateurs.isEmpty()) {
            for (String e : emailsDemo.split(",")) {
                envoyerEmailApprobation(da, etape, approbateurs.get(0), e.trim());
            }
        }
    }

    private String emailDe(Utilisateur u) {
        if (employeRepo == null || u.getIdEmploye() == null) return null;
        return employeRepo.findById(u.getIdEmploye()).map(Employe::getEmail)
                .filter(e -> e != null && !e.isBlank()).orElse(null);
    }

    private void envoyerEmailApprobation(DemandeAchatV2 da, ApprovalStep etape, Utilisateur approbateur, String email) {
        if (emailService == null || jetons == null) return;
        String ok = baseUrl + "/approbation/email?t=" + jetons.generer(etape.getId(), "APPROUVE", approbateur.getId());
        String ko = baseUrl + "/approbation/email?t=" + jetons.generer(etape.getId(), "REJETE", approbateur.getId());
        StringBuilder lignes = new StringBuilder();
        for (LigneDemandeAchatV2 l : da.getLignes()) {
            lignes.append("<tr><td style='padding:4px 8px;border-bottom:1px solid #eee'>")
                    .append(esc(l.getDescriptionLibre())).append("</td><td style='padding:4px 8px;text-align:right;border-bottom:1px solid #eee'>")
                    .append(l.getQuantite().stripTrailingZeros().toPlainString()).append("</td><td style='padding:4px 8px;text-align:right;border-bottom:1px solid #eee'>")
                    .append(l.getPrixEstime() == null ? "—" : l.getPrixEstime().toPlainString() + " Ar").append("</td></tr>");
        }
        String html = """
                <div style="font-family:Arial,sans-serif;max-width:560px;margin:auto;color:#222">
                  <h2 style="color:#381A3C">Demande d'achat %s à valider</h2>
                  <p>Bonjour %s, une demande d'achat attend votre validation (niveau %d — %s).</p>
                  <p><b>Montant estimé :</b> %s Ar<br><b>Urgence :</b> %s<br><b>Date souhaitée :</b> %s<br><b>Justification :</b> %s</p>
                  <table style="border-collapse:collapse;width:100%%;font-size:14px">
                    <tr style="background:#f4f0f5"><th align="left" style="padding:4px 8px">Article</th><th style="padding:4px 8px">Qté</th><th style="padding:4px 8px">Prix u.</th></tr>
                    %s
                  </table>
                  <p style="margin:28px 0">
                    <a href="%s" style="background:#1f8a4c;color:#fff;padding:12px 22px;border-radius:6px;text-decoration:none;font-weight:bold">Approuver</a>
                    &nbsp;&nbsp;
                    <a href="%s" style="background:#c0392b;color:#fff;padding:12px 22px;border-radius:6px;text-decoration:none;font-weight:bold">Rejeter</a>
                  </p>
                  <p style="font-size:12px;color:#777">Lien personnel, à usage unique, valable %d h.</p>
                </div>
                """.formatted(esc(da.getReference()), esc(approbateur.getLogin()), etape.getLevel(), esc(etape.getRoleRequis()),
                da.getMontantEstime(), da.getUrgence(), da.getDateSouhaitee(), esc(da.getJustification()),
                lignes, ok, ko, 48);
        emailService.envoyerHtml(email, "[Achats] Validation de la DA " + da.getReference(), html);
        log.info("Lien d'approbation e-mail pour {} ({}) : {}", approbateur.getLogin(), da.getReference(), ok);
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
