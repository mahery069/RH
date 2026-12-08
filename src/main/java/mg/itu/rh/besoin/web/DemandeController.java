package mg.itu.rh.besoin.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.dto.DemandeFilter;
import mg.itu.rh.besoin.dto.DemandeForm;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.model.TypeDemande;
import mg.itu.rh.besoin.service.DemandeRecrutementService;
import mg.itu.rh.besoin.service.DepartementService;
import mg.itu.rh.besoin.service.PosteService;
import mg.itu.rh.besoin.service.ValidationQueryService;
import mg.itu.rh.besoin.service.WorkflowDemandeService;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.recrutement.service.OffreRecrutementService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/demandes")
@RequiredArgsConstructor
public class DemandeController {

    private final DemandeRecrutementService service;
    private final WorkflowDemandeService workflow;
    private final DepartementService departementService;
    private final PosteService posteService;
    private final ValidationQueryService validationQueryService;
    private final OffreRecrutementRepository offreRepo;
    private final OffreRecrutementService offreService;

    // ------------------------------------------------------------ liste

    @GetMapping
    public String liste(@ModelAttribute("filter") DemandeFilter filter,
                        @PageableDefault(size = 10, sort = "dateCreation", direction = Sort.Direction.DESC) Pageable pageable,
                        Model model) {
        model.addAttribute("page", service.search(filter, pageable));
        model.addAttribute("statuts", StatutDemande.values());
        model.addAttribute("types", TypeDemande.values());
        model.addAttribute("departements", departementService.listerTous());
        return "demandes/liste";
    }

    // ------------------------------------------------------------ creation

    @GetMapping("/new")
    public String nouvelle(Model model) {
        DemandeForm form = new DemandeForm();
        form.setType(TypeDemande.CREATION);
        model.addAttribute("form", form);
        preparer(model, null);
        return "demandes/form";
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") DemandeForm form, BindingResult br,
                        Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model, null);
            return "demandes/form";
        }
        try {
            DemandeRecrutement d = service.creer(form);
            ra.addFlashAttribute("succes", "Demande " + d.getReference() + " creee en brouillon. Pensez a la soumettre.");
            return "redirect:/demandes/" + d.getId();
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model, null);
            return "demandes/form";
        }
    }

    // ------------------------------------------------------------ fiche, historique

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        DemandeRecrutement d = service.getById(id);
        model.addAttribute("demande", d);
        model.addAttribute("offreAssociee", offreRepo.findByDemandeId(id).orElse(null));
        model.addAttribute("validations", validationQueryService.historique(id));
        model.addAttribute("actions", service.actionsPour(d));
        return "demandes/fiche";
    }

    @GetMapping("/{id}/historique")
    public String historique(@PathVariable Long id, Model model) {
        model.addAttribute("demande", service.getById(id));
        model.addAttribute("validations", validationQueryService.historique(id));
        return "demandes/historique";
    }

    // ------------------------------------------------------------ modification (BROUILLON)

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        DemandeRecrutement d = service.getById(id);
        model.addAttribute("form", service.versForm(d));
        preparer(model, id);
        return "demandes/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @Valid @ModelAttribute("form") DemandeForm form,
                           BindingResult br, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) {
            preparer(model, id);
            return "demandes/form";
        }
        try {
            service.modifier(id, form);
            ra.addFlashAttribute("succes", "Demande modifiee");
            return "redirect:/demandes/" + id;
        } catch (RegleMetierException e) {
            model.addAttribute("erreur", e.getMessage());
            preparer(model, id);
            return "demandes/form";
        }
    }

    // ------------------------------------------------------------ actions du workflow

    @PostMapping("/{id}/soumettre")
    public String soumettre(@PathVariable Long id, RedirectAttributes ra) {
        return agir(id, ra, "Demande soumise a la RH", () -> service.soumettre(id));
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, RedirectAttributes ra) {
        return agir(id, ra, "Demande annulee", () -> service.annuler(id));
    }

    @PostMapping("/{id}/approuver")
    public String approuver(@PathVariable Long id, @RequestParam(required = false) String commentaire,
                            RedirectAttributes ra) {
        return agir(id, ra, "Etape approuvee", () -> workflow.approuver(id, commentaire));
    }

    @PostMapping("/{id}/rejeter")
    public String rejeter(@PathVariable Long id, @RequestParam(required = false) String commentaire,
                          RedirectAttributes ra) {
        return agir(id, ra, "Demande rejetee", () -> workflow.rejeter(id, commentaire));
    }

    @PostMapping("/{id}/renvoyer")
    public String renvoyer(@PathVariable Long id, @RequestParam(required = false) String commentaire,
                           RedirectAttributes ra) {
        return agir(id, ra, "Demande renvoyee au demandeur", () -> workflow.renvoyer(id, commentaire));
    }

    @PostMapping("/{id}/lancer")
    public String lancer(@PathVariable Long id, RedirectAttributes ra) {
        return agir(id, ra, "Recrutement lance", () -> workflow.lancer(id));
    }

    @PostMapping("/{id}/creer-offre")
    public String creerOffre(@PathVariable Long id, RedirectAttributes ra) {
        try {
            var offre = offreService.creer(id, null, null);
            ra.addFlashAttribute("succes", "Offre " + offre.getReference() + " creee en brouillon");
            return "redirect:/offres/" + offre.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/demandes/" + id;
        }
    }

    // ------------------------------------------------------------ outils

    private String agir(Long id, RedirectAttributes ra, String messageSucces, Runnable action) {
        try {
            action.run();
            ra.addFlashAttribute("succes", messageSucces);
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/demandes/" + id;
    }

    private void preparer(Model model, Long id) {
        model.addAttribute("id", id);
        model.addAttribute("types", TypeDemande.values());
        model.addAttribute("departements", departementService.listerActifs());
        model.addAttribute("postes", posteService.listerActifs());
        model.addAttribute("motifs", service.listerMotifs());
    }
}
