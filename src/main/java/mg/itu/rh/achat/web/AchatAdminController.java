package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.repository.DepartementRepository;
import mg.itu.rh.socle.model.CentreCout;
import mg.itu.rh.socle.model.RegleApprobation;
import mg.itu.rh.socle.repository.BudgetRepository;
import mg.itu.rh.socle.repository.CentreCoutRepository;
import mg.itu.rh.socle.repository.RegleApprobationRepository;
import mg.itu.rh.socle.repository.RoleRepository;
import mg.itu.rh.socle.service.BudgetService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Year;

/** Module 1 : /admin/centres-cout, /admin/budgets, /admin/regles-approbation (ADMIN, cf. SecurityConfig). */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AchatAdminController {

    private final CentreCoutRepository centreRepo;
    private final BudgetRepository budgetRepo;
    private final BudgetService budgetService;
    private final RegleApprobationRepository regleRepo;
    private final DepartementRepository departementRepo;
    private final RoleRepository roleRepo;

    // ---------------------------------------------------------------- centres de cout

    @GetMapping("/centres-cout")
    public String centres(Model model) {
        model.addAttribute("centres", centreRepo.findAll(Sort.by("code")));
        model.addAttribute("departements", departementRepo.findByActifTrueOrderByNomAsc());
        return "achats/admin/centres-cout";
    }

    @PostMapping("/centres-cout")
    public String creerCentre(@RequestParam String code, @RequestParam String nom,
                              @RequestParam(required = false) Long idDepartement, RedirectAttributes ra) {
        try {
            if (code.isBlank() || nom.isBlank()) throw new IllegalArgumentException("Code et libellé obligatoires.");
            if (centreRepo.existsByCode(code.trim())) throw new IllegalArgumentException("Le code " + code + " existe déjà.");
            CentreCout c = new CentreCout();
            c.setCode(code.trim().toUpperCase());
            c.setNom(nom.trim());
            if (idDepartement != null) c.setDepartement(departementRepo.findById(idDepartement).orElse(null));
            centreRepo.save(c);
            ra.addFlashAttribute("succes", "Centre de coût " + c.getCode() + " créé.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/centres-cout";
    }

    @PostMapping("/centres-cout/{id}/actif")
    public String basculerCentre(@PathVariable Long id, RedirectAttributes ra) {
        centreRepo.findById(id).ifPresent(c -> {
            c.setActif(!c.isActif());
            centreRepo.save(c);
            ra.addFlashAttribute("succes", "Centre " + c.getCode() + (c.isActif() ? " activé." : " désactivé."));
        });
        return "redirect:/admin/centres-cout";
    }

    // ---------------------------------------------------------------- budgets

    @GetMapping("/budgets")
    @Transactional(readOnly = true)
    public String budgets(Model model) {
        var budgets = budgetRepo.findAll(Sort.by(Sort.Direction.DESC, "annee"));
        budgets.forEach(b -> b.getCentreCout().getCode()); // initialise le proxy
        model.addAttribute("budgets", budgets);
        model.addAttribute("centres", centreRepo.findAll(Sort.by("code")));
        model.addAttribute("anneeCourante", Year.now().getValue());
        return "achats/admin/budgets";
    }

    @PostMapping("/budgets")
    public String enregistrerBudget(@RequestParam Long idCentreCout, @RequestParam Integer annee,
                                    @RequestParam BigDecimal montantAlloue, RedirectAttributes ra) {
        try {
            if (montantAlloue.signum() < 0) throw new IllegalArgumentException("Le montant alloué doit être positif.");
            CentreCout c = centreRepo.findById(idCentreCout).orElseThrow(() -> new IllegalArgumentException("Centre inconnu."));
            budgetService.creerOuMettreAJourBudget(c, Year.of(annee), montantAlloue);
            ra.addFlashAttribute("succes", "Budget " + annee + " de " + c.getCode() + " enregistré.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/budgets";
    }

    // ---------------------------------------------------------------- regles d'approbation

    @GetMapping("/regles-approbation")
    public String regles(Model model) {
        model.addAttribute("regles", regleRepo.findAll(Sort.by("typeDocument", "niveau")));
        model.addAttribute("roles", roleRepo.findAll(Sort.by("code")));
        return "achats/admin/regles-approbation";
    }

    @PostMapping("/regles-approbation")
    public String creerRegle(@RequestParam String typeDocument, @RequestParam Integer niveau,
                             @RequestParam(required = false) BigDecimal montantMin,
                             @RequestParam(required = false) BigDecimal montantMax,
                             @RequestParam String roleRequis,
                             @RequestParam(defaultValue = "false") boolean cumulatif,
                             RedirectAttributes ra) {
        try {
            if (montantMin != null && montantMax != null && montantMin.compareTo(montantMax) > 0) {
                throw new IllegalArgumentException("Le montant minimum dépasse le maximum.");
            }
            RegleApprobation r = new RegleApprobation();
            r.setTypeDocument(typeDocument);
            r.setNiveau(niveau);
            r.setMontantMin(montantMin);
            r.setMontantMax(montantMax);
            r.setRoleRequis(roleRequis);
            r.setCumulatif(cumulatif);
            regleRepo.save(r);
            ra.addFlashAttribute("succes", "Règle ajoutée.");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/regles-approbation";
    }

    @PostMapping("/regles-approbation/{id}/supprimer")
    public String supprimerRegle(@PathVariable Long id, RedirectAttributes ra) {
        regleRepo.deleteById(id);
        ra.addFlashAttribute("succes", "Règle supprimée.");
        return "redirect:/admin/regles-approbation";
    }
}
