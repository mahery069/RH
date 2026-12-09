package mg.itu.rh.finance.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.dto.FactureForm;
import mg.itu.rh.finance.dto.RapprochementLigneDto;
import mg.itu.rh.finance.model.Facture;
import mg.itu.rh.finance.service.FactureFinanceService;
import mg.itu.rh.finance.service.RapprochementTroisPiecesService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.util.List;

@Controller("financeFactureFournisseurController")
@RequestMapping("/factures-fournisseur")
@RequiredArgsConstructor
public class FactureFournisseurController {

    private final FactureFinanceService factureService;
    private final RapprochementTroisPiecesService rapprochementService;

    @GetMapping
    public String liste(Model model, @PageableDefault(size = 20) Pageable pageable) {
        model.addAttribute("page", factureService.lister(null, pageable));
        return "factures/liste";
    }

    @GetMapping("/nouvelle")
    public String formNouvelle(@RequestParam(required = false) Long bc, Model model) {
        FactureForm form = (bc != null) ? factureService.prefillDepuisBc(bc) : new FactureForm();
        model.addAttribute("form", form);
        return "factures/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") FactureForm form,
                        BindingResult br, RedirectAttributes ra, Model model) {
        if (br.hasErrors()) {
            return "factures/form";
        }
        try {
            Facture f = factureService.creer(form);
            ra.addFlashAttribute("success", "Facture " + f.getReference() + " créée");
            return "redirect:/factures-fournisseur/" + f.getId();
        } catch (RegleMetierException e) {
            model.addAttribute("error", e.getMessage());
            return "factures/form";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Facture f = factureService.trouver(id);
        List<RapprochementLigneDto> lignes = rapprochementService.comparer(id);
        model.addAttribute("facture", f);
        model.addAttribute("lignesRapprochement", lignes);
        model.addAttribute("aRouge", lignes.stream().anyMatch(l -> "ROUGE".equals(l.getFeu())));
        return "factures/detail";
    }

    @PostMapping("/{id}/rapprocher")
    public String rapprocher(@PathVariable Long id, RedirectAttributes ra) {
        try {
            factureService.rapprocher(id);
            ra.addFlashAttribute("success", "Rapprochement effectué");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/factures-fournisseur/" + id;
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id, RedirectAttributes ra) {
        try {
            factureService.valider(id);
            ra.addFlashAttribute("success", "Facture validée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/factures-fournisseur/" + id;
    }

    @PostMapping("/{id}/exception")
    public String exception(@PathVariable Long id,
                            @RequestParam Long idLigne,
                            @RequestParam String motif,
                            RedirectAttributes ra) {
        try {
            rapprochementService.autoriserException(id, idLigne, motif);
            ra.addFlashAttribute("success", "Exception autorisée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/factures-fournisseur/" + id;
    }
}
