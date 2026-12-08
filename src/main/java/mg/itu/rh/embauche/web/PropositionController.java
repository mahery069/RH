package mg.itu.rh.embauche.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.dto.PropositionFilter;
import mg.itu.rh.embauche.dto.PropositionForm;
import mg.itu.rh.embauche.model.PropositionEmbauche;
import mg.itu.rh.embauche.model.StatutPropositionEnum;
import mg.itu.rh.embauche.model.TypeContrat;
import mg.itu.rh.embauche.port.CandidatureInfo;
import mg.itu.rh.embauche.service.KpiEmbaucheService;
import mg.itu.rh.embauche.service.PropositionEmbaucheService;
import mg.itu.rh.embauche.service.ReponseService;
import mg.itu.rh.embauche.model.Employe;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

/** Ecrans E01 (liste), E02 (creation), E03 (fiche) du module 3. */
@Controller
@RequestMapping("/propositions")
@RequiredArgsConstructor
public class PropositionController {

    private static final String PREFIXE_REPONSE = "r_";

    private final PropositionEmbaucheService service;
    private final ReponseService reponses;
    private final KpiEmbaucheService kpiService;
    private final AccessGuard guard;

    // ------------------------------------------------------------ E01

    @GetMapping
    public String liste(@ModelAttribute("filter") PropositionFilter filter,
                        @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC) Pageable pageable,
                        Model model) {
        guard.requireRole("RH", "DIRECTION", "ADMIN");
        service.expirerPropositionsEnRetard();
        model.addAttribute("page", service.search(filter, pageable));
        model.addAttribute("statuts", StatutPropositionEnum.values());
        model.addAttribute("kpi", kpiService.calculer());
        model.addAttribute("aTraiter", service.candidaturesSansProposition());
        return "propositions/liste";
    }

    // ------------------------------------------------------------ E02

    @GetMapping("/new")
    public String nouveau(@RequestParam("candidature") Long idCandidature,
                          @RequestParam(value = "precedente", required = false) Long idPrecedente,
                          Model model) {
        guard.requireRole("RH");
        model.addAttribute("form", service.formulairePreRempli(idCandidature));
        preparer(model, null, idCandidature, idPrecedente);
        return "propositions/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") PropositionForm form, BindingResult br,
                        @RequestParam(value = "precedente", required = false) Long idPrecedente,
                        Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model, null, form.getIdCandidature(), idPrecedente);
            return "propositions/form";
        }
        try {
            PropositionEmbauche p = service.creerDepuisCandidature(form, idPrecedente);
            ra.addFlashAttribute("succes", "Proposition " + p.getReference() + " creee (brouillon)");
            return "redirect:/propositions/" + p.getId();
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model, null, form.getIdCandidature(), idPrecedente);
            return "propositions/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        guard.requireRole("RH");
        PropositionEmbauche p = service.getById(id);
        PropositionForm form = new PropositionForm();
        form.setIdCandidature(p.getIdCandidature());
        form.setSalairePropose(p.getSalairePropose());
        form.setHoraires(p.getHoraires());
        form.setLieuTravail(p.getLieuTravail());
        form.setDateDebutPrevue(p.getDateDebutPrevue());
        form.setTypeContrat(p.getTypeContrat());
        form.setDateLimiteReponse(p.getDateLimiteReponse());
        model.addAttribute("form", form);
        preparer(model, id, p.getIdCandidature(), null);
        return "propositions/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") PropositionForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model, id, form.getIdCandidature(), null);
            return "propositions/form";
        }
        try {
            service.modifier(id, form);
            ra.addFlashAttribute("succes", "Proposition modifiee");
            return "redirect:/propositions/" + id;
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model, id, form.getIdCandidature(), null);
            return "propositions/form";
        }
    }

    // ------------------------------------------------------------ E03

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        guard.requireRole("RH", "DIRECTION", "ADMIN");
        PropositionEmbauche p = service.getById(id);
        model.addAttribute("p", p);
        // Une condition est bloquante si elle est obligatoire ET le candidat a répondu "Non"
        model.addAttribute("bloquante", p.getReponses().stream().anyMatch(r -> r.isBloquante() && r.getReponse() != null && !r.getReponse()));
        model.addAttribute("sansReponse", p.getReponses().stream().anyMatch(r -> r.getReponse() == null));
        // Peut relancer si conditions bloquantes et nb_relances < 3
        model.addAttribute("peutRelancer", p.getReponses().stream().anyMatch(r -> r.isBloquante() && r.getReponse() != null && !r.getReponse()) && p.getNbRelances() < 3);
        return "propositions/fiche";
    }

    @PostMapping("/{id}/envoyer")
    public String envoyer(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> service.envoyer(id), "Proposition envoyee au candidat");
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.supprimerBrouillon(id);
            ra.addFlashAttribute("succes", "Brouillon supprime");
            return "redirect:/propositions";
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/propositions/" + id;
        }
    }

    /** Les reponses arrivent sous la forme r_{idReponse}=true|false. */
    @PostMapping("/{id}/conditions")
    public String conditions(@PathVariable Long id, @RequestParam Map<String, String> params, RedirectAttributes ra) {
        Map<Long, Boolean> valeurs = new HashMap<>();
        params.forEach((cle, valeur) -> {
            if (cle.startsWith(PREFIXE_REPONSE) && !valeur.isBlank()) {
                valeurs.put(Long.valueOf(cle.substring(PREFIXE_REPONSE.length())), Boolean.valueOf(valeur));
            }
        });
        return action(id, ra, () -> reponses.enregistrerReponses(id, valeurs), "Reponses enregistrees");
    }

    @PostMapping("/{id}/accepter")
    public String accepter(@PathVariable Long id, @RequestParam(required = false) String motifDerogation,
                           RedirectAttributes ra) {
        try {
            Employe e = reponses.accepter(id, motifDerogation);
            ra.addFlashAttribute("succes", "Proposition acceptee : employe " + e.getMatricule()
                    + " cree avec son contrat initial et son affectation");
            return "redirect:/employes/" + e.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/propositions/" + id;
        }
    }

    @PostMapping("/{id}/refuser")
    public String refuser(@PathVariable Long id, @RequestParam(required = false) String motif, RedirectAttributes ra) {
        return action(id, ra, () -> reponses.refuser(id, motif), "Refus enregistre");
    }

    @PostMapping("/{id}/relancer")
    public String relancer(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> reponses.relancer(id), "Relance envoyee au candidat");
    }

    /** F6 : retient le candidat suivant puis ouvre une proposition pre-remplie pour lui. */
    @PostMapping("/{id}/suivant")
    public String suivant(@PathVariable Long id, RedirectAttributes ra) {
        try {
            CandidatureInfo c = service.retenirSuivant(id);
            ra.addFlashAttribute("succes", c.nomComplet() + " est retenu depuis la liste d'attente");
            return "redirect:/propositions/new?candidature=" + c.idCandidature() + "&precedente=" + id;
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/propositions/" + id;
        }
    }

    // ------------------------------------------------------------ utilitaires

    private String action(Long id, RedirectAttributes ra, Runnable r, String succes) {
        try {
            r.run();
            ra.addFlashAttribute("succes", succes);
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/propositions/" + id;
    }

    private void preparer(Model model, Long id, Long idCandidature, Long idPrecedente) {
        CandidatureInfo c = service.candidature(idCandidature);
        model.addAttribute("candidature", c);
        model.addAttribute("demande", service.demande(c));
        model.addAttribute("typesContrat", TypeContrat.values());
        model.addAttribute("id", id);
        model.addAttribute("precedente", idPrecedente);
    }
}
