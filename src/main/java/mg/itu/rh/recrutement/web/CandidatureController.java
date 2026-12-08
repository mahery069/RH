package mg.itu.rh.recrutement.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.Entretien;
import mg.itu.rh.recrutement.model.Evaluation;
import mg.itu.rh.recrutement.model.Evaluateur;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.repository.EvaluateurRepository;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.recrutement.service.CandidatureService;
import mg.itu.rh.recrutement.service.DecisionCandidatureService;
import mg.itu.rh.recrutement.service.EntretienService;
import mg.itu.rh.recrutement.service.EvaluationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/candidatures")
@RequiredArgsConstructor
public class CandidatureController {

    private final CandidatureService candidatureService;
    private final OffreRecrutementRepository offreRepo;
    private final EvaluateurRepository evaluateurRepo;
    private final DecisionCandidatureService decisionService;
    private final EntretienService entretienService;
    private final EvaluationService evaluationService;

    @GetMapping
    public String liste(@RequestParam(required = false) Long idOffre,
                        @RequestParam(required = false) StatutCandidature statut,
                        @RequestParam(required = false) String nom,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "20") int taille,
                        Model model) {
        Pageable pageable = PageRequest.of(page, taille, Sort.by(Sort.Direction.DESC, "dateCandidature"));
        Page<Candidature> result = candidatureService.lister(idOffre, statut, nom, pageable);

        model.addAttribute("page", result);
        model.addAttribute("offres", offreRepo.findAll(Sort.by(Sort.Direction.ASC, "reference")));
        model.addAttribute("statuts", StatutCandidature.values());
        model.addAttribute("idOffre", idOffre);
        model.addAttribute("statutFiltre", statut);
        model.addAttribute("nom", nom);
        return "candidatures/liste";
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        Candidature candidature = candidatureService.getById(id);
        List<Entretien> entretiens = candidatureService.listerEntretiens(id);
        List<Evaluation> evaluations = candidatureService.listerEvaluations(id);

        model.addAttribute("candidature", candidature);
        model.addAttribute("entretiens", entretiens);
        model.addAttribute("evaluations", evaluations);
        model.addAttribute("evaluateurs", evaluateurRepo.findAll());
        return "candidatures/fiche";
    }

    @PostMapping({"/{id}/preselectionner", "/{id}/presselectionner"})
    public String preselectionner(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Candidature candidature = candidatureService.getById(id);
            decisionService.preselectionner(candidature);
            ra.addFlashAttribute("succes", "Candidature présélectionnée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/candidatures/" + id;
    }

    @PostMapping("/{id}/ecarter")
    public String ecarter(@PathVariable Long id, @RequestParam String motif, RedirectAttributes ra) {
        try {
            Candidature candidature = candidatureService.getById(id);
            decisionService.ecarter(candidature, motif);
            ra.addFlashAttribute("succes", "Candidature écartée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/candidatures/" + id;
    }

    @PostMapping("/{id}/decision")
    public String decision(@PathVariable Long id,
                           @RequestParam String action,
                           @RequestParam(required = false) String motif,
                           RedirectAttributes ra) {
        try {
            decisionService.decider(id, action, motif);
            ra.addFlashAttribute("succes", "Décision enregistrée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/candidatures/" + id;
    }

    @PostMapping("/{id}/planifier-entretien")
    public String planifierEntretien(@PathVariable Long id,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateEntretien,
                                    @RequestParam(required = false) String lieu,
                                    RedirectAttributes ra) {
        try {
            entretienService.planifier(id, dateEntretien, lieu);
            ra.addFlashAttribute("succes", "Entretien planifié");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/candidatures/" + id;
    }

    @PostMapping("/{id}/noter")
    public String noter(@PathVariable Long id,
                        @RequestParam Long idEntretien,
                        @RequestParam Long idEvaluateur,
                        @RequestParam BigDecimal note,
                        @RequestParam(required = false) String commentaire,
                        RedirectAttributes ra) {
        try {
            evaluationService.noter(idEntretien, idEvaluateur, note, commentaire);
            ra.addFlashAttribute("succes", "Évaluation enregistrée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/candidatures/" + id;
    }

}
