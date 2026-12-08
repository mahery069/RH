package mg.itu.rh.contrat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.ModeleOnboarding;
import mg.itu.rh.contrat.model.ModeleTache;
import mg.itu.rh.contrat.service.ModeleOnboardingService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/modeles-onboarding")
@RequiredArgsConstructor
public class ModeleOnboardingController {

    private final ModeleOnboardingService service;

    @GetMapping
    public String liste(Model model) {
        List<ModeleOnboarding> modeles = service.listerTous();
        model.addAttribute("modeles", modeles);
        return "modeles-onboarding/liste";
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        model.addAttribute("nom", "");
        model.addAttribute("description", "");
        return "modeles-onboarding/form";
    }

    @PostMapping
    public String creer(@RequestParam String nom, @RequestParam(required = false) String description,
                       RedirectAttributes ra) {
        try {
            ModeleOnboarding modele = service.creer(nom, description);
            ra.addFlashAttribute("succes", "Modèle créé : " + modele.getNom());
            return "redirect:/modeles-onboarding/" + modele.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/modeles-onboarding/new";
        }
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        ModeleOnboarding modele = service.getById(id);
        model.addAttribute("modele", modele);
        return "modeles-onboarding/fiche";
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        ModeleOnboarding modele = service.getById(id);
        model.addAttribute("modele", modele);
        return "modeles-onboarding/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @RequestParam String nom,
                          @RequestParam(required = false) String description,
                          @RequestParam(required = false) Boolean actif,
                          RedirectAttributes ra) {
        try {
            service.modifier(id, nom, description, actif);
            ra.addFlashAttribute("succes", "Modèle modifié");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/modeles-onboarding/" + id;
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.supprimer(id);
            ra.addFlashAttribute("succes", "Modèle supprimé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/modeles-onboarding";
    }

    @PostMapping("/{id}/taches")
    public String ajouterTache(@PathVariable Long id,
                               @RequestParam String categorie,
                               @RequestParam String libelle,
                               @RequestParam(required = false) Boolean obligatoire,
                               @RequestParam(required = false) String responsable,
                               RedirectAttributes ra) {
        try {
            service.ajouterTache(id, categorie, libelle, obligatoire, responsable);
            ra.addFlashAttribute("succes", "Tâche ajoutée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/modeles-onboarding/" + id;
    }

    @PostMapping("/{id}/taches/{tacheId}/supprimer")
    public String supprimerTache(@PathVariable Long id, @PathVariable Long tacheId, RedirectAttributes ra) {
        try {
            service.supprimerTache(id, tacheId);
            ra.addFlashAttribute("succes", "Tâche supprimée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/modeles-onboarding/" + id;
    }
}
