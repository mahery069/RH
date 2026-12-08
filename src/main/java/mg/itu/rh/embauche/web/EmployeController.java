package mg.itu.rh.embauche.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.service.DepartementService;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.dto.EmployeFilter;
import mg.itu.rh.embauche.dto.EmployeForm;
import mg.itu.rh.embauche.model.Employe;
import mg.itu.rh.embauche.model.StatutEmployeEnum;
import mg.itu.rh.embauche.service.EmployeService;
import mg.itu.rh.socle.model.TypeDocument;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Ecrans E05 (liste) et E06 (fiche) du module 3. */
@Controller("embaucheEmployeController")
@RequestMapping("/employes")
@RequiredArgsConstructor
public class EmployeController {

    private final EmployeService service;
    private final DepartementService departementService;

    @GetMapping
    public String liste(@ModelAttribute("filter") EmployeFilter filter,
                        @PageableDefault(size = 10, sort = "matricule") Pageable pageable,
                        Model model) {
        model.addAttribute("page", service.search(filter, pageable));
        model.addAttribute("statuts", StatutEmployeEnum.values());
        model.addAttribute("departements", departementService.listerTous());
        return "employes/liste";
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        model.addAttribute("vue", service.vue(id));
        model.addAttribute("statuts", StatutEmployeEnum.values());
        model.addAttribute("typesDocument", TypeDocument.values());
        model.addAttribute("entiteDocument", EmployeService.ENTITE_DOCUMENT);
        return "employes/fiche";
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        Employe e = service.getById(id);
        EmployeForm form = new EmployeForm();
        form.setNom(e.getNom());
        form.setPrenom(e.getPrenom());
        form.setDateNaissance(e.getDateNaissance());
        form.setEmail(e.getEmail());
        form.setTelephone(e.getTelephone());
        form.setAdresse(e.getAdresse());
        model.addAttribute("form", form);
        model.addAttribute("employe", e);
        return "employes/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") EmployeForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("employe", service.getById(id));
            return "employes/form";
        }
        try {
            service.update(id, form);
            ra.addFlashAttribute("succes", "Dossier mis a jour");
            return "redirect:/employes/" + id;
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("employe", service.getById(id));
            return "employes/form";
        }
    }

    @PostMapping("/{id}/statut")
    public String changerStatut(@PathVariable Long id, @RequestParam StatutEmployeEnum statut,
                                @RequestParam(required = false) String motif, RedirectAttributes ra) {
        try {
            service.changerStatut(id, statut, motif);
            ra.addFlashAttribute("succes", "Statut : " + statut);
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/employes/" + id;
    }
}
