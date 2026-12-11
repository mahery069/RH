package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.port.BonCommandeQueryPort;
import mg.itu.rh.achat.service.BonCommandeService;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/bons-commande")
public class BonCommandeController {

    private final BonCommandeQueryPort port;
    private final BonCommandeService service;

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        return port.trouver(id).map(bc -> {
            model.addAttribute("bc", bc);
            // Should spec §2 : comparaison avec la version d'origine et liste des avenants
            if (bc.idBcOrigine() != null) {
                model.addAttribute("origine", port.trouver(bc.idBcOrigine()).orElse(null));
            }
            model.addAttribute("avenants", port.avenants(bc.id()));
            return "bons-commande/detail";
        }).orElseGet(() -> {
            ra.addFlashAttribute("erreur", "Bon de commande introuvable.");
            return "redirect:/consultations";
        });
    }

    @PostMapping("/{id}/envoyer")
    public String envoyer(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.marquerEnvoye(id);
            ra.addFlashAttribute("succes", "Bon de commande marqué comme envoyé.");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/bons-commande/" + id;
    }
}
