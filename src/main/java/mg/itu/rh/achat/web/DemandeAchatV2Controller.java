package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.model.LigneDemandeAchatV2;
import mg.itu.rh.achat.service.DaFluxService;
import mg.itu.rh.achat.service.DemandeAchatV2Service;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.repository.CentreCoutRepository;
import mg.itu.rh.socle.service.ApprobationService;
import mg.itu.rh.stock.model.Article;
import mg.itu.rh.stock.repository.ArticleRepository;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/** Module 1 : pages /da, /da/nouvelle, /da/{id}, /da/validations. */
@Controller
@RequestMapping("/da")
@RequiredArgsConstructor
public class DemandeAchatV2Controller {

    private final DemandeAchatV2Service daService;
    private final ApprobationService approbationService;
    private final DaFluxService fluxService;
    private final CentreCoutRepository centreCoutRepo;
    private final ArticleRepository articleRepo;
    private final UtilisateurCourant courant;

    @GetMapping
    public String lister(@RequestParam(required = false) String statut,
                         @RequestParam(required = false, defaultValue = "false") boolean miennes,
                         Model model) {
        List<DemandeAchatV2> demandes = miennes ? daService.findByIdDemandeur(courant.getId()) : daService.findAll();
        if (statut != null && !statut.isBlank()) {
            demandes = demandes.stream().filter(d -> d.getStatut().name().equals(statut)).toList();
        }
        model.addAttribute("demandes", demandes);
        model.addAttribute("statuts", DemandeAchatV2.Statut.values());
        model.addAttribute("statutFiltre", statut);
        model.addAttribute("miennes", miennes);
        model.addAttribute("nbValidations", daService.mesValidations().size());
        model.addAttribute("centres", nomsCentres());
        return "achats/da/liste";
    }

    @GetMapping("/nouvelle")
    public String formulaireNouvelle(Model model) {
        DemandeAchatV2 da = new DemandeAchatV2();
        da.setNature(DemandeAchatV2.Nature.NON_MATIERE_PREMIERE);
        da.setDateSouhaitee(LocalDate.now().plusWeeks(2));
        da.getLignes().add(new LigneDemandeAchatV2());
        return formulaire(model, da);
    }

    @PostMapping("/nouvelle")
    public String creer(@ModelAttribute("demande") DemandeAchatV2 demande,
                        @RequestParam(name = "ligneArticle", required = false) List<String> articles,
                        @RequestParam(name = "ligneDescription", required = false) List<String> descriptions,
                        @RequestParam(name = "ligneQuantite", required = false) List<String> quantites,
                        @RequestParam(name = "lignePrix", required = false) List<String> prix,
                        @RequestParam(name = "action", defaultValue = "brouillon") String action,
                        Model model, RedirectAttributes ra) {
        List<LigneDemandeAchatV2> lignes = lireLignes(articles, descriptions, quantites, prix);
        try {
            DemandeAchatV2 da = daService.creer(demande, lignes);
            if ("soumettre".equals(action)) {
                daService.soumettre(da.getId());
                ra.addFlashAttribute("succes", "Demande " + da.getReference() + " créée et soumise à validation.");
            } else {
                ra.addFlashAttribute("succes", "Demande " + da.getReference() + " enregistrée en brouillon.");
            }
            return "redirect:/da/" + da.getId();
        } catch (RuntimeException e) {
            model.addAttribute("erreur", e.getMessage());
            demande.getLignes().clear();
            lignes.forEach(demande.getLignes()::add);
            if (demande.getLignes().isEmpty()) demande.getLignes().add(new LigneDemandeAchatV2());
            return formulaire(model, demande);
        }
    }

    @GetMapping("/{id}/modifier")
    public String formulaireModifier(@PathVariable Long id, Model model, RedirectAttributes ra) {
        DemandeAchatV2 da = daService.findById(id);
        if (da == null) return introuvable(ra);
        if (da.getStatut() != DemandeAchatV2.Statut.BROUILLON) {
            ra.addFlashAttribute("erreur", "Une demande " + da.getStatut() + " n'est plus modifiable.");
            return "redirect:/da/" + id;
        }
        return formulaire(model, da);
    }

