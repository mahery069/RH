package mg.itu.rh.fournisseur.controller;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.fournisseur.dto.ConsultationDetailVue;
import mg.itu.rh.fournisseur.dto.ProformaForm;
import mg.itu.rh.fournisseur.dto.PoidsCriteres;
import mg.itu.rh.fournisseur.model.Consultation;
import mg.itu.rh.fournisseur.model.DecisionDg;
import mg.itu.rh.fournisseur.model.DefiniPar;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.repository.PropositionChoixRepository;
import mg.itu.rh.fournisseur.service.*;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/consultations")
public class ConsultationController {

    private final ConsultationService consultationService;
    private final ProformaService proformaService;
    private final PropositionService propositionService;
    private final DecisionAchatService decisionService;
    private final FournisseurService fournisseurService;
    private final DemandeAchatQueryPort daPort;
    private final PropositionChoixRepository choixRepo;
    private final CriterePrioriteService criteresService;
    private final UtilisateurCourant user;

    // ---------- liste et lancement ----------
    @GetMapping
    public String liste(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", consultationService.lister(PageRequest.of(page, 15, Sort.by("id").descending())));
        return "consultations/liste";
    }

    @GetMapping("/nouvelle")
    public String nouvelle(@RequestParam(required = false) Long idDa, Model model) {
        model.addAttribute("das", daPort.listerApprouvees());
        if (idDa != null) {
            model.addAttribute("da", daPort.trouverApprouvee(idDa).orElse(null));
            model.addAttribute("fournisseurs", fournisseursActifs());
        }
        return "consultations/nouvelle";
    }

    @PostMapping
    public String lancer(@RequestParam Long idDa,
                         @RequestParam(required = false) List<Long> idsFournisseurs,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateLimite,
                         RedirectAttributes ra) {
        try {
            Consultation c = consultationService.lancer(idDa, idsFournisseurs, dateLimite);
            ra.addFlashAttribute("succes", "Consultation " + c.getReference() + " lancée.");
            return "redirect:/consultations/" + c.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/consultations/nouvelle?idDa=" + idDa;
        }
    }

