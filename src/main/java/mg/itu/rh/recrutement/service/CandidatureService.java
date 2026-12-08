package mg.itu.rh.recrutement.service;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.Candidat;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.Entretien;
import mg.itu.rh.recrutement.model.Evaluation;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.CandidatRepository;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.EntretienRepository;
import mg.itu.rh.recrutement.repository.EvaluationRepository;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidatureService {

    private final OffreRecrutementRepository offreRepo;
    private final CandidatRepository candidatRepo;
    private final CandidatureRepository candidatureRepo;
    private final EntretienRepository entretienRepo;
    private final EvaluationRepository evaluationRepo;
    private final DocumentService documentService;
    private final JournalService journal;
    private final NotificationService notifications;
    private final AccessGuard accessGuard;

    @Transactional(readOnly = true)
    public Page<Candidature> lister(Long idOffre, StatutCandidature statut, String nom, Pageable pageable) {
        accessGuard.requireRole("RH", "ADMIN", "DIRECTION");
        return candidatureRepo.findAll(spec(idOffre, statut, nom), pageable);
    }

    @Transactional(readOnly = true)
    public Candidature getById(Long id) {
        accessGuard.requireRole("RH", "ADMIN", "DIRECTION");
        return candidatureRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Candidature introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Entretien> listerEntretiens(Long idCandidature) {
        accessGuard.requireRole("RH", "ADMIN", "DIRECTION");
        return entretienRepo.findByCandidatureIdOrderByDateEntretienAsc(idCandidature);
    }

    @Transactional(readOnly = true)
    public List<Evaluation> listerEvaluations(Long idCandidature) {
        accessGuard.requireRole("RH", "ADMIN", "DIRECTION");
        return evaluationRepo.findByEntretienCandidatureIdOrderByIdAsc(idCandidature);
    }

    public Candidature creer(Long idOffre, String prenom, String nom, String email, MultipartFile cv) {
        if (prenom == null || prenom.isBlank()) {
            throw new RegleMetierException("Le prénom est obligatoire");
        }
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom est obligatoire");
        }
        if (email == null || email.isBlank()) {
            throw new RegleMetierException("L'email est obligatoire");
        }
        if (cv == null || cv.isEmpty()) {
            throw new RegleMetierException("Le CV est obligatoire");
        }

        String nomFichier = cv.getOriginalFilename();
        if (nomFichier == null || nomFichier.isBlank() || !estCvValide(nomFichier)) {
            throw new RegleMetierException("Type de fichier refusé : seuls PDF, PNG et JPG sont acceptés");
        }

        OffreRecrutement offre = offreRepo.findById(idOffre)
                .orElseThrow(() -> new RegleMetierException("Offre introuvable : " + idOffre));
        boolean estPublieeEtOuverte = offre.getStatut() == StatutOffre.PUBLIEE
                && offre.isOuverteAuxCandidatures();
        if (!estPublieeEtOuverte) {
            throw new RegleMetierException("Cette offre n'est pas ouverte aux candidatures");
        }

        String emailNettoye = email.trim().toLowerCase(Locale.ROOT);
        Candidat candidat = candidatRepo.findByEmailIgnoreCase(emailNettoye)
                .orElseGet(() -> {
                    Candidat nouveau = new Candidat();
                    nouveau.setPrenom(prenom.trim());
                    nouveau.setNom(nom.trim());
                    nouveau.setEmail(emailNettoye);
                    return candidatRepo.save(nouveau);
                });

        if (candidatureRepo.existsByOffreIdAndCandidatId(idOffre, candidat.getId())) {
            throw new RegleMetierException("Vous avez déjà candidaté à cette offre");
        }

        Candidature candidature = new Candidature();
        candidature.setOffre(offre);
        candidature.setCandidat(candidat);
        candidature.setDateCandidature(LocalDateTime.now());
        candidature.setStatut(StatutCandidature.EN_ATTENTE);
        candidature = candidatureRepo.save(candidature);

        Document document = documentService.deposer(cv, TypeDocument.CV, "CANDIDATURE", candidature.getId());
        candidature.setIdCvDocument(document.getId());
        candidature = candidatureRepo.save(candidature);

        String nomComplet = candidat.getPrenom() + " " + candidat.getNom();
        journal.enregistrer("CANDIDATURE", candidature.getId(), "DEPOSER_CV", null, StatutCandidature.EN_ATTENTE.name(),
                "CV televerse pour " + nomComplet + " sur " + offre.getReference());
        notifications.notifierRole("RH", "Nouvelle candidature : " + nomComplet + " - " + offre.getReference(),
                "/candidatures/" + candidature.getId());
        return candidature;
    }

    private boolean estCvValide(String nomFichier) {
        String value = nomFichier.toLowerCase(Locale.ROOT);
        return value.endsWith(".pdf")
                || value.endsWith(".png")
                || value.endsWith(".jpg")
                || value.endsWith(".jpeg");
    }

    private Specification<Candidature> spec(Long idOffre, StatutCandidature statut, String nom) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (idOffre != null) {
                predicates.add(cb.equal(root.get("offre").get("id"), idOffre));
            }
            if (statut != null) {
                predicates.add(cb.equal(root.get("statut"), statut));
            }
            if (nom != null && !nom.isBlank()) {
                String val = "%" + nom.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.join("candidat", JoinType.LEFT).get("nom")), val),
                        cb.like(cb.lower(root.join("candidat", JoinType.LEFT).get("prenom")), val),
                        cb.like(cb.lower(root.join("candidat", JoinType.LEFT).get("email")), val)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
