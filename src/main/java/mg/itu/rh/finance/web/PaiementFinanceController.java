package mg.itu.rh.finance.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.dto.PaiementForm;
import mg.itu.rh.finance.model.Paiement;
import mg.itu.rh.finance.repository.PaiementRepository;
import mg.itu.rh.finance.service.PaiementFinanceService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/paiements")
@RequiredArgsConstructor
public class PaiementFinanceController {

    private final PaiementFinanceService service;
    private final PaiementRepository paiementRepo;

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("paiements", paiementRepo.findAll(Sort.by(Sort.Direction.DESC, "id")));
        return "paiements/liste";
    }

    @GetMapping("/nouveau")
    public String form(@RequestParam(required = false) Long facture, Model model) {
        PaiementForm form = new PaiementForm();
        if (facture != null) form.setIdFacture(facture);
        model.addAttribute("form", form);
        return "paiements/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") PaiementForm form,
                        BindingResult br, RedirectAttributes ra, Model model) {
        if (br.hasErrors()) return "paiements/form";
        try {
            Paiement p = service.enregistrer(form);
            ra.addFlashAttribute("success", "Paiement " + p.getReference() + " enregistré");
            return "redirect:/factures-fournisseur/" + form.getIdFacture();
        } catch (RegleMetierException e) {
            model.addAttribute("error", e.getMessage());
            return "paiements/form";
        }
    }
}