    // ---------- détail ----------
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        ConsultationDetailVue vue;
        try {
            vue = consultationService.detail(id);
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/consultations";
        }
        model.addAttribute("vue", vue);
        model.addAttribute("fournisseurs", fournisseursActifs());
        try {
            model.addAttribute("proposition", propositionService.proposer(id));
        } catch (RegleMetierException e) {
            model.addAttribute("propositionErreur", e.getMessage());   // ex. moins de 3 offres
        }
        model.addAttribute("choix", choixRepo.findByConsultationIdOrderByIdDesc(id).stream().findFirst().orElse(null));
        model.addAttribute("decisions", DecisionDg.values());
        return "consultations/detail";
    }

    @PostMapping("/{id}/fournisseurs")
    public String ajouterFournisseur(@PathVariable Long id, @RequestParam Long idFournisseur, RedirectAttributes ra) {
        return agir(id, ra, "Fournisseur ajouté.", () -> consultationService.ajouterFournisseur(id, idFournisseur));
    }

    @PostMapping("/{id}/fournisseur-unique")
    public String fournisseurUnique(@PathVariable Long id, @RequestParam String motif, RedirectAttributes ra) {
        return agir(id, ra, "Exception enregistrée.", () -> consultationService.autoriserFournisseurUnique(id, motif));
    }

    // ---------- pro-forma ----------
    @GetMapping("/{id}/proformas/nouveau")
    public String proformaForm(@PathVariable Long id, @RequestParam Long fournisseur, Model model, RedirectAttributes ra) {
        try {
            ConsultationDetailVue vue = consultationService.detail(id);
            ProformaForm form = new ProformaForm();
            form.setIdFournisseur(fournisseur);
            form.setDateOffre(LocalDate.now());
            for (DemandeAchatQueryPort.LigneDa l : vue.lignesDa()) {
                ProformaForm.Ligne pl = new ProformaForm.Ligne();
                pl.setIdDaLigne(l.idLigne());
                pl.setIdArticle(l.idArticle());
                pl.setDesignation(l.designation());
                pl.setQuantite(l.quantite());
                form.getLignes().add(pl);
            }
            model.addAttribute("form", form);
            model.addAttribute("vue", vue);
            return "consultations/proforma-form";
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/consultations/" + id;
        }
    }

    @PostMapping("/{id}/proformas")
    public String proformaEnregistrer(@PathVariable Long id, @ModelAttribute("form") ProformaForm form,
                                      BindingResult br, @RequestParam(required = false) MultipartFile piece,
                                      Model model, RedirectAttributes ra) {
        try {
            if (br.hasErrors()) throw new RegleMetierException("Une date ou un nombre saisi est invalide.");
            var p = proformaService.enregistrer(id, form.getIdFournisseur(), form.versDto());
            if (piece != null && !piece.isEmpty()) proformaService.joindrePieceJointe(p.getId(), piece);
            ra.addFlashAttribute("succes", "Pro-forma enregistré.");
            return "redirect:/consultations/" + id;
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            model.addAttribute("vue", consultationService.detail(id));
            return "consultations/proforma-form";
        }
    }

    // ---------- circuit de décision ----------
    @PostMapping("/{id}/proposition")
    public String proposer(@PathVariable Long id, RedirectAttributes ra) {
        return agir(id, ra, "Proposition soumise à la Finance.", () -> decisionService.proposer(id));
    }

    @PostMapping("/{id}/propositions/{idProp}/avis-finance")
    public String avisFinance(@PathVariable Long id, @PathVariable Long idProp,
                              @RequestParam boolean favorable,
                              @RequestParam(required = false) String commentaire, RedirectAttributes ra) {
        return agir(id, ra, "Avis de la Finance enregistré.",
                () -> decisionService.avisFinance(idProp, favorable, commentaire));
    }

    @PostMapping("/{id}/propositions/{idProp}/decision")
    public String decision(@PathVariable Long id, @PathVariable Long idProp,
                           @RequestParam DecisionDg decision,
                           @RequestParam(required = false) Long idProformaChoisi,
                           @RequestParam(required = false) String motif, RedirectAttributes ra) {
        try {
            var r = decisionService.decider(idProp, decision, idProformaChoisi, motif);
            if (r.idBonCommande() != null) {
                ra.addFlashAttribute("succes", "Décision enregistrée : bon de commande créé.");
                return "redirect:/bons-commande/" + r.idBonCommande();
            }
            ra.addFlashAttribute("succes", "Consultation mise en attente.");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/consultations/" + id;
    }

    /** Enregistre les poids des critères (critere_priorite) — utilisé ensuite par le moteur. */
    @PostMapping("/{id}/criteres")
    public String criteres(@PathVariable Long id,
                           @RequestParam double poidsPrix, @RequestParam double poidsLivraison,
                           @RequestParam double poidsPaiement, @RequestParam double poidsQualite,
                           RedirectAttributes ra) {
        String role = user.getRole() == null ? "" : user.getRole();
        DefiniPar par = switch (role) {
            case "ACHAT" -> DefiniPar.ACHAT;
            case "FINANCE", "CHEF_COMPTABLE", "DIRECTEUR_FINANCIER" -> DefiniPar.FINANCE;
            case "DIRECTION_GENERALE", "DIRECTION" -> DefiniPar.DG;
            default -> DefiniPar.DEMANDEUR;
        };
        try {
            criteresService.enregistrer(id, new PoidsCriteres(poidsPrix, poidsLivraison, poidsPaiement, poidsQualite), par);
            ra.addFlashAttribute("succes", "Critères de priorité enregistrés (" + par + ").");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/consultations/" + id;
    }

    // ---------- outils ----------
    private String agir(Long id, RedirectAttributes ra, String succes, Runnable action) {
        try {
            action.run();
            ra.addFlashAttribute("succes", succes);
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/consultations/" + id;
    }

    private List<mg.itu.rh.dossier.model.Fournisseur> fournisseursActifs() {
        return fournisseurService.rechercher(null, true, PageRequest.of(0, 200, Sort.by("raisonSociale"))).getContent();
    }
}
