package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonRetour;
import mg.itu.rh.achat.service.BonRetourService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/achats/bons-retour")
public class BonRetourController {

    private final BonRetourService service;

    @GetMapping
    public String lister(Model model) {
        List<BonRetour> retours = service.findAll();
        model.addAttribute("retours", retours);
        return "achats/bons-retour/liste";
    }

    @PostMapping("/creer")
    public String creer(@RequestParam Long idBR,
                        @RequestParam String designation,
                        @RequestParam Integer quantite,
                        @RequestParam String motifRetour,
                        RedirectAttributes redirectAttributes) {
        try {
            BonRetour retour = service.creer(idBR, designation, quantite, motifRetour);
            redirectAttributes.addFlashAttribute("success", "Bon de retour créé : " + retour.getReference());
            return "redirect:/achats/bons-retour/" + retour.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/achats/bons-reception/" + idBR;
        }
    }

    @GetMapping("/{id}")
    public String afficher(@PathVariable Long id, Model model) {
        BonRetour retour = service.findById(id);
        if (retour == null) {
            return "redirect:/achats/bons-retour";
        }
        model.addAttribute("retour", retour);
        return "achats/bons-retour/detail";
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.supprimer(id);
            redirectAttributes.addFlashAttribute("success", "Bon de retour supprimé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-retour";
    }

    @GetMapping("/par-br")
    public String parBR(@RequestParam Long idBR, Model model) {
        List<BonRetour> retours = service.findByBonReception(idBR);
        model.addAttribute("retours", retours);
        model.addAttribute("idBR", idBR);
        return "achats/bons-retour/liste";
    }
}
