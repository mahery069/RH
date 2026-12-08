package mg.itu.rh.contrat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.contrat.model.Onboarding;
import mg.itu.rh.contrat.model.StatutTache;
import mg.itu.rh.contrat.service.OnboardingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/onboardings")
@RequiredArgsConstructor
public class OnboardingController {

    private final OnboardingService onboardingService;
    private final AccessGuard guard;

    /** 1. Liste des intégrations en cours */
    @GetMapping
    public String lister(Model model) {
        guard.requireRole("RH", "ADMIN");
        model.addAttribute("onboardings", onboardingService.listerEnCours());
        return "onboardings/liste";
    }

    /** 2. Fiche de détail d'une intégration (et sa checklist) */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        guard.requireRole("RH", "ADMIN");
        Onboarding onboarding = onboardingService.getById(id);
        model.addAttribute("onboarding", onboarding);
        model.addAttribute("statutsTache", StatutTache.values());
        return "onboardings/fiche";
    }

    /** 3. Action de mise à jour d'une tâche (Statut + Date) */
    @PostMapping("/{oid}/taches/{tid}")
    public String mettreAJourTache(@PathVariable Long oid,
                                   @PathVariable Long tid,
                                   @RequestParam StatutTache statut,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateRealisation,
                                   RedirectAttributes redirectAttributes) {
        guard.requireRole("RH", "ADMIN");
        try {
            onboardingService.mettreAJourTache(oid, tid, statut, dateRealisation);
            redirectAttributes.addFlashAttribute("successMessage", "Tâche mise à jour avec succès.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/onboardings/" + oid;
    }

    /** 4. Action de clôture globale de l'onboarding */
    @PostMapping("/{id}/terminer")
    public String terminerIntegration(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        guard.requireRole("RH", "ADMIN");
        try {
            onboardingService.terminer(id);
            redirectAttributes.addFlashAttribute("successMessage", "L'intégration a été clôturée avec succès.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/onboardings/" + id;
    }
}