package mg.itu.rh.fournisseur.controller;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.fournisseur.dto.FournisseurForm;
import mg.itu.rh.fournisseur.model.FournisseurArticle;
import mg.itu.rh.fournisseur.repository.FournisseurArticleRepository;
import mg.itu.rh.fournisseur.service.FournisseurService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/fournisseurs")
public class FournisseurController {

    private final FournisseurService service;
    private final FournisseurRepository repo;
    private final FournisseurArticleRepository articleRepo;

    @GetMapping
    public String liste(@RequestParam(required = false) String q,
                        @RequestParam(required = false) Boolean actif,
                        @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", service.rechercher(q, actif, PageRequest.of(page, 15, Sort.by("raisonSociale"))));
        model.addAttribute("q", q);
        model.addAttribute("actif", actif);
        return "fournisseurs/liste";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("form", new FournisseurForm());
        model.addAttribute("edition", false);
        return "fournisseurs/form";
    }

    @PostMapping
    public String creer(@ModelAttribute("form") FournisseurForm form, Model model, RedirectAttributes ra) {
        try {
            Fournisseur f = service.creer(form.toEntity());
            ra.addFlashAttribute("succes", "Fournisseur " + f.getCode() + " créé.");
            return "redirect:/fournisseurs";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("edition", false);
            return "fournisseurs/form";
        }
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return repo.findById(id).map(f -> {
            model.addAttribute("form", FournisseurForm.de(f));
            model.addAttribute("edition", true);
            model.addAttribute("id", id);
            return "fournisseurs/form";
        }).orElseGet(() -> {
            ra.addFlashAttribute("erreur", "Fournisseur introuvable.");
            return "redirect:/fournisseurs";
        });
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable Long id, @ModelAttribute("form") FournisseurForm form,
                              Model model, RedirectAttributes ra) {
        try {
            service.modifier(id, form.toEntity());
            ra.addFlashAttribute("succes", "Fournisseur modifié.");
            return "redirect:/fournisseurs";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("edition", true);
            model.addAttribute("id", id);
            return "fournisseurs/form";
        }
    }

    /** Historique des prix par article pour ce fournisseur (Should spec §2). */
    @GetMapping("/{id}/articles")
    public String historiquePrix(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return repo.findById(id).map(f -> {
            model.addAttribute("fournisseur", f);
            model.addAttribute("articles", articleRepo.findByFournisseurId(id));
            return "fournisseurs/historique";
        }).orElseGet(() -> {
            ra.addFlashAttribute("erreur", "Fournisseur introuvable.");
            return "redirect:/fournisseurs";
        });
    }

    @PostMapping("/{id}/desactiver")
    public String desactiver(@PathVariable Long id, @RequestParam String motif, RedirectAttributes ra) {
        try {
            service.desactiver(id, motif);
            ra.addFlashAttribute("succes", "Fournisseur désactivé.");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/fournisseurs";
    }
}
