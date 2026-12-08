package mg.itu.rh.socle.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.service.AlerteFinContratService;
import mg.itu.rh.socle.service.ParametreServiceImpl;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/parametres")
@RequiredArgsConstructor
public class ParametreController {

    private final ParametreServiceImpl service;
    private final AlerteFinContratService alerteFinContratService;

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("parametres", service.lister());
        return "admin/parametres/liste";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @RequestParam String valeur, RedirectAttributes ra) {
        try {
            service.modifier(id, valeur);
            ra.addFlashAttribute("succes", "Parametre modifie");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/parametres";
    }

    @PostMapping("/verifier-alertes-fin-contrat")
    public String verifierAlertesFinContrat(RedirectAttributes ra) {
        try {
            alerteFinContratService.verifierContratsExpirant();
            ra.addFlashAttribute("succes", "Vérification des alertes de fin de contrat effectuée");
        } catch (Exception e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/parametres";
    }
}