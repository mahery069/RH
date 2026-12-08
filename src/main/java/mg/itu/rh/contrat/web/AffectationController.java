package mg.itu.rh.contrat.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.dto.AffectationForm;
import mg.itu.rh.contrat.model.Affectation;
import mg.itu.rh.contrat.service.AffectationService;
import mg.itu.rh.contrat.service.ContratService;
import mg.itu.rh.contrat.service.EmployeService;
import mg.itu.rh.besoin.service.PosteService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/affectations")
@RequiredArgsConstructor
public class AffectationController {

    private final AffectationService service;
    private final EmployeService employeService;
    private final PosteService posteService;
    private final ContratService contratService;

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("affectations", service.listerTous());
        return "affectations/liste";
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        model.addAttribute("form", new AffectationForm());
        preparer(model);
        return "affectations/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") AffectationForm form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model);
            return "affectations/form";
        }
        try {
            Affectation a = service.creer(form);
            ra.addFlashAttribute("succes", "Affectation creee");
            return "redirect:/affectations/" + a.getId();
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model);
            return "affectations/form";
        }
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        Affectation a = service.getById(id);
        model.addAttribute("affectation", a);
        model.addAttribute("aujourdhui", java.time.LocalDate.now());
        return "affectations/fiche";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") AffectationForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return "affectations/form";
        }
        try {
            service.modifier(id, form);
            ra.addFlashAttribute("succes", "Affectation modifiee");
            return "redirect:/affectations/" + id;
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            return "affectations/form";
        }
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.supprimer(id);
            ra.addFlashAttribute("succes", "Affectation supprimee");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/affectations";
    }

    private void preparer(Model model) {
        model.addAttribute("employes", employeService.listerActifs());
        model.addAttribute("postes", posteService.listerActifs());
    }
}
