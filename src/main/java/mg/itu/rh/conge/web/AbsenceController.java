package mg.itu.rh.conge.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.service.CongesService;
import mg.itu.rh.conge.service.JustificatifAbsenceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@Controller
@RequestMapping("/absences")
@RequiredArgsConstructor
public class AbsenceController {

    private final CongesService service;
    private final JustificatifAbsenceService justificatifService;

    @GetMapping
    public String mesAbsences(Model model) {
        model.addAttribute("absences", service.mesAbsences());
        return "conges/absences";
    }

    @GetMapping("/rh")
    public String justificatifsRh(Model model) {
        model.addAttribute("absences", justificatifService.justificatifsEnAttente());
        return "conges/justificatifs-rh";
    }

    @GetMapping("/new")
    public String nouvelleAbsence() {
        return "conges/absence-form";
    }

    @PostMapping("/maladie")
    public String declarerMaladie(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
            RedirectAttributes ra) {
        try {
            service.declarerMaladie(debut, fin);
            ra.addFlashAttribute("succes", "Absence maladie déclarée. Le justificatif reste à fournir à la RH.");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/absences/new";
        }
        return "redirect:/absences";
    }

    @PostMapping("/{id}/justificatif")
    public String deposerJustificatif(@PathVariable Long id, @RequestParam MultipartFile fichier,
                                      RedirectAttributes ra) {
        try {
            justificatifService.deposer(id, fichier);
            ra.addFlashAttribute("succes", "Justificatif transmis à la RH");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/absences";
    }

    @PostMapping("/{id}/justificatif/decision")
    public String traiterJustificatif(@PathVariable Long id, @RequestParam boolean valider,
                                      RedirectAttributes ra) {
        try {
            justificatifService.traiter(id, valider);
            ra.addFlashAttribute("succes", valider
                    ? "Justificatif validé" : "Justificatif refusé; l'employé peut en transmettre un nouveau");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/absences/rh";
    }
}
