package mg.itu.rh.besoin.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.dto.PosteFilter;
import mg.itu.rh.besoin.dto.PosteForm;
import mg.itu.rh.besoin.model.Poste;
import mg.itu.rh.besoin.model.StatutPoste;
import mg.itu.rh.besoin.service.DepartementService;
import mg.itu.rh.besoin.service.PosteService;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/postes")
@RequiredArgsConstructor
public class PosteController {

    private final PosteService service;
    private final DepartementService departementService;

    @GetMapping
    public String liste(@ModelAttribute("filter") PosteFilter filter,
                        @PageableDefault(size = 10, sort = "intitule") Pageable pageable,
                        Model model) {
        model.addAttribute("page", service.search(filter, pageable));
        model.addAttribute("statuts", StatutPoste.values());
        model.addAttribute("departements", departementService.listerTous());
        return "postes/liste";
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        model.addAttribute("form", new PosteForm());
        preparer(model, null);
        return "postes/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") PosteForm form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model, null);
            return "postes/form";
        }
        try {
            Poste p = service.creer(form);
            ra.addFlashAttribute("succes", "Poste " + p.getCode() + " cree");
            return "redirect:/postes/" + p.getId();
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model, null);
            return "postes/form";
        }
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        Poste p = service.getById(id);
        model.addAttribute("vue", service.vue(p));
        model.addAttribute("statuts", StatutPoste.values());
        return "postes/fiche";
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        Poste p = service.getById(id);
        PosteForm form = new PosteForm();
        form.setIntitule(p.getIntitule());
        form.setDepartementId(p.getDepartement().getId());
        form.setDescription(p.getDescription());
        form.setSalaireMin(p.getSalaireMin());
        form.setSalaireMax(p.getSalaireMax());
        form.setEffectifAutorise(p.getEffectifAutorise());
        model.addAttribute("form", form);
        preparer(model, id);
        return "postes/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") PosteForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model, id);
            return "postes/form";
        }
        try {
            service.modifier(id, form);
            ra.addFlashAttribute("succes", "Poste modifie");
            return "redirect:/postes/" + id;
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model, id);
            return "postes/form";
        }
    }

    @PostMapping("/{id}/statut")
    public String changerStatut(@PathVariable Long id, @RequestParam StatutPoste statut, RedirectAttributes ra) {
        try {
            service.changerStatut(id, statut);
            ra.addFlashAttribute("succes", "Statut du poste : " + statut);
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/postes/" + id;
    }

    private void preparer(Model model, Long id) {
        model.addAttribute("departements", departementService.listerActifs());
        model.addAttribute("id", id);
    }
}
