package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.StatutReception;
import mg.itu.rh.achat.service.BonReceptionService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/achats/bons-reception")
public class BonReceptionController {

    private final BonReceptionService service;

    @GetMapping
    public String lister(Model model) {
        List<BonReception> brs = service.findAll();
        model.addAttribute("brs", brs);
        return "achats/bons-reception/liste";
    }

    @PostMapping("/creer-depuis-bc")
    public String creerDepuisBC(@RequestParam Long idBC,
                                @RequestParam(required = false) String observation,
                                RedirectAttributes redirectAttributes) {
        try {
            BonReception br = service.creerDepuisBC(idBC, observation);
            redirectAttributes.addFlashAttribute("success", "Bon de réception créé : " + br.getReference());
            return "redirect:/achats/bons-reception/" + br.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/achats/bons-commande/" + idBC;
        }
    }

    @GetMapping("/{id}")
    public String afficher(@PathVariable Long id, Model model) {
        BonReception br = service.findById(id);
        if (br == null) {
            return "redirect:/achats/bons-reception";
        }
        model.addAttribute("br", br);
        return "achats/bons-reception/detail";
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.valider(id);
            redirectAttributes.addFlashAttribute("success", "Bon de réception validé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-reception/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.annuler(id);
            redirectAttributes.addFlashAttribute("success", "Bon de réception annulé");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-reception/" + id;
    }

    @PostMapping("/{id}/rejeter")
    public String rejeter(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.rejeter(id);
            redirectAttributes.addFlashAttribute("success", "Bon de réception rejeté");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/bons-reception/" + id;
    }

    @GetMapping("/par-statut")
    public String parStatut(@RequestParam StatutReception statut, Model model) {
        List<BonReception> brs = service.findByStatut(statut);
        model.addAttribute("brs", brs);
        model.addAttribute("statut", statut);
        return "achats/bons-reception/liste";
    }
}