    @PostMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id,
                           @ModelAttribute("demande") DemandeAchatV2 demande,
                           @RequestParam(name = "ligneArticle", required = false) List<String> articles,
                           @RequestParam(name = "ligneDescription", required = false) List<String> descriptions,
                           @RequestParam(name = "ligneQuantite", required = false) List<String> quantites,
                           @RequestParam(name = "lignePrix", required = false) List<String> prix,
                           @RequestParam(name = "action", defaultValue = "brouillon") String action,
                           Model model, RedirectAttributes ra) {
        List<LigneDemandeAchatV2> lignes = lireLignes(articles, descriptions, quantites, prix);
        try {
            DemandeAchatV2 da = daService.modifier(id, demande, lignes);
            if ("soumettre".equals(action)) {
                daService.soumettre(id);
                ra.addFlashAttribute("succes", "Demande " + da.getReference() + " modifiée et soumise.");
            } else {
                ra.addFlashAttribute("succes", "Demande " + da.getReference() + " modifiée.");
            }
            return "redirect:/da/" + id;
        } catch (RuntimeException e) {
            model.addAttribute("erreur", e.getMessage());
            demande.setId(id);
            demande.getLignes().clear();
            lignes.forEach(demande.getLignes()::add);
            if (demande.getLignes().isEmpty()) demande.getLignes().add(new LigneDemandeAchatV2());
            return formulaire(model, demande);
        }
    }

    @GetMapping("/{id}")
    public String voir(@PathVariable Long id, Model model, RedirectAttributes ra) {
        DemandeAchatV2 demande = daService.findById(id);
        if (demande == null) return introuvable(ra);
        List<ApprovalStep> etapes = approbationService.getEtapesDocument(DemandeAchatV2Service.TYPE_DOC, id);
        Map<Long, String> approbateurs = new HashMap<>();
        etapes.forEach(e -> approbateurs.put(e.getId(), daService.loginDe(e.getApproverId())));
        ApprovalStep courante = approbationService.getEtapeCourante(DemandeAchatV2Service.TYPE_DOC, id);

        boolean estDemandeur = Objects.equals(courant.getId(), demande.getIdDemandeur()) || "ADMIN".equals(courant.getRole());
        String role = courant.getRole();
        var st = demande.getStatut();
        model.addAttribute("demande", demande);
        model.addAttribute("etapes", etapes);
        model.addAttribute("approbateurs", approbateurs);
        model.addAttribute("etapeCourante", courante);
        model.addAttribute("demandeur", daService.loginDe(demande.getIdDemandeur()));
        model.addAttribute("centre", demande.getIdCentreCout() == null ? null
                : centreCoutRepo.findById(demande.getIdCentreCout()).map(c -> c.getCode() + " — " + c.getNom()).orElse(null));
        model.addAttribute("peutDecider", daService.peutDecider(demande));
        model.addAttribute("peutModifier", estDemandeur && st == DemandeAchatV2.Statut.BROUILLON);
        model.addAttribute("peutAnnuler", estDemandeur && (st == DemandeAchatV2.Statut.BROUILLON || st == DemandeAchatV2.Statut.SOUMISE
                || st == DemandeAchatV2.Statut.APPROUVEE || st == DemandeAchatV2.Statut.EN_CONSULTATION));
        model.addAttribute("peutDispatcher", st == DemandeAchatV2.Statut.APPROUVEE
                && Set.of("ACHETEUR", "MAGASINIER", "ADMIN").contains(role));
        model.addAttribute("articles", nomsArticles());
        return "achats/da/detail";
    }

    @PostMapping("/{id}/soumettre")
    public String soumettre(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> daService.soumettre(id), "Demande soumise : le premier approbateur est notifié.");
    }

    @PostMapping("/{id}/approuver")
    public String approuver(@PathVariable Long id, @RequestParam(required = false) String commentaire, RedirectAttributes ra) {
        return action(id, ra, () -> daService.approuver(id, commentaire), "Validation enregistrée.");
    }

    @PostMapping("/{id}/rejeter")
    public String rejeter(@PathVariable Long id, @RequestParam(required = false) String motif, RedirectAttributes ra) {
        return action(id, ra, () -> daService.rejeter(id, motif), "Demande rejetée.");
    }

    @PostMapping("/{id}/renvoyer")
    public String renvoyer(@PathVariable Long id, @RequestParam(required = false) String motif, RedirectAttributes ra) {
        return action(id, ra, () -> daService.renvoyer(id, motif), "Demande renvoyée au demandeur pour correction.");
    }

    @PostMapping("/{id}/annuler")
    public String annuler(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> daService.annuler(id), "Demande annulée.");
    }

    @PostMapping("/{id}/dispatch")
    public String dispatch(@PathVariable Long id, RedirectAttributes ra) {
        return action(id, ra, () -> daService.dispatchStock(id), "Disponibilité contrôlée : voir le statut des lignes.");
    }

    /** Suivi en direct (Server-Sent Events). */
    @GetMapping(value = "/{id}/flux", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ResponseBody
    public SseEmitter flux(@PathVariable Long id) {
        return fluxService.abonner(id);
    }

    @GetMapping("/validations")
    public String mesValidations(Model model) {
        model.addAttribute("enAttente", daService.mesValidations());
        model.addAttribute("centres", nomsCentres());
        return "achats/da/validations";
    }

    // ------------------------------------------------------------------

    private String action(Long id, RedirectAttributes ra, Runnable r, String succes) {
        try {
            r.run();
            ra.addFlashAttribute("succes", succes);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/da/" + id;
    }

    private String introuvable(RedirectAttributes ra) {
        ra.addFlashAttribute("erreur", "Demande d'achat introuvable.");
        return "redirect:/da";
    }

    private String formulaire(Model model, DemandeAchatV2 da) {
        model.addAttribute("demande", da);
        model.addAttribute("centres", centreCoutRepo.findAll().stream().filter(c -> c.isActif()).toList());
        model.addAttribute("articles", articleRepo.findAll());
        model.addAttribute("roleCourantPeutMP", Set.of("ACHETEUR", "PRODUCTION", "ADMIN").contains(courant.getRole()));
        return "achats/da/formulaire";
    }

    private Map<Long, String> nomsCentres() {
        Map<Long, String> m = new HashMap<>();
        centreCoutRepo.findAll().forEach(c -> m.put(c.getId(), c.getCode()));
        return m;
    }

    private Map<Long, String> nomsArticles() {
        Map<Long, String> m = new HashMap<>();
        articleRepo.findAll().forEach(a -> m.put(a.getId(), a.getCode() + " — " + a.getDesignation()));
        return m;
    }

    private List<LigneDemandeAchatV2> lireLignes(List<String> articles, List<String> descriptions,
                                                 List<String> quantites, List<String> prix) {
        List<LigneDemandeAchatV2> lignes = new ArrayList<>();
        int n = quantites == null ? 0 : quantites.size();
        for (int i = 0; i < n; i++) {
            String art = valeur(articles, i);
            String desc = valeur(descriptions, i);
            String qte = valeur(quantites, i);
            String pu = valeur(prix, i);
            if (art.isBlank() && desc.isBlank() && qte.isBlank() && pu.isBlank()) continue; // ligne vide ignoree
            LigneDemandeAchatV2 l = new LigneDemandeAchatV2();
            if (!art.isBlank()) {
                Long idArticle = Long.valueOf(art);
                l.setIdArticle(idArticle);
                if (desc.isBlank()) {
                    desc = articleRepo.findById(idArticle).map(Article::getDesignation).orElse("");
                }
            }
            l.setDescriptionLibre(desc);
            l.setQuantite(nombre(qte, "Quantité"));
            l.setPrixEstime(pu.isBlank() ? null : nombre(pu, "Prix estimé"));
            lignes.add(l);
        }
        return lignes;
    }

    private static String valeur(List<String> l, int i) {
        return l == null || i >= l.size() || l.get(i) == null ? "" : l.get(i).trim();
    }

    private static BigDecimal nombre(String s, String champ) {
        if (s == null || s.isBlank()) return null;
        try {
            return new BigDecimal(s.replace(" ", "").replace(",", "."));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(champ + " invalide : " + s);
        }
    }

    @InitBinder("demande")
    void initBinder(org.springframework.web.bind.WebDataBinder binder) {
        binder.setDisallowedFields("id", "reference", "statut", "idDemandeur", "montantEstime", "lignes*");
    }
}
