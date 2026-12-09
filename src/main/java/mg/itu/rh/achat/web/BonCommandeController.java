package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.StatutBonCommande;
import mg.itu.rh.achat.service.BonCommandeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/achats/bons-commande")
public class BonCommandeController {

    private final BonCommandeService service;

    @GetMapping
    public String lister(Model model) {
        List<BonCommande> bons = service.findAll();
        model.addAttribute("bons", bons);
        return "achats/bons-commande/liste";
    }

    @GetMapping("/nouveau")
    public String formulaireCreation(Model model) {
        model.addAttribute("statuts", StatutBonCommande.values());
        return "achats/bons-commande/formulaire";
    }

    @PostMapping("/creer-depuis-demande")
    public String creerDepuisDemande(@RequestParam Long idDemande, 
                                     @RequestParam Long idFournisseur,
                                     RedirectAttributes redirectAttributes) {
        try {
            BonCommande bc = service.creerDepuisDemande(idDemande, idFournisseur);
            redirectAttributes.addFlashAttribute("success", "Bon de commande créé : " + bc.getReference());
            return "redirect:/achats/bons-commande/" + bc.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/achats/demandes/" + idDemande;
        }
    }

    @GetMapping("/{id}")
    public String afficher(@PathVariable Long id, Model model) {
        BonCommande bc = service.findById(id);
        if (bc == null) {
            return "redirect:/achats/bons-commande";
        }
        model.addAttribute("bc", bc);
        return "achats/bons-commande/detail";
    }

    @PostMapping("/{id}/envoyer")
    public String envoyer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.envoyer(id);
            redirectAttributes.addFlashAttribute("success", "Bon de commande envoyé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-commande/" + id;
    }

    @PostMapping("/{id}/accepter")
    public String accepter(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.accepter(id);
            redirectAttributes.addFlashAttribute("success", "Bon de commande accepté");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-commande/" + id;
    }

    @PostMapping("/{id}/rejeter")
    public String rejeter(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.rejeter(id);
            redirectAttributes.addFlashAttribute("success", "Bon de commande rejeté");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-commande/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.annuler(id);
            redirectAttributes.addFlashAttribute("success", "Bon de commande annulé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-commande/" + id;
    }

    @PostMapping("/{id}/livraison-partielle")
    public String livraisonPartielle(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.marquerLivraisonPartielle(id);
            redirectAttributes.addFlashAttribute("success", "Livraison partielle marquée");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-commande/" + id;
    }

    @PostMapping("/{id}/livraison-totale")
    public String livraisonTotale(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.marquerLivraisonTotale(id);
            redirectAttributes.addFlashAttribute("success", "Livraison totale marquée");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-commande/" + id;
    }

    @GetMapping("/par-statut")
    public String parStatut(@RequestParam StatutBonCommande statut, Model model) {
        List<BonCommande> bons = service.findByStatut(statut);
        model.addAttribute("bons", bons);
        model.addAttribute("statut", statut);
        return "achats/bons-commande/liste";
    }
}
