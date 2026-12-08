package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.DocumentEmploye;
import mg.itu.rh.contrat.model.DocumentEmploye.StatutDocumentEmploye;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.TypeDocumentAdmin;
import mg.itu.rh.contrat.repository.DocumentEmployeRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.contrat.repository.TypeDocumentAdminRepository;
import mg.itu.rh.dossier.model.AccesDossierLog;
import mg.itu.rh.dossier.model.HabilitationDossier;
import mg.itu.rh.dossier.port.DossierAccessPort;
import mg.itu.rh.dossier.repository.AccesDossierLogRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentAdministratifService {

    private final DocumentEmployeRepository documentRepo;
    private final TypeDocumentAdminRepository typeRepo;
    private final EmployeRepository employeRepo;
    private final DocumentService fichierService;
    private final DocumentArchivageService archivageService;
    private final DossierAccessPort dossierAccess;
    private final AccesDossierLogRepository accesLogRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final UtilisateurCourant utilisateurCourant;
    private final JournalService journal;
    private final NotificationService notifications;

    @Transactional(readOnly = true)
    public List<TypeDocumentAdmin> types() {
        return typeRepo.findAll().stream()
                .sorted(java.util.Comparator.comparing(TypeDocumentAdmin::getLibelle,
                        String.CASE_INSENSITIVE_ORDER)).toList();
    }

    public TypeDocumentAdmin creerType(String code, String libelle, boolean obligatoire,
                                       Integer dureeValiditeMois, boolean confidentiel) {
        exigerRole("RH", "ADMIN");
        if (code == null || code.isBlank() || code.trim().length() > 50
                || libelle == null || libelle.isBlank() || libelle.trim().length() > 100
                || dureeValiditeMois != null && dureeValiditeMois <= 0) {
            throw new RegleMetierException("Les informations du type de document sont invalides");
        }
        String codeNormalise = code.trim().toUpperCase(Locale.ROOT);
        if (typeRepo.existsByCodeIgnoreCase(codeNormalise)) {
            throw new RegleMetierException("Ce code de document existe déjà");
        }
        TypeDocumentAdmin type = new TypeDocumentAdmin();
        type.setCode(codeNormalise);
        type.setLibelle(libelle.trim());
        type.setObligatoire(obligatoire);
        type.setDureeValiditeMois(dureeValiditeMois);
        type.setConfidentiel(confidentiel);
        type = typeRepo.save(type);
        journal.enregistrer("TYPE_DOCUMENT_ADMIN", type.getId(), "CREER", null,
                type.getCode(), type.getLibelle());
        return type;
    }

    public void modifierType(Long id, String libelle, boolean obligatoire,
                             Integer dureeValiditeMois, boolean confidentiel) {
        exigerRole("RH", "ADMIN");
        if (libelle == null || libelle.isBlank() || libelle.trim().length() > 100
                || dureeValiditeMois != null && dureeValiditeMois <= 0) {
            throw new RegleMetierException("Les informations du type de document sont invalides");
        }
        TypeDocumentAdmin type = typeRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Type de document introuvable"));
        String ancien = type.getLibelle() + " / obligatoire=" + type.getObligatoire()
                + " / confidentiel=" + type.getConfidentiel();
        type.setLibelle(libelle.trim());
        type.setObligatoire(obligatoire);
        type.setDureeValiditeMois(dureeValiditeMois);
        type.setConfidentiel(confidentiel);
        typeRepo.save(type);
        journal.enregistrer("TYPE_DOCUMENT_ADMIN", id, "MODIFIER", ancien,
                type.getLibelle() + " / obligatoire=" + obligatoire + " / confidentiel=" + confidentiel, null);
    }

    public List<DocumentEmployeVue> documentsEmploye(Long employeId) {
        exigerAcces(employeId, HabilitationDossier.Rubrique.DOCUMENTS, false);
        boolean employeConcerne = "EMPLOYE".equals(utilisateurCourant.getRole())
                && utilisateurRepo.findById(utilisateurCourant.getId())
                .map(Utilisateur::getIdEmploye).filter(employeId::equals).isPresent();
        List<DocumentEmployeVue> documents = documentRepo.findByEmployeIdOrderByDateEmissionDesc(employeId).stream()
                .filter(document -> peutVoirDocument(document) || employeConcerne)
                .map(document -> new DocumentEmployeVue(document, peutVoirDocument(document)))
                .toList();
        Employe employe = employeRepo.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
        enregistrerAcces(employe, HabilitationDossier.Rubrique.DOCUMENTS,
                AccesDossierLog.Action.LECTURE);
        if (documents.stream().anyMatch(document ->
                Boolean.TRUE.equals(document.document().getTypeDocument().getConfidentiel()))) {
            enregistrerAcces(employe, HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS,
                    AccesDossierLog.Action.LECTURE);
        }
        return documents;
    }

    @Transactional(readOnly = true)
    public List<DocumentEmploye> aRenouveler() {
        exigerRole("RH", "ADMIN");
        LocalDate aujourdHui = LocalDate.now();
        return documentRepo.findAll().stream()
                .filter(d -> d.getStatut() == StatutDocumentEmploye.VALIDE
                        && d.getDateExpiration() != null
                        && !d.getDateExpiration().isBefore(aujourdHui)
                        && !d.getDateExpiration().isAfter(aujourdHui.plusDays(30)))
                .sorted(java.util.Comparator.comparing(DocumentEmploye::getDateExpiration)).toList();
    }

    /**
     * Vérifie et met à jour le statut des documents expirés
     * À exécuter quotidiennement via un job planifié
     */
    @Transactional
    public void verifierExpirationDocuments() {
        LocalDate aujourdHui = LocalDate.now();
        List<DocumentEmploye> documentsExpire = documentRepo.findAll().stream()
                .filter(d -> d.getStatut() == StatutDocumentEmploye.VALIDE
                        && d.getDateExpiration() != null
                        && d.getDateExpiration().isBefore(aujourdHui))
                .toList();
        
        for (DocumentEmploye document : documentsExpire) {
            document.setStatut(StatutDocumentEmploye.EXPIRE);
            documentRepo.save(document);
            journal.enregistrer("DOCUMENT_EMPLOYE", document.getId(), "EXPIRER",
                    StatutDocumentEmploye.VALIDE.name(), StatutDocumentEmploye.EXPIRE.name(),
                    document.getTypeDocument().getCode() + " / " + document.getEmploye().getMatricule());
        }
    }

    public void deposer(Long employeId, Long typeId, MultipartFile fichier, LocalDate dateEmission) {
        if (dateEmission == null || dateEmission.isAfter(LocalDate.now())) {
            throw new RegleMetierException("La date d'émission du document est invalide");
        }
        TypeDocumentAdmin type = typeRepo.findById(typeId)
                .orElseThrow(() -> new RegleMetierException("Type de document introuvable"));
        exigerAcces(employeId, Boolean.TRUE.equals(type.getConfidentiel())
                ? HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS
                : HabilitationDossier.Rubrique.DOCUMENTS, true);
        Employe employe = employeRepo.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
        Document fichierEnregistre = fichierService.deposer(fichier, TypeDocument.AUTRE, "EMPLOYE", employeId);
        DocumentEmploye document = new DocumentEmploye();
        document.setEmploye(employe);
        document.setTypeDocument(type);
        document.setDocument(fichierEnregistre);
        document.setDateEmission(dateEmission);
        document.setDateExpiration(type.getDureeValiditeMois() == null ? null
                : dateEmission.plusMonths(type.getDureeValiditeMois()));
        document.setStatut(StatutDocumentEmploye.EN_ATTENTE_VERIF);
        document = documentRepo.save(document);
        enregistrerAcces(employe, type.getConfidentiel()
                        ? HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS
                        : HabilitationDossier.Rubrique.DOCUMENTS,
                AccesDossierLog.Action.MODIFICATION);
        journal.enregistrer("DOCUMENT_EMPLOYE", document.getId(), "DEPOSER", null,
                StatutDocumentEmploye.EN_ATTENTE_VERIF.name(), type.getCode() + " / " + employe.getMatricule());
    }

    @Transactional(readOnly = true)
    public List<DocumentEmploye> documentsEnAttente() {
        exigerRole("RH");
        return documentRepo.findByStatut(StatutDocumentEmploye.EN_ATTENTE_VERIF);
    }

    public void valider(Long id, boolean accepter, String commentaire) {
        exigerRole("RH");
        DocumentEmploye document = documentRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Document salarié introuvable"));
        if (document.getStatut() != StatutDocumentEmploye.EN_ATTENTE_VERIF) {
            throw new RegleMetierException("Seul un document en attente peut être traité");
        }
        if (!accepter && (commentaire == null || commentaire.isBlank())) {
            throw new RegleMetierException("Un motif est obligatoire pour refuser le document");
        }
        if (commentaire != null && commentaire.length() > 2000) {
            throw new RegleMetierException("Le commentaire est trop long");
        }
        Utilisateur rh = utilisateurRepo.findById(utilisateurCourant.getId())
                .orElseThrow(() -> new RegleMetierException("Utilisateur courant introuvable"));
        document.setVerificateur(rh);
        document.setCommentaire(commentaire == null || commentaire.isBlank() ? null : commentaire.trim());
        document.setStatut(accepter ? StatutDocumentEmploye.VALIDE : StatutDocumentEmploye.REFUSE);
        documentRepo.save(document);
        if (accepter) {
            archivageService.archiverAncienDocument(document.getEmploye().getId(),
                    document.getTypeDocument().getId(), document.getId());
        }
        enregistrerAcces(document.getEmploye(), document.getTypeDocument().getConfidentiel()
                        ? HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS
                        : HabilitationDossier.Rubrique.DOCUMENTS,
                AccesDossierLog.Action.MODIFICATION);
        journal.enregistrer("DOCUMENT_EMPLOYE", id, accepter ? "VALIDER" : "REFUSER",
                StatutDocumentEmploye.EN_ATTENTE_VERIF.name(), document.getStatut().name(),
                commentaire == null ? null : commentaire.trim());
        utilisateurRepo.findByIdEmploye(document.getEmploye().getId()).ifPresent(utilisateur ->
                notifications.notifier(utilisateur.getId(),
                        "Votre document « " + document.getTypeDocument().getLibelle() + " » a été "
                                + (accepter ? "validé" : "refusé"),
                        "/employes/" + document.getEmploye().getId() + "/documents"));
    }

    public Document telecharger(Long employeId, Long documentEmployeId) {
        DocumentEmploye document = documentRepo.findById(documentEmployeId)
                .filter(d -> d.getEmploye().getId().equals(employeId))
                .orElseThrow(() -> new RegleMetierException("Document salarié introuvable"));
        exigerAcces(employeId, document.getTypeDocument().getConfidentiel()
                ? HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS
                : HabilitationDossier.Rubrique.DOCUMENTS, false);
        enregistrerAcces(document.getEmploye(), document.getTypeDocument().getConfidentiel()
                        ? HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS
                        : HabilitationDossier.Rubrique.DOCUMENTS,
                AccesDossierLog.Action.LECTURE);
        if (document.getDocument() == null) {
            throw new RegleMetierException("Aucun fichier n'est associé à ce document");
        }
        return document.getDocument();
    }

    private boolean peutVoirDocument(DocumentEmploye document) {
        return !Boolean.TRUE.equals(document.getTypeDocument().getConfidentiel())
                || dossierAccess.peutVoir(document.getEmploye().getId(),
                HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS);
    }

    private void exigerAcces(Long employeId, HabilitationDossier.Rubrique rubrique, boolean modifier) {
        boolean autorise = modifier ? dossierAccess.peutModifier(employeId, rubrique)
                : dossierAccess.peutVoir(employeId, rubrique);
        if (!autorise) {
            throw new RegleMetierException("Vous n'avez pas accès à ces documents");
        }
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
        if (!List.of(roles).contains(utilisateurCourant.getRole())) {
            throw new RegleMetierException("Action réservée aux rôles " + String.join(", ", roles));
        }
    }

    public record DocumentEmployeVue(DocumentEmploye document, boolean telechargementAutorise) {
    }
}
