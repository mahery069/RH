package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.Facture;
import mg.itu.rh.achat.model.StatutFacture;
import mg.itu.rh.achat.service.FactureService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller("achatFactureFournisseurController")
@RequiredArgsConstructor
@RequestMapping("/achats/factures")
public class FactureFournisseurController {

    private final FactureService service;

    @GetMapping
    public String lister(Model model) {
        List<Facture> factures = service.findAll();
        model.addAttribute("factures", factures);
        return "achats/factures/liste";
    }

    @PostMapping("/creer-depuis-br")
    public String creerDepuisBR(@RequestParam Long idBR,
                                 @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate dateFacture,
                                 @RequestParam(required = false) String numeroFactureFournisseur,
                                 RedirectAttributes redirectAttributes) {
        try {
            Facture facture = service.creerDepuisBR(idBR, dateFacture, numeroFactureFournisseur);
            redirectAttributes.addFlashAttribute("success", "Facture créée : " + facture.getReference());
            return "redirect:/achats/factures/" + facture.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/achats/bons-reception/" + idBR;
        }
    }

    @GetMapping("/{id}")
    public String afficher(@PathVariable Long id, Model model) {
        Facture facture = service.findById(id);
        if (facture == null) {
            return "redirect:/achats/factures";
        }
        model.addAttribute("facture", facture);
        return "achats/factures/detail";
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.valider(id);
            redirectAttributes.addFlashAttribute("success", "Facture validée");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/factures/" + id;
    }

    @PostMapping("/{id}/marquer-payee")
    public String marquerPayee(@PathVariable Long id,
                               @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate datePaiement,
                               RedirectAttributes redirectAttributes) {
        try {
            service.marquerPayee(id, datePaiement);
            redirectAttributes.addFlashAttribute("success", "Facture marquée payée");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/factures/" + id;
    }

    @PostMapping("/{id}/rejeter")
    public String rejeter(@PathVariable Long id, @RequestParam String motif, RedirectAttributes redirectAttributes) {
        try {
            service.rejeter(id, motif);
            redirectAttributes.addFlashAttribute("success", "Facture rejetée");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/factures/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.annuler(id);
            redirectAttributes.addFlashAttribute("success", "Facture annulée");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/factures/" + id;
    }

    @GetMapping("/par-statut")
    public String parStatut(@RequestParam StatutFacture statut, Model model) {
        List<Facture> factures = service.findByStatut(statut);
        model.addAttribute("factures", factures);
        model.addAttribute("statut", statut);
        return "achats/factures/liste";
    }
}
