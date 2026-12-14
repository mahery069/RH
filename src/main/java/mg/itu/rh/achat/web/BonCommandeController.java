package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.StatutBonCommande;
import mg.itu.rh.achat.port.BonCommandeQueryPort;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.service.BonCommandeService;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/bons-commande")
public class BonCommandeController {

    private final BonCommandeQueryPort port;
    private final BonCommandeService service;
    private final BonCommandeRepository bcRepo;

    @GetMapping
    public String liste(@RequestParam(required = false) String statut, Model model) {
        List<BonCommande> bcs;
        if (statut != null && !statut.isBlank()) {
            try {
                bcs = bcRepo.findByStatut(StatutBonCommande.valueOf(statut));
            } catch (IllegalArgumentException e) {
                bcs = bcRepo.findAll(Sort.by(Sort.Direction.DESC, "id"));
            }
        } else {
            bcs = bcRepo.findAll(Sort.by(Sort.Direction.DESC, "id"));
        }
        model.addAttribute("bcs", bcs);
        model.addAttribute("statut", statut);
        return "bons-commande/liste";
    }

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
