package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.service.DemandeAchatV2Service;
import mg.itu.rh.achat.service.JetonApprobationService;
import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.ApprovalStepRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/**
 * WOW 1 : validation en un clic depuis l'e-mail (page publique, sans connexion).
 * Le jeton HMAC porte l'etape, la decision et l'approbateur ; le serveur revérifie le role,
 * que l'approbateur n'est pas le createur, et que l'etape est encore en attente (usage unique).
 * Un rejet ouvre une page qui exige le motif.
 */
@Controller
@RequestMapping("/approbation/email")
@RequiredArgsConstructor
public class ApprobationEmailController {

    private final JetonApprobationService jetons;
    private final ApprovalStepRepository stepRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final DemandeAchatV2Service daService;

    @GetMapping
    public String ouvrir(@RequestParam("t") String t, Model model) {
        try {
            Contexte c = contexte(t);
            model.addAttribute("demande", c.da);
            model.addAttribute("jeton", t);
            if ("APPROUVE".equals(c.jeton.decision())) {
                daService.approuver(c.da.getId(), c.approbateur.getId(), c.approbateur.getRole().getCode(), "Approuvé par e-mail");
                model.addAttribute("succes", "Demande " + c.da.getReference() + " approuvée. Merci !");
                return "achats/da/approbation-email";
            }
            model.addAttribute("demanderMotif", true);
            return "achats/da/approbation-email";
        } catch (RuntimeException e) {
            model.addAttribute("erreur", e.getMessage());
            return "achats/da/approbation-email";
        }
    }

    @PostMapping
    public String rejeter(@RequestParam("t") String t, @RequestParam(required = false) String motif, Model model) {
        try {
            Contexte c = contexte(t);
            model.addAttribute("demande", c.da);
            model.addAttribute("jeton", t);
            if (!"REJETE".equals(c.jeton.decision())) throw new IllegalArgumentException("Lien invalide.");
            if (motif == null || motif.isBlank()) {
                model.addAttribute("demanderMotif", true);
                model.addAttribute("erreur", "Le motif du rejet est obligatoire.");
                return "achats/da/approbation-email";
            }
            daService.rejeter(c.da.getId(), c.approbateur.getId(), c.approbateur.getRole().getCode(), motif);
            model.addAttribute("succes", "Demande " + c.da.getReference() + " rejetée.");
        } catch (RuntimeException e) {
            model.addAttribute("erreur", e.getMessage());
        }
        return "achats/da/approbation-email";
    }

    private record Contexte(JetonApprobationService.Jeton jeton, ApprovalStep step, DemandeAchatV2 da, Utilisateur approbateur) {}

    private Contexte contexte(String t) {
        JetonApprobationService.Jeton j = jetons.verifier(t);
        ApprovalStep step = stepRepo.findById(j.idStep())
                .orElseThrow(() -> new IllegalArgumentException("Ce lien n'est plus valable (circuit réinitialisé)."));
        if (step.getDecision() != ApprovalStep.Decision.EN_ATTENTE) {
            throw new IllegalArgumentException("Ce lien a déjà été utilisé : l'étape est " + step.getDecision() + ".");
        }
        boolean estCourante = stepRepo.findPendingSteps(step.getDocumentType(), step.getDocumentId())
                .stream().findFirst().map(s -> s.getId().equals(step.getId())).orElse(false);
        if (!estCourante) {
            throw new IllegalArgumentException("Ce lien ne correspond pas à l'étape en cours de validation.");
        }
        DemandeAchatV2 da = daService.findById(step.getDocumentId());
        if (da == null) throw new IllegalArgumentException("Demande introuvable.");
        Utilisateur u = utilisateurRepo.findById(j.idApprobateur())
                .filter(Utilisateur::isActif)
                .orElseThrow(() -> new IllegalArgumentException("Approbateur inconnu ou désactivé."));
        return new Contexte(j, step, da, u);
    }
}
