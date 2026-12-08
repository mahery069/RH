package mg.itu.rh.besoin.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.dto.DepartementForm;
import mg.itu.rh.besoin.dto.DepartementLigne;
import mg.itu.rh.besoin.model.Departement;
import mg.itu.rh.besoin.service.DepartementService;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/departements")
@RequiredArgsConstructor
public class DepartementController {

    private final DepartementService service;

    @GetMapping
    public String liste(@RequestParam(required = false) String nom,
                        @RequestParam(required = false) Long parentId,
                        @RequestParam(required = false) Boolean actif,
                        Model model) {
        boolean aucunFiltre = (nom == null || nom.isBlank()) && parentId == null && actif == null;
        List<DepartementLigne> lignes = aucunFiltre
                ? service.getArbre()
                : service.search(nom, parentId, actif).stream().map(d -> new DepartementLigne(d, 0)).toList();
        model.addAttribute("lignes", lignes);
        model.addAttribute("tous", service.listerTous());
        model.addAttribute("nom", nom);
        model.addAttribute("parentId", parentId);
        model.addAttribute("actif", actif);
        return "departements/liste";
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        model.addAttribute("form", new DepartementForm());
        preparer(model, null);
        return "departements/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") DepartementForm form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model, null);
            return "departements/form";
        }
        try {
            Departement d = service.creer(form);
            ra.addFlashAttribute("succes", "Departement " + d.getNom() + " cree");
            return "redirect:/departements";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model, null);
            return "departements/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        Departement d = service.getById(id);
        DepartementForm form = new DepartementForm();
        form.setCode(d.getCode());
        form.setNom(d.getNom());
        form.setParentId(d.getParent() == null ? null : d.getParent().getId());
        form.setIdResponsable(d.getIdResponsable());
        form.setActif(d.isActif());
        model.addAttribute("form", form);
        preparer(model, id);
        return "departements/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") DepartementForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model, id);
            return "departements/form";
        }
        try {
            service.modifier(id, form);
            ra.addFlashAttribute("succes", "Departement modifie");
            return "redirect:/departements";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model, id);
            return "departements/form";
        }
    }

    @PostMapping("/{id}/actif")
    public String changerActif(@PathVariable Long id, @RequestParam boolean actif, RedirectAttributes ra) {
        try {
            service.changerActif(id, actif);
            ra.addFlashAttribute("succes", actif ? "Departement active" : "Departement desactive");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/departements";
    }

    private void preparer(Model model, Long idCourant) {
        List<Departement> parents = service.listerActifs().stream()
                .filter(d -> !d.getId().equals(idCourant))
                .toList();
        model.addAttribute("parents", parents);
        model.addAttribute("id", idCourant);
    }
}
