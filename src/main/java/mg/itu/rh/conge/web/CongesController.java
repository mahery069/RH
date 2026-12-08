package mg.itu.rh.conge.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.service.CongesService;
import mg.itu.rh.conge.service.RemplacantService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import mg.itu.rh.socle.UtilisateurCourant;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/conges")
@RequiredArgsConstructor
public class CongesController {

    private final CongesService service;
    private final UtilisateurCourant utilisateurCourant;
    private final RemplacantService remplacantService;

    @GetMapping("/demandes")
    public String mesDemandes(Model model) {
        model.addAttribute("demandes", service.mesDemandes());
        return "conges/demandes";
    }

    @GetMapping("/demandes/new")
    public String nouvelleDemande(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
            Model model) {
        model.addAttribute("types", service.typesActifs());
        model.addAttribute("debut", debut);
        model.addAttribute("fin", fin);
        return "conges/demande-form";
    }

    @PostMapping("/demandes")
    public String soumettre(@RequestParam Long typeId,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
                            @RequestParam(defaultValue = "false") boolean demiDebut,
                            @RequestParam(defaultValue = "false") boolean demiFin,
                            @RequestParam String motif,
                            @RequestParam(required = false) Long remplacantId,
                            @RequestParam(defaultValue = "false") boolean soumissionDirecteRh,
                            RedirectAttributes ra) {
        try {
            var demande = service.soumettre(typeId, debut, fin, demiDebut, demiFin, motif, remplacantId, soumissionDirecteRh);
            String message = soumissionDirecteRh 
                ? "Demande soumise directement à la RH" 
                : "Demande soumise au circuit de validation";
            if (demande.getStatut() == mg.itu.rh.conge.model.DemandeConge.Statut.APPROUVEE) {
                message = "Demande approuvée automatiquement";
            }
            ra.addFlashAttribute("succes", message);
            return "redirect:/conges/demandes/" + demande.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/conges/demandes/new";
        }
    }

    @GetMapping("/demandes/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("demande", service.getDemande(id));
        model.addAttribute("peutVeto", service.peutOpposerVeto(id));
        model.addAttribute("peutAnnuler", service.peutAnnuler(id));
        return "conges/demande-fiche";
    }

    @PostMapping("/demandes/{id}/annuler")
    public String annuler(@PathVariable Long id, @RequestParam(required = false) String motif,
                          RedirectAttributes ra) {
        try {
            service.annuler(id, motif);
            ra.addFlashAttribute("succes", "Demande annulée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/conges/demandes";
    }

    @GetMapping("/a-valider")
    public String demandesEnAttente(Model model) {
        model.addAttribute("demandes", service.demandesAValider());
        model.addAttribute("roleCourant", utilisateurCourant.getRole());
        return "conges/a-valider";
    }

    @GetMapping("/planning")
    public String planning(@RequestParam(required = false) String mois, Model model) {
        YearMonth periode = mois == null || mois.isBlank() ? YearMonth.now() : YearMonth.parse(mois);
        model.addAttribute("periode", periode);
        model.addAttribute("presence", service.presenceEquipe(periode));
        try {
            model.addAttribute("planningAuto", service.genererPlanningAutomatique(periode.getYear(), periode.getMonthValue(), true));
        } catch (Exception e) {
            model.addAttribute("planningAuto", null);
        }
        return "conges/planning";
    }

    @PostMapping("/demandes/{id}/decision")
    public String decision(@PathVariable Long id, @RequestParam boolean approuver,
                           @RequestParam(required = false) String commentaire, RedirectAttributes ra) {
        try {
            if ("MANAGER".equals(utilisateurCourant.getRole())) {
                service.traiterParManager(id, approuver, commentaire);
            } else {
                service.traiterParRh(id, approuver, commentaire);
            }
            ra.addFlashAttribute("succes", approuver ? "Demande approuvée" : "Demande refusée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/conges/a-valider";
    }

    @PostMapping("/demandes/{id}/veto")
    public String veto(@PathVariable Long id, @RequestParam String commentaire, RedirectAttributes ra) {
        try {
            service.opposerVetoAutomatique(id, commentaire);
            ra.addFlashAttribute("succes", "Veto enregistré; le solde a été restitué");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/conges/demandes/" + id;
    }

    @GetMapping("/equipe")
    public String equipe(Model model) {
        model.addAttribute("employes", service.employesPourAffectationManager());
        return "conges/equipe";
    }

    @PostMapping("/equipe/{employeId}/manager")
    public String affecterManager(@PathVariable Long employeId, @RequestParam Long managerId,
                                 RedirectAttributes ra) {
        try {
            service.affecterManager(employeId, managerId);
            ra.addFlashAttribute("succes", "Manager affecté pour les validations de congés");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/conges/equipe";
    }

    @GetMapping("/mon-solde")
    public String monSolde(Model model) {
        model.addAttribute("soldes", service.mesSoldes());
        return "conges/mon-solde";
    }

    @GetMapping("/droits")
    public String droits(Model model) {
        return monSolde(model);
    }

    @GetMapping("/types")
    public String types(Model model) {
        model.addAttribute("types", service.typesActifs());
        return "conges/types";
    }

    @GetMapping("/api/simulation")
    @ResponseBody
    public Map<String, Object> simulation(@RequestParam Long type,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
                                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
                                          @RequestParam(defaultValue = "false") boolean demiDebut,
                                          @RequestParam(defaultValue = "false") boolean demiFin,
                                          @RequestParam(required = false) Long employeId) {
        var simulation = service.simuler(type, debut, fin, demiDebut, demiFin, employeId);
        return Map.of("nbJours", simulation.nbJours(), "soldeAvant", simulation.soldeAvant(),
                "soldeApres", simulation.soldeApres(), "chevauchements", simulation.chevauchement(),
                "tauxPresenceMin", simulation.tauxPresenceMinEquipe(),
                "decisionPrevue", simulation.decisionPrevue(), "motifs", simulation.motifs());
    }

    @GetMapping("/api/presence")
    @ResponseBody
    public java.util.List<CongesService.TauxPresenceJour> presence(
            @RequestParam(required = false) String mois) {
        YearMonth periode = mois == null || mois.isBlank() ? YearMonth.now() : YearMonth.parse(mois);
        return service.presenceEquipe(periode);
    }

    @GetMapping("/api/suggestions")
    @ResponseBody
    public java.util.List<CongesService.SuggestionConge> suggestions(
            @RequestParam Long typeId, @RequestParam int nbJours,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate apres) {
        return service.suggererPeriodes(typeId, nbJours, apres == null ? LocalDate.now() : apres);
    }

    @GetMapping("/api/remplacants")
    @ResponseBody
    public List<mg.itu.rh.contrat.model.Employe> remplacantsDisponibles(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return remplacantService.trouverRemplacantsPotentiels(debut, fin);
    }
}
