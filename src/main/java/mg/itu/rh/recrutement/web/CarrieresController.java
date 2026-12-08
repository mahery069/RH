package mg.itu.rh.recrutement.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.recrutement.service.CandidatureService;
import mg.itu.rh.recrutement.service.OffreRecrutementService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/carrieres")
@RequiredArgsConstructor
public class CarrieresController {

    private final OffreRecrutementRepository offreRepo;
    private final OffreRecrutementService offreService;
    private final CandidatureService candidatureService;

    @GetMapping
    public String liste(Model model) {
        List<OffreRecrutement> offres = offreService.listerPubliques();
        model.addAttribute("offres", offres);
        return "carrieres/liste";
    }

    @GetMapping("/{idOffre}")
    public String detail(@PathVariable Long idOffre, Model model) {
        model.addAttribute("offre", offreRepo.findById(idOffre)
                .filter(offre -> offre.isOuverteAuxCandidatures())
                .orElseThrow(() -> new RegleMetierException("Offre introuvable ou non publiee : " + idOffre)));
        return "carrieres/fiche";
    }

    @PostMapping("/{idOffre}/postuler")
    public String postuler(@PathVariable Long idOffre,
                          @RequestParam String prenom,
                          @RequestParam String nom,
                          @RequestParam String email,
                          @RequestParam MultipartFile cv,
                          RedirectAttributes ra) {
        try {
            Candidature c = candidatureService.creer(idOffre, prenom, nom, email, cv);
            ra.addFlashAttribute("succes", "Candidature enregistrée avec succès : " + c.getId());
            return "redirect:/carrieres/" + idOffre;
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/carrieres/" + idOffre;
        }
    }
}
