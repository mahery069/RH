package mg.itu.rh.finance.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.model.FactureClient;
import mg.itu.rh.finance.model.FactureClientLigne;
import mg.itu.rh.finance.service.FactureClientService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller("financeFactureClientController")
@RequestMapping("/factures-client")
@RequiredArgsConstructor
public class FactureClientController {

    private final FactureClientService factureService;

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("factures", factureService.lister());
        return "factures-client/liste";
    }

    @GetMapping("/nouvelle")
    public String form(Model model) {
        model.addAttribute("facture", new FactureClient());
        return "factures-client/form";
    }

    @PostMapping
    public String creer(@ModelAttribute FactureClient facture,
                        @RequestParam List<Long> lignesIds,
                        @RequestParam List<String> lignesDesignations,
                        @RequestParam List<java.math.BigDecimal> lignesQuantites,
                        @RequestParam List<java.math.BigDecimal> lignesPrix,
                        RedirectAttributes ra, Model model) {
        try {
            // Construire les lignes depuis les paramètres du formulaire
            List<FactureClientLigne> lignes = java.util.stream.IntStream.range(0, lignesIds.size())
                    .mapToObj(i -> {
                        FactureClientLigne ligne = new FactureClientLigne();
                        ligne.setDesignation(lignesDesignations.get(i));
                        ligne.setQuantite(lignesQuantites.get(i));
                        ligne.setPrixUnitaireHt(lignesPrix.get(i));
                        ligne.setTauxTva(new java.math.BigDecimal("20.00"));
                        
                        // Calculer HT, TVA, TTC
                        java.math.BigDecimal ht = ligne.getQuantite().multiply(ligne.getPrixUnitaireHt());
                        java.math.BigDecimal tva = ht.multiply(ligne.getTauxTva())
                                .divide(new java.math.BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
                        ligne.setMontantHt(ht);
                        ligne.setMontantTva(tva);
                        ligne.setMontantTtc(ht.add(tva));
                        return ligne;
                    })
                    .toList();

            FactureClient f = factureService.creer(facture, lignes);
            ra.addFlashAttribute("success", "Facture client " + f.getNumero() + " créée");
            return "redirect:/factures-client/" + f.getId();
        } catch (RegleMetierException e) {
            model.addAttribute("error", e.getMessage());
            return "factures-client/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        FactureClient facture = factureService.trouver(id);
        model.addAttribute("facture", facture);
        model.addAttribute("lignes", factureService.getLignes(id));
        return "factures-client/detail";
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id, RedirectAttributes ra) {
        try {
            factureService.valider(id);
            ra.addFlashAttribute("success", "Facture validée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/factures-client/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, @RequestParam String motif, RedirectAttributes ra) {
        try {
            factureService.annuler(id, motif);
            ra.addFlashAttribute("success", "Facture annulée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/factures-client/" + id;
    }
}
