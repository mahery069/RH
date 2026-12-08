package mg.itu.rh.contrat.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.dto.EmployeForm;
import mg.itu.rh.contrat.dto.HistoriqueEmploye;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.service.EmployeService;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller("contratEmployeController")
@RequestMapping("/contrats/employes")
@RequiredArgsConstructor
public class EmployeController {

    private final EmployeService service;
    private final DocumentService documentService;

    @GetMapping
    public String liste(Model model) {
        List<Employe> employes = service.listerTous();
        model.addAttribute("employes", employes);
        model.addAttribute("statuts", StatutEmploye.values());
        return "employes/liste";
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        model.addAttribute("form", new EmployeForm());
        return "employes/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") EmployeForm form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return "employes/form";
        }
        try {
            Employe e = service.creer(form);
            ra.addFlashAttribute("succes", "Employe " + e.getMatricule() + " cree");
            return "redirect:/contrats/employes/" + e.getId();
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            return "employes/form";
        }
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        Employe e = service.getById(id);
        model.addAttribute("employe", e);
        model.addAttribute("statuts", StatutEmploye.values());
        model.addAttribute("documents", documentService.lister("EMPLOYE", e.getId()));
        return "employes/fiche";
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        Employe e = service.getById(id);
        EmployeForm form = new EmployeForm();
        form.setMatricule(e.getMatricule());
        form.setNom(e.getNom());
        form.setPrenom(e.getPrenom());
        form.setDateNaissance(e.getDateNaissance());
        form.setEmail(e.getEmail());
        form.setTelephone(e.getTelephone());
        form.setAdresse(e.getAdresse());
        form.setDateEmbauche(e.getDateEmbauche());
        model.addAttribute("form", form);
        model.addAttribute("id", id);
        return "employes/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") EmployeForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            model.addAttribute("id", id);
            return "employes/form";
        }
        try {
            service.modifier(id, form);
            ra.addFlashAttribute("succes", "Employe modifie");
            return "redirect:/contrats/employes/" + id;
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("id", id);
            return "employes/form";
        }
    }

    @PostMapping("/{id}/statut")
    public String changerStatut(@PathVariable Long id, @RequestParam StatutEmploye statut, RedirectAttributes ra) {
        try {
            service.changerStatut(id, statut);
            ra.addFlashAttribute("succes", "Statut de l'employe : " + statut);
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/contrats/employes/" + id;
    }

    @GetMapping("/{id}/historique")
    public String historique(@PathVariable Long id, Model model) {
        HistoriqueEmploye historique = service.getHistorique(id);
        model.addAttribute("historique", historique);
        return "employes/historique";
    }
}
