package mg.itu.rh.assistant.service;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.assistant.model.BriefingManager;
import mg.itu.rh.assistant.model.DocumentGenere;
import mg.itu.rh.assistant.repository.BriefingManagerRepository;
import mg.itu.rh.assistant.repository.DocumentGenereRepository;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.model.DemandeConge;
import mg.itu.rh.conge.repository.DemandeCongeRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.socle.service.DocumentService;
import mg.itu.rh.temps.model.Pointage;
import mg.itu.rh.temps.port.RegimeTravailPort;
import mg.itu.rh.temps.repository.PointageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class AssistantContenuService {

    private static final int TAILLE_MAX_BROUILLON = 10_000;

    private final DocumentGenereRepository documentRepo;
    private final BriefingManagerRepository briefingRepo;
    private final EmployeRepository employeRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final DemandeCongeRepository demandeRepo;
    private final PointageRepository pointageRepo;
    private final RegimeTravailPort regimePort;
    private final UtilisateurCourant utilisateurCourant;
    private final DocumentService documentService;

    @Transactional(readOnly = true)
    public List<DocumentGenere> documents() {
        requireRh();
        return documentRepo.findAllByOrderByDateCreationDesc();
    }

    @Transactional(readOnly = true)
    public List<Employe> employesActifs() {
        requireRh();
        return employeRepo.findByStatut(StatutEmploye.ACTIF);
    }

    public DocumentGenere creerBrouillon(DocumentGenere.Type type, Long employeId) {
        requireRh();
        if (type == null) {
            throw new RegleMetierException("Le type de document est obligatoire");
        }
        Employe employe = employeId == null ? null : employeRepo.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));
        if (type != DocumentGenere.Type.AUTRE && employe == null) {
            throw new RegleMetierException("Un employé doit être sélectionné pour ce document");
        }

        String contenu = switch (type) {
            case ATTESTATION_TRAVAIL -> "Nous attestons que " + nomTexte(employe)
                    + " est employé(e) de l'entreprise depuis le " + employe.getDateEmbauche()
                    + ".\nDocument établi le " + LocalDate.now() + " pour servir et valoir ce que de droit.";
            case LETTRE_BIENVENUE -> "Bonjour " + nomTexte(employe)
                    + ",\nNous sommes heureux de vous accueillir dans l'équipe à compter du "
                    + employe.getDateEmbauche() + ". Nous vous souhaitons une excellente intégration.";
            case COURRIER_REFUS -> "Bonjour " + nomTexte(employe)
                    + ",\nNous vous remercions de l'intérêt porté à notre organisation. Après examen, "
                    + "nous ne pouvons donner une suite favorable à votre demande.";
            case AUTRE -> "Complétez le brouillon avant validation.";
        };
        DocumentGenere document = new DocumentGenere();
        document.setEmployeId(employe == null ? null : employe.getId());
        document.setType(type);
        document.setContenuHtml(contenu);
        document.setStatut(DocumentGenere.Statut.BROUILLON);
        document.setGenerePar(utilisateurConnecte());
        document.setDateCreation(java.time.LocalDateTime.now());
        return documentRepo.save(document);
    }

    public DocumentGenere modifierBrouillon(Long id, String contenuTexte) {
        requireRh();
        if (contenuTexte == null || contenuTexte.isBlank() || contenuTexte.length() > TAILLE_MAX_BROUILLON) {
            throw new RegleMetierException("Le contenu est obligatoire et limité à "
                    + TAILLE_MAX_BROUILLON + " caractères");
        }
        DocumentGenere document = brouillon(id);
        document.setContenuHtml(contenuTexte.trim());
        return documentRepo.save(document);
    }

    public DocumentGenere validerEtGenererPdf(Long id) {
        requireRh();
        DocumentGenere document = brouillon(id);
        byte[] pdf = genererPdf(document.getType(), document.getContenuHtml());
        var fichier = documentService.deposer(pdf, "document-rh-" + id + ".pdf", TypeDocument.AUTRE,
                "DOCUMENT_GENERE", id);
        document.setDocumentId(fichier.getId());
        document.setStatut(DocumentGenere.Statut.VALIDE);
        return documentRepo.save(document);
    }

    public BriefingManager genererBriefingManager() {
        if (!"MANAGER".equals(utilisateurCourant.getRole())) {
            throw new RegleMetierException("Le briefing est réservé aux managers");
        }
        Utilisateur managerCompte = utilisateurConnecte();
        if (managerCompte.getIdEmploye() == null) {
            throw new RegleMetierException("Aucun employé n'est associé au compte manager");
        }
        LocalDate semaine = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return briefingRepo.findByManagerIdAndSemaine(managerCompte.getId(), semaine)
                .orElseGet(() -> creerBriefing(managerCompte, semaine));
    }

    public void genererBriefingsHebdomadaires() {
        LocalDate semaine = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for (Utilisateur manager : utilisateurRepo.findByRoleCodeAndActifTrue("MANAGER")) {
            if (manager.getIdEmploye() == null) {
                throw new RegleMetierException(
                        "Le compte manager " + manager.getId() + " n'est associé à aucun employé");
            }
            if (briefingRepo.findByManagerIdAndSemaine(manager.getId(), semaine).isEmpty()) {
                creerBriefing(manager, semaine);
            }
        }
    }

    @Transactional(readOnly = true)
    public BriefingManager briefingManagerCourant() {
        if (!"MANAGER".equals(utilisateurCourant.getRole())) {
            throw new RegleMetierException("Le briefing est réservé aux managers");
        }
        Long managerId = utilisateurCourant.getId();
        if (managerId == null) {
            throw new RegleMetierException("Utilisateur non authentifié");
        }
        LocalDate semaine = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return briefingRepo.findByManagerIdAndSemaine(managerId, semaine).orElse(null);
    }

    private BriefingManager creerBriefing(Utilisateur manager, LocalDate semaine) {
        List<Employe> equipe = employeRepo.findByManagerEmployeId(manager.getIdEmploye()).stream()
                .filter(e -> e.getStatut() == StatutEmploye.ACTIF).toList();
        long demandesEnAttente = demandeRepo.findByStatut(DemandeConge.Statut.SOUMISE).stream()
                .filter(d -> manager.getIdEmploye().equals(d.getEmploye().getManagerEmployeId()))
                .count();
        LocalDate fin = LocalDate.now();
        LocalDate debut = fin.minusDays(29);
        long retardsRecurrents = equipe.stream()
                .filter(e -> nombreRetards(e, debut, fin) >= 3)
                .count();
        String contenu = "Briefing hebdomadaire du " + semaine + "\n"
                + "Demandes de congé en attente de votre validation : " + demandesEnAttente + "\n"
                + "Membres de l'équipe avec au moins trois retards sur les 30 derniers jours : "
                + retardsRecurrents + "\n"
                + "Ce résumé est généré localement à partir des données disponibles. Vérifiez les dossiers dans l'application.";
        BriefingManager briefing = new BriefingManager();
        briefing.setManagerId(manager.getId());
        briefing.setSemaine(semaine);
        briefing.setContenu(contenu);
        briefing.setSource(BriefingManager.Source.MODELE);
        briefing.setDateCreation(java.time.LocalDateTime.now());
        return briefingRepo.save(briefing);
    }

    private long nombreRetards(Employe employe, LocalDate debut, LocalDate fin) {
        long retards = 0;
        List<Pointage> pointages = pointageRepo.findByEmployeIdAndDatePointageBetweenOrderByDatePointageAscHeureEntreeAsc(
                employe.getId(), debut, fin);
        Set<LocalDate> joursTraites = new HashSet<>();
        for (Pointage pointage : pointages) {
            if (!joursTraites.add(pointage.getDatePointage())) {
                continue;
            }
            var regime = regimePort.regimeActif(employe.getId(), pointage.getDatePointage());
            if (regime.isEmpty()) {
                continue;
            }
            var horaires = regimePort.horairesDuJour(regime.get().id(),
                    pointage.getDatePointage().getDayOfWeek().getValue());
            if (horaires.isEmpty()) {
                continue;
            }
            LocalTime limite = horaires.get().getHeureDebut()
                    .plusMinutes(regime.get().toleranceRetardMinutes() == null
                            ? 0 : regime.get().toleranceRetardMinutes());
            if (pointage.getHeureEntree().isAfter(limite)) {
                retards++;
            }
        }
        return retards;
    }

    private byte[] genererPdf(DocumentGenere.Type type, String contenu) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        String html = "<html><head><meta charset=\"UTF-8\"/></head><body><h1>"
                + HtmlUtils.htmlEscape(libelle(type)) + "</h1><p>"
                + HtmlUtils.htmlEscape(contenu).replace("\n", "<br/>") + "</p></body></html>";
        try {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(html, "");
            builder.toStream(sortie);
            builder.run();
        } catch (IOException e) {
            throw new RegleMetierException("Impossible de générer le PDF du document RH");
        }
        return sortie.toByteArray();
    }

    private DocumentGenere brouillon(Long id) {
        DocumentGenere document = documentRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Document généré introuvable"));
        if (document.getStatut() != DocumentGenere.Statut.BROUILLON) {
            throw new RegleMetierException("Seul un document en brouillon peut être modifié ou validé");
        }
        return document;
    }

    private String nomTexte(Employe employe) {
        return employe.getPrenom() + " " + employe.getNom();
    }

    private String libelle(DocumentGenere.Type type) {
        return switch (type) {
            case ATTESTATION_TRAVAIL -> "Attestation de travail";
            case LETTRE_BIENVENUE -> "Lettre de bienvenue";
            case COURRIER_REFUS -> "Courrier de refus";
            case AUTRE -> "Document RH";
        };
    }

    private void requireRh() {
        if (!List.of("RH", "ADMIN").contains(utilisateurCourant.getRole())) {
            throw new RegleMetierException("Cette opération est réservée à la RH");
        }
    }

    private Utilisateur utilisateurConnecte() {
        Long id = utilisateurCourant.getId();
        if (id == null) {
            throw new RegleMetierException("Utilisateur non authentifié");
        }
        return utilisateurRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Utilisateur introuvable"));
    }

    public record EcranDocuments(List<DocumentGenere> documents, List<Employe> employes) {
    }
}
