package mg.itu.rh.finance.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.dto.AvoirForm;
import mg.itu.rh.finance.model.AvoirFournisseur;
import mg.itu.rh.finance.service.AvoirFournisseurService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller("financeAvoirFournisseurController")
@RequestMapping("/avoirs-fournisseur")
@RequiredArgsConstructor
public class AvoirFournisseurController {

    private final AvoirFournisseurService avoirService;

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("avoirs", avoirService.lister());
        return "avoirs/liste";
    }

    @GetMapping("/nouveau")
    public String form(Model model) {
        model.addAttribute("form", new AvoirForm());
        model.addAttribute("avoirsNonImputes", avoirService.listerAvoirsNonImputes());
        return "avoirs/form";
    }

    @PostMapping
    public String creer(@ModelAttribute("form") AvoirForm form, RedirectAttributes ra, Model model) {
        try {
            AvoirFournisseur avoir = avoirService.creer(form);
            ra.addFlashAttribute("success", "Avoir " + avoir.getNumero() + " créé");
            return "redirect:/avoirs-fournisseur";
        } catch (RegleMetierException e) {
            model.addAttribute("error", e.getMessage());
            return "avoirs/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("avoir", avoirService.trouver(id));
        return "avoirs/detail";
    }

    @PostMapping("/{id}/imputer")
    public String imputer(@PathVariable Long id, @RequestParam Long idFacture, RedirectAttributes ra) {
        try {
            avoirService.imputerSurFacture(id, idFacture);
            ra.addFlashAttribute("success", "Avoir imputé sur la facture");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/avoirs-fournisseur/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, @RequestParam String motif, RedirectAttributes ra) {
        try {
            avoirService.annuler(id, motif);
            ra.addFlashAttribute("success", "Avoir annulé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/avoirs-fournisseur/" + id;
    }
}
