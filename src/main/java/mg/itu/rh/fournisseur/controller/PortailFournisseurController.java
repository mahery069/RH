package mg.itu.rh.fournisseur.controller;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.fournisseur.dto.ProformaForm;
import mg.itu.rh.fournisseur.model.Consultation;
import mg.itu.rh.fournisseur.model.Proforma;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.service.JetonPortailService;
import mg.itu.rh.fournisseur.service.ProformaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

/**
 * Portail fournisseur (WOW 2 bis) : page publique, sans authentification,
 * accessible uniquement via un jeton HMAC a duree limite.
 */
@Controller
@RequiredArgsConstructor
@RequestMapping("/portail/fournisseur")
public class PortailFournisseurController {

    private final JetonPortailService jetons;
    private final ProformaService proformaService;
    private final DemandeAchatQueryPort daPort;
    private final mg.itu.rh.fournisseur.repository.ProformaRepository proformaRepo;
    private final mg.itu.rh.fournisseur.repository.ConsultationFournisseurRepository cfRepo;
    private final mg.itu.rh.fournisseur.repository.ConsultationRepository consultationRepo;

    @GetMapping
    public String formulaire(@RequestParam String jeton, Model model, RedirectAttributes ra) {
        JetonPortailService.Jeton j;
        try {
            j = jetons.verifier(jeton);
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "portail/erreur";
        }
        Consultation c = consultationRepo.findById(j.idConsultation()).orElse(null);
        if (c == null || c.getStatut() != mg.itu.rh.fournisseur.model.StatutConsultation.OUVERTE) {
            model.addAttribute("message", "Cette consultation n'est plus ouverte.");
            return "portail/erreur";
        }

        ProformaForm form = new ProformaForm();
        form.setIdFournisseur(j.idFournisseur());
        form.setDateOffre(LocalDate.now());
        var cf = cfRepo.findByConsultationIdAndFournisseurId(j.idConsultation(), j.idFournisseur());
        model.addAttribute("fournisseur", cf.map(x -> x.getFournisseur().getRaisonSociale()).orElse("Fournisseur"));
        model.addAttribute("consultation", c);
        model.addAttribute("jeton", jeton);
        daPort.trouverApprouvee(c.getIdDa()).ifPresent(da -> {
            for (DemandeAchatQueryPort.LigneDa l : da.lignes()) {
                ProformaForm.Ligne pl = new ProformaForm.Ligne();
                pl.setIdDaLigne(l.idLigne());
                pl.setIdArticle(l.idArticle());
                pl.setDesignation(l.designation());
                pl.setQuantite(l.quantite());
                form.getLignes().add(pl);
            }
        });
        model.addAttribute("form", form);
        boolean dejaSaisi = proformaRepo.existsByConsultationIdAndFournisseurId(j.idConsultation(), j.idFournisseur());
        model.addAttribute("dejaSaisi", dejaSaisi);
        return "portail/fournisseur-form";
    }

    @PostMapping
    public String soumettre(@RequestParam String jeton, @ModelAttribute("form") ProformaForm form,
                            @RequestParam(required = false) MultipartFile piece,
                            Model model, RedirectAttributes ra) {
        JetonPortailService.Jeton j;
        try {
            j = jetons.verifier(jeton);
        } catch (IllegalArgumentException e) {
            model.addAttribute("message", e.getMessage());
            return "portail/erreur";
        }
        try {
            Consultation c = consultationRepo.findById(j.idConsultation())
                    .orElseThrow(() -> new RegleMetierException("Consultation introuvable."));
            if (!j.idFournisseur().equals(form.getIdFournisseur())) {
                throw new RegleMetierException("Le formulaire ne correspond pas au fournisseur consulté.");
            }
            Proforma p = proformaService.enregistrer(j.idConsultation(), j.idFournisseur(), form.versDto());
            if (piece != null && !piece.isEmpty()) proformaService.joindrePieceJointe(p.getId(), piece);
            model.addAttribute("reference", c.getReference());
            return "portail/succes";
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("jeton", jeton);
            model.addAttribute("form", form);
            return formulaire(jeton, model, ra);
        }
    }
}
