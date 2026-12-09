package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.DemandeAchat;
import mg.itu.rh.achat.model.LigneDemandeAchat;
import mg.itu.rh.achat.model.StatutDemandeAchat;
import mg.itu.rh.achat.service.DemandeAchatService;
import mg.itu.rh.socle.model.CentreCout;
import mg.itu.rh.socle.repository.CentreCoutRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/achats/demandes")
public class DemandeAchatController {

    private final DemandeAchatService service;
    private final CentreCoutRepository centreCoutRepo;

    @GetMapping
    public String lister(Model model) {
        List<DemandeAchat> demandes = service.findAll();
        model.addAttribute("demandes", demandes);
        return "achats/demandes/liste";
    }

    @GetMapping("/nouvelle")
    public String formulaireCreation(Model model) {
        model.addAttribute("demande", new DemandeAchat());
        model.addAttribute("centresCout", centreCoutRepo.findAll());
        model.addAttribute("statuts", StatutDemandeAchat.values());
        return "achats/demandes/formulaire";
    }

    @PostMapping("/nouvelle")
    public String creer(@ModelAttribute DemandeAchat demande,
                        @RequestParam List<LigneDemandeAchat> lignes,
                        RedirectAttributes redirectAttributes) {
        try {
            service.creerDemande(demande, lignes);
            redirectAttributes.addFlashAttribute("success", "Demande créée avec succès");
            return "redirect:/achats/demandes";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/achats/demandes/nouvelle";
        }
    }

    @GetMapping("/{id}")
    public String afficher(@PathVariable Long id, Model model) {
        DemandeAchat demande = service.findById(id);
        if (demande == null) {
            return "redirect:/achats/demandes";
        }
        model.addAttribute("demande", demande);
        return "achats/demandes/detail";
    }

    @PostMapping("/{id}/soumettre")
    public String soumettre(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.soumettrePourValidation(id);
            redirectAttributes.addFlashAttribute("success", "Demande soumise pour validation");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/demandes/" + id;
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id,
                         @RequestParam StatutDemandeAchat nouveauStatut,
                         RedirectAttributes redirectAttributes) {
        try {
            service.validerEtape(id, nouveauStatut);
            redirectAttributes.addFlashAttribute("success", "Demande validée");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/demandes/" + id;
    }

    @PostMapping("/{id}/rejeter")
    public String rejeter(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.rejeter(id);
            redirectAttributes.addFlashAttribute("success", "Demande rejetée");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/demandes/" + id;
    }

    @PostMapping("/{id}/convertir")
    public String convertir(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.convertirEnBC(id);
            redirectAttributes.addFlashAttribute("success", "Demande convertie en Bon de Commande");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/achats/demandes/" + id;
    }

    @GetMapping("/par-statut")
    public String parStatut(@RequestParam StatutDemandeAchat statut, Model model) {
        List<DemandeAchat> demandes = service.findByStatut(statut);
        model.addAttribute("demandes", demandes);
        model.addAttribute("statut", statut);
        return "achats/demandes/liste";
    }
}
