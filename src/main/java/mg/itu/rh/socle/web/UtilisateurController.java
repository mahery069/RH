package mg.itu.rh.socle.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.dto.UtilisateurForm;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.service.UtilisateurService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/utilisateurs")
@RequiredArgsConstructor
public class UtilisateurController {

    private final UtilisateurService service;

    @GetMapping
    public String liste(@RequestParam(required = false) String login,
                        @RequestParam(required = false) Long roleId,
                        @RequestParam(required = false) Boolean actif,
                        @PageableDefault(size = 10, sort = "login") Pageable pageable,
                        Model model) {
        model.addAttribute("page", service.search(login, roleId, actif, pageable));
        model.addAttribute("roles", service.listerRoles());
        model.addAttribute("login", login);
        model.addAttribute("roleId", roleId);
        model.addAttribute("actif", actif);
        return "admin/utilisateurs/liste";
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        model.addAttribute("form", new UtilisateurForm());
        model.addAttribute("roles", service.listerRoles());
        model.addAttribute("id", null);
        return "admin/utilisateurs/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") UtilisateurForm form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return retourForm(model, null);
        }
        try {
            Utilisateur u = service.creer(form);
            ra.addFlashAttribute("succes", "Utilisateur " + u.getLogin() + " cree");
            return "redirect:/admin/utilisateurs";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            return retourForm(model, null);
        }
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        Utilisateur u = service.getById(id);
        UtilisateurForm form = new UtilisateurForm();
        form.setLogin(u.getLogin());
        form.setRoleId(u.getRole().getId());
        form.setActif(u.isActif());
        form.setIdEmploye(u.getIdEmploye());
        form.setIdCandidat(u.getIdCandidat());
        model.addAttribute("form", form);
        return retourForm(model, id);
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") UtilisateurForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            return retourForm(model, id);
        }
        try {
            service.modifier(id, form);
            ra.addFlashAttribute("succes", "Utilisateur modifie");
            return "redirect:/admin/utilisateurs";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            return retourForm(model, id);
        }
    }

    @PostMapping("/{id}/actif")
    public String changerActif(@PathVariable Long id, @RequestParam boolean actif, RedirectAttributes ra) {
        try {
            service.changerActif(id, actif);
            ra.addFlashAttribute("succes", actif ? "Compte active" : "Compte desactive");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/utilisateurs";
    }

    private String retourForm(Model model, Long id) {
        model.addAttribute("roles", service.listerRoles());
        model.addAttribute("id", id);
        return "admin/utilisateurs/form";
    }
}