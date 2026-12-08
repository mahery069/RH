package mg.itu.rh.embauche.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.dto.ConditionForm;
import mg.itu.rh.embauche.model.ConditionEmbauche;
import mg.itu.rh.embauche.service.ConditionEmbaucheService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Ecran E04 - Gestion des conditions d'embauche. */
@Controller
@RequestMapping("/conditions-embauche")
@RequiredArgsConstructor
public class ConditionController {

    private final ConditionEmbaucheService service;
    private final AccessGuard guard;

    @GetMapping
    public String liste(Model model) {
        guard.requireRole("RH");
        model.addAttribute("conditions", service.listerToutes());
        return "conditions/liste";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") ConditionForm form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        model.addAttribute("id", null);
        if (br.hasErrors()) {
            return "conditions/form";
        }
        try {
            service.create(form);
            ra.addFlashAttribute("succes", "Condition ajoutee");
            return "redirect:/conditions-embauche";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            return "conditions/form";
        }
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        guard.requireRole("RH");
        model.addAttribute("form", new ConditionForm());
        model.addAttribute("id", null);
        return "conditions/form";
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        guard.requireRole("RH");
        ConditionEmbauche c = service.getById(id);
        ConditionForm form = new ConditionForm();
        form.setCode(c.getCode());
        form.setLibelle(c.getLibelle());
        form.setObligatoire(c.isObligatoire());
        form.setOrdre(c.getOrdre());
        model.addAttribute("form", form);
        model.addAttribute("id", id);
        return "conditions/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") ConditionForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("id", id);
            return "conditions/form";
        }
        try {
            service.update(id, form);
            ra.addFlashAttribute("succes", "Condition modifiee");
            return "redirect:/conditions-embauche";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("id", id);
            return "conditions/form";
        }
    }

    @PostMapping("/{id}/actif")
    public String basculer(@PathVariable Long id, @RequestParam boolean actif, RedirectAttributes ra) {
        try {
            ConditionEmbauche c = actif ? service.activer(id) : service.desactiver(id);
            ra.addFlashAttribute("succes", "Condition " + (c.isActif() ? "activee" : "desactivee"));
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/conditions-embauche";
    }
}
