package mg.itu.rh.dossier.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.dossier.model.HabilitationDossier;
import mg.itu.rh.dossier.service.DossierService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class DossierController {

    private final DossierService service;
    private final UtilisateurCourant utilisateurCourant;
    private final UtilisateurRepository utilisateurRepo;

    @GetMapping("/dossiers")
    public String dossiers(@RequestParam(required = false) String q,
                           @RequestParam(required = false) String statut,
                           @RequestParam(required = false) Long departementId,
                           @RequestParam(defaultValue = "0") int page, Model model) {
        Page<DossierService.DossierLigne> result = service.rechercher(q, statut, departementId, page, 20);
        model.addAttribute("employes", result);
        model.addAttribute("q", q);
        model.addAttribute("statut", statut);
        model.addAttribute("departementId", departementId);
        model.addAttribute("departements", service.departements());
        model.addAttribute("statuts", StatutEmploye.values());
        return "dossiers/liste";
    }

    @GetMapping("/dossiers/{id}")
    public String dossier(@PathVariable Long id, Model model) {
        var fiche = service.fiche(id);
        model.addAttribute("fiche", fiche);
        model.addAttribute("employe", fiche.employe());
        model.addAttribute("info", fiche.info());
        model.addAttribute("contacts", fiche.contacts());
        model.addAttribute("contrats", fiche.contrats());
        model.addAttribute("affectations", fiche.affectations());
        model.addAttribute("documentsVisibles", fiche.documentsVisibles());
        return "dossiers/fiche";
    }

    @PostMapping("/dossiers/{id}/coordonnees")
    public String modifierCoordonnees(@PathVariable Long id,
                                      @RequestParam(required = false) String situationFamiliale,
                                      @RequestParam(required = false) Integer nombreEnfants,
                                      @RequestParam(required = false) String nationalite,
                                      @RequestParam(required = false) String numeroPieceIdentite,
                                      @RequestParam(required = false) String adresse,
                                      @RequestParam(required = false) String ville,
                                      @RequestParam(required = false) String telephone,
                                      @RequestParam(required = false) String emailPerso,
                                      RedirectAttributes ra) {
        try {
            service.modifierCoordonnees(id, situationFamiliale, nombreEnfants, nationalite,
                    numeroPieceIdentite, adresse, ville, telephone, emailPerso);
            ra.addFlashAttribute("succes", "Coordonnées enregistrées");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/dossiers/" + id;
    }

    @PostMapping("/dossiers/{id}/contacts")
    public String ajouterContact(@PathVariable Long id, @RequestParam String nom,
                                 @RequestParam String lienParente, @RequestParam String telephone,
                                 RedirectAttributes ra) {
        try {
            service.ajouterContact(id, nom, lienParente, telephone);
            ra.addFlashAttribute("succes", "Contact d'urgence ajouté");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/dossiers/" + id;
    }

    @PostMapping("/dossiers/{id}/contacts/{contactId}/supprimer")
    public String supprimerContact(@PathVariable Long id, @PathVariable Long contactId,
                                   RedirectAttributes ra) {
        try {
            service.supprimerContact(id, contactId);
            ra.addFlashAttribute("succes", "Contact d'urgence supprimé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/dossiers/" + id;
    }

    @GetMapping("/mon-dossier")
    public String monDossier() {
        Long employeId = utilisateurRepo.findById(utilisateurCourant.getId())
                .map(Utilisateur::getIdEmploye)
                .orElseThrow(() -> new RegleMetierException("Aucun dossier salarié n'est lié à ce compte"));
        return "redirect:/dossiers/" + employeId;
    }

    @GetMapping("/dossiers/{id}/audit")
    public String audit(@PathVariable Long id, Model model) {
        model.addAttribute("employeId", id);
        model.addAttribute("journaux", service.auditEmploye(id));
        return "dossiers/audit";
    }

    @GetMapping("/dossiers/{id}/voyage")
    public String voyage(@PathVariable Long id,
                         @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                         @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateComparaison,
                         Model model) {
        LocalDate dateRecherchee = date == null ? LocalDate.now() : date;
        var fiche = service.fiche(id);
        var etat = service.etatAlaDate(id, dateRecherchee);
        DossierService.ComparaisonDossier comparaison = null;
        if (dateComparaison != null) {
            try {
                comparaison = service.comparer(id, dateRecherchee, dateComparaison);
            } catch (RegleMetierException e) {
                model.addAttribute("erreur", e.getMessage());
            }
        }
        model.addAttribute("fiche", fiche);
        model.addAttribute("date", dateRecherchee);
        model.addAttribute("dateComparaison", dateComparaison);
        model.addAttribute("etat", etat);
        model.addAttribute("comparaison", comparaison);
        model.addAttribute("horsPeriode", fiche.employe().getDateEmbauche() == null
                || dateRecherchee.isBefore(fiche.employe().getDateEmbauche()));
        return "dossiers/voyage";
    }

    @GetMapping("/dossiers/api/{id}/etat")
    @ResponseBody
    public DossierService.EtatDossierHistorique etatDossier(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.etatAlaDate(id, date);
    }

    @GetMapping("/dossiers/api/{id}/comparer")
    @ResponseBody
    public DossierService.ComparaisonDossier comparerDossier(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateAvant,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateApres) {
        return service.comparer(id, dateAvant, dateApres);
    }

    @GetMapping("/dossiers/{id}/carriere")
    public String carriere(@PathVariable Long id, Model model) {
        var fiche = service.fiche(id);
        model.addAttribute("employe", fiche.employe());
        model.addAttribute("evenements", service.carriere(id));
        model.addAttribute("tempsVisible", fiche.tempsVisible());
        model.addAttribute("contratsVisibles", fiche.contratsVisibles());
        return "dossiers/carriere";
    }

    @GetMapping("/admin/habilitations")
    public String habilitations(Model model) {
        model.addAttribute("habilitations", service.habilitations());
        model.addAttribute("rubriques", HabilitationDossier.Rubrique.values());
        model.addAttribute("niveaux", HabilitationDossier.NiveauAcces.values());
        return "dossiers/habilitations";
    }

    @PostMapping("/admin/habilitations")
    public String modifierHabilitation(@RequestParam String role,
                                       @RequestParam HabilitationDossier.Rubrique rubrique,
                                       @RequestParam HabilitationDossier.NiveauAcces niveau,
                                       RedirectAttributes ra) {
        try {
            service.modifierHabilitation(role, rubrique, niveau);
            ra.addFlashAttribute("succes", "Habilitation mise à jour");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/habilitations";
    }
}
