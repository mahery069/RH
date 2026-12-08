package mg.itu.rh.recrutement.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.service.OffreRecrutementService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequestMapping("/offres")
@RequiredArgsConstructor
public class OffreRecrutementController {

    private final OffreRecrutementService service;

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("offres", service.listerActives());
        return "offres/liste";
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        model.addAttribute("offre", service.getById(id));
        return "offres/fiche";
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model, RedirectAttributes ra) {
        try {
            OffreRecrutement offre = service.getById(id);
            if (offre.getStatut() != mg.itu.rh.recrutement.model.StatutOffre.BROUILLON) {
                throw new RegleMetierException("Seule une offre en brouillon peut être modifiée");
            }
            model.addAttribute("offre", offre);
            return "offres/form";
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/offres/" + id;
        }
    }

    @PostMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id,
                           @RequestParam String intitule,
                           @RequestParam(required = false) String description,
                           @RequestParam(required = false) String lieu,
                           RedirectAttributes ra) {
        try {
            service.modifier(id, intitule, description, lieu);
            ra.addFlashAttribute("succes", "Offre modifiee");
            return "redirect:/offres/" + id;
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/offres/" + id + "/edit";
        }
    }

    @PostMapping("/{id}/publier")
    public String publier(@PathVariable Long id,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate datePublication,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateCloture,
                          RedirectAttributes ra) {
        try {
            OffreRecrutement offre = service.publier(id, datePublication, dateCloture);
            ra.addFlashAttribute("succes", "Offre " + offre.getReference() + " publiee");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/offres/" + id;
    }

    @PostMapping("/{id}/cloturer")
    public String cloturer(@PathVariable Long id, @RequestParam(required = false) String motif, RedirectAttributes ra) {
        try {
            service.cloturer(id, motif == null || motif.isBlank() ? "Cloture manuelle" : motif);
            ra.addFlashAttribute("succes", "Offre cloturee");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/offres/" + id;
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, @RequestParam(required = false) String motif, RedirectAttributes ra) {
        try {
            service.annuler(id, motif);
            ra.addFlashAttribute("succes", "Offre annulee");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/offres/" + id;
    }
}
