package mg.itu.rh.contrat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.Candidat;
import mg.itu.rh.contrat.model.StatutCandidat;
import mg.itu.rh.contrat.service.CandidatService;
import mg.itu.rh.besoin.service.PosteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/candidats")
@RequiredArgsConstructor
public class CandidatController {

    private final CandidatService service;
    private final PosteService posteService;

    @GetMapping
    public String liste(Model model) {
        return "redirect:/contrats";
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        return "redirect:/contrats";
    }

    @PostMapping
    public String creer(@RequestParam String nom, @RequestParam String prenom,
                       @RequestParam(required = false) String email,
                       @RequestParam(required = false) String telephone,
                       @RequestParam(required = false) String cv,
                       @RequestParam(required = false) String lettreMotivation,
                       @RequestParam Long posteId,
                       RedirectAttributes ra) {
        try {
            Candidat candidat = service.creer(nom, prenom, email, telephone, cv, lettreMotivation, posteId);
            ra.addFlashAttribute("succes", "Candidat créé : " + candidat.getReference());
            return "redirect:/candidats/" + candidat.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/contrats";
        }
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        return "redirect:/contrats";
    }

    @PostMapping("/{id}/questionnaire")
    public String envoyerQuestionnaire(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.envoyerQuestionnaire(id);
            ra.addFlashAttribute("succes", "Questionnaire envoyé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/contrats";
    }

    @PostMapping("/{id}/repondre")
    public String repondreQuestionnaire(@PathVariable Long id, @RequestParam boolean accepteContrat, RedirectAttributes ra) {
        try {
            service.repondreQuestionnaire(id, accepteContrat);
            ra.addFlashAttribute("succes", accepteContrat
                    ? "Contrat généré et dossier employé créé"
                    : "Réponse enregistrée : le dossier est en attente de validation RH");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/contrats";
    }

    @PostMapping("/{id}/valider")
    public String validerRH(@PathVariable Long id, @RequestParam boolean accepte, RedirectAttributes ra) {
        try {
            service.validerRH(id, accepte);
            ra.addFlashAttribute("succes", accepte ? "Candidat accepté - Employé et contrat créés automatiquement" : "Candidat refusé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/contrats";
    }
}
