package mg.itu.rh.reception.controller;

import mg.itu.rh.reception.model.*;
import mg.itu.rh.reception.service.BonReceptionService;
import mg.itu.rh.reception.repository.*;
import mg.itu.rh.reception.port.BonCommandeQueryPort;
import mg.itu.rh.reception.dto.ReceptionForm;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.stock.repository.DepotRepository;
import mg.itu.rh.socle.UtilisateurCourant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/receptions")
@RequiredArgsConstructor
public class ReceptionController {

    private final BonLivraisonRepository blRepo;
    private final ReceptionBonReceptionRepository brRepo;
    private final BonReceptionLigneRepository brLigneRepo;
    private final ReceptionBonRetourRepository retourRepo;
    private final BonRetourLigneRepository retourLigneRepo;
    private final ReclamationRepository reclamationRepo;
    private final DepotRepository depotRepo;
    private final BonCommandeQueryPort bcQueryPort;
    private final FournisseurRepository fournisseurRepo;
    @Qualifier("bonReceptionServiceReception")
    private final BonReceptionService service;
    private final UtilisateurCourant utilisateur;

    // ==================== LISTE RÉCEPTIONS ====================

    @GetMapping
    public String liste(@RequestParam(required = false) Long bc,
                         @RequestParam(required = false) Long fournisseur,
                         @RequestParam(required = false) Long depot,
                         @RequestParam(required = false) StatutBonReception statut,
                         @RequestParam(required = false) LocalDate dateDebut,
                         @RequestParam(required = false) LocalDate dateFin,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "20") int size,
                         Model model) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("dateReception").descending().and(Sort.by("id").descending()));
        Page<BonReception> brPage = brRepo.findWithFiltres(bc, fournisseur, depot, statut, dateDebut, dateFin, pageable);

        model.addAttribute("brPage", brPage);
        model.addAttribute("filtres", new ReceptionFiltres(bc, fournisseur, depot, statut, dateDebut, dateFin));
        model.addAttribute("statuts", StatutBonReception.values());

        return "reception/liste";
    }

    // ==================== NOUVELLE RÉCEPTION (depuis BC) ====================

    @GetMapping("/nouvelle")
    public String nouvelleReceptionForm(@RequestParam(value = "bc", required = false) Long idBc, Model model) {
        if (idBc == null) {
            // Si pas de BC fourni, afficher un formulaire pour choisir le BC
            model.addAttribute("choisirBc", true);
            // Charger les BLs en attente de réception (statut SAISI) et les dépôts actifs
            List<BonLivraison> bls = blRepo.findByStatut(StatutBonLivraison.SAISI);
            model.addAttribute("bls", bls);
            model.addAttribute("depots", depotRepo.findByActifTrue());
            return "reception/form";
        }
        // TODO: Récupérer les lignes du BC depuis M2 (BonCommandeQueryPort)
        // Pour l'instant on simule
        List<LigneBcPourReception> lignesBc = getLignesBcDepuisM2(idBc);

        // BLs liés à ce BC et encore en SAISI
        List<BonLivraison> bls = blRepo.findByIdBcAndStatut(idBc, StatutBonLivraison.SAISI);
        model.addAttribute("idBc", idBc);
        model.addAttribute("lignesBc", lignesBc);
        model.addAttribute("bls", bls);
        model.addAttribute("depots", depotRepo.findByActifTrue());

        return "reception/form";
    }

    @PostMapping("/nouvelle")
    public String nouvelleReception(@Valid @ModelAttribute ReceptionForm form, BindingResult bindingResult,
                                     RedirectAttributes ra, Model model) {

        if (bindingResult.hasErrors()) {
            // Re-populate model for form re-render
            Long idBc = form.getIdBc();
            model.addAttribute("idBc", idBc);
            model.addAttribute("lignesBc", getLignesBcDepuisM2(idBc));
            model.addAttribute("bls", blRepo.findByIdBcAndStatut(idBc, StatutBonLivraison.SAISI));
            model.addAttribute("depots", depotRepo.findByActifTrue());
            model.addAttribute("error", "Données invalides");
            return "reception/form";
        }

        Long idUtilisateur = utilisateur.getId();
        Long idBl = form.getIdBl();

        // Si pas de BL sélectionné mais numéro BL fournisseur fourni -> créer le BL d'abord
        if (idBl == null && form.getNumeroBlFournisseur() != null && !form.getNumeroBlFournisseur().isBlank()) {
            // Récupérer le BC pour obtenir le fournisseur
            BonCommandeDto bc = bcQueryPort.findById(form.getIdBc());
            if (bc == null) {
                model.addAttribute("error", "Bon de commande introuvable : " + form.getIdBc());
                model.addAttribute("idBc", form.getIdBc());
                model.addAttribute("lignesBc", getLignesBcDepuisM2(form.getIdBc()));
                model.addAttribute("bls", blRepo.findByIdBcAndStatut(form.getIdBc(), StatutBonLivraison.SAISI));
                model.addAttribute("depots", depotRepo.findByActifTrue());
                return "reception/form";
            }

            // Chercher le fournisseur par raison sociale
            Optional<Fournisseur> fournisseurOpt = fournisseurRepo.findByRaisonSociale(bc.fournisseur());
            if (fournisseurOpt.isEmpty()) {
                model.addAttribute("error", "Fournisseur introuvable : " + bc.fournisseur());
                model.addAttribute("idBc", form.getIdBc());
                model.addAttribute("lignesBc", getLignesBcDepuisM2(form.getIdBc()));
                model.addAttribute("bls", blRepo.findByIdBcAndStatut(form.getIdBc(), StatutBonLivraison.SAISI));
                model.addAttribute("depots", depotRepo.findByActifTrue());
                return "reception/form";
            }

            // Créer les lignes du BL depuis le formulaire
            List<BonReceptionService.BlLigneInput> blLignes = new ArrayList<>();
            for (ReceptionForm.BrLigneForm ligneForm : form.getLignes()) {
                if (ligneForm.getQteLivree() != null && ligneForm.getQteLivree().compareTo(BigDecimal.ZERO) > 0) {
                    blLignes.add(new BonReceptionService.BlLigneInput(ligneForm.getIdBcLigne(), ligneForm.getQteLivree()));
                }
            }

            if (blLignes.isEmpty()) {
                model.addAttribute("error", "Au moins une ligne avec quantité livrée > 0 est requise");
                model.addAttribute("idBc", form.getIdBc());
                model.addAttribute("lignesBc", getLignesBcDepuisM2(form.getIdBc()));
                model.addAttribute("bls", blRepo.findByIdBcAndStatut(form.getIdBc(), StatutBonLivraison.SAISI));
                model.addAttribute("depots", depotRepo.findByActifTrue());
                return "reception/form";
            }

            // Créer le BL
            BonLivraison bl = service.creerBonLivraison(
                    form.getIdBc(),
                    fournisseurOpt.get().getId(),
                    form.getNumeroBlFournisseur(),
                    form.getDateLivraison(),
                    form.getLivreurNom(),
                    blLignes,
                    idUtilisateur
            );
            idBl = bl.getId();
        }

        if (idBl == null) {
            model.addAttribute("error", "Veuillez sélectionner un BL existant ou créer un nouveau BL");
            model.addAttribute("idBc", form.getIdBc());
            model.addAttribute("lignesBc", getLignesBcDepuisM2(form.getIdBc()));
            model.addAttribute("bls", blRepo.findByIdBcAndStatut(form.getIdBc(), StatutBonLivraison.SAISI));
            model.addAttribute("depots", depotRepo.findByActifTrue());
            return "reception/form";
        }

        // Créer le BR
        try {
            BonReception br = service.creerBonReception(idBl, form.getIdDepot(), idUtilisateur, form.toBrLigneInputs(), idUtilisateur);
            ra.addFlashAttribute("success", "Bon de réception créé en brouillon : " + br.getNumero());
            return "redirect:/receptions/" + br.getId() + "/br";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("idBc", form.getIdBc());
            model.addAttribute("lignesBc", getLignesBcDepuisM2(form.getIdBc()));
            model.addAttribute("bls", blRepo.findByIdBcAndStatut(form.getIdBc(), StatutBonLivraison.SAISI));
            model.addAttribute("depots", depotRepo.findByActifTrue());
            return "reception/form";
        }
    }

    // ==================== DÉTAIL BR + SAISIE QUANTITÉS ====================

    @GetMapping("/{id}/br")
    public String detailBr(@PathVariable Long id, Model model) {
        BonReception br = brRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("BR introuvable : " + id));

        List<BonReceptionLigne> lignes = brLigneRepo.findByIdBr(id);

        model.addAttribute("br", br);
        model.addAttribute("lignes", lignes);
        model.addAttribute("peutValider", br.getStatut() == StatutBonReception.BROUILLON);

        return "reception/detail";
    }

    // ==================== VALIDATION BR ====================

    @PostMapping("/{id}/valider")
    public String validerBr(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.validerBonReception(id, utilisateur.getId());
            ra.addFlashAttribute("success", "Bon de réception validé - stock mis à jour");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/receptions/" + id + "/br";
    }

    // ==================== BON DE RETOUR ====================

    @GetMapping("/retours/nouveau")
    public String nouveauRetourForm(@RequestParam("br") Long idBr,
                                     @RequestParam("lignes") List<Long> idsLignesBr,
                                     Model model) {
        BonReception br = brRepo.findById(idBr)
                .orElseThrow(() -> new IllegalArgumentException("BR introuvable : " + idBr));

        List<BonReceptionLigne> lignes = brLigneRepo.findByIdBr(idBr).stream()
                .filter(l -> idsLignesBr.contains(l.getId()))
                .toList();

        model.addAttribute("br", br);
        model.addAttribute("lignes", lignes);
        model.addAttribute("motifs", MotifRetour.values());

        return "reception/retour-form";
    }

    @PostMapping("/retours/nouveau")
    public String creerRetour(@RequestParam("br") Long idBr,
                               @RequestParam("lignes") List<Long> idsLignesBr,
                               @RequestParam("quantites") List<BigDecimal> quantites,
                               @RequestParam("motifs") List<MotifRetour> motifs,
                               RedirectAttributes ra) {
        // TODO: Implémenter la création de bon de retour manuel
        // Pour l'instant le retour auto se fait dans validerBonReception
        ra.addFlashAttribute("info", "Retour créé (auto lors de la validation du BR)");
        return "redirect:/receptions/" + idBr + "/br";
    }

    @GetMapping("/retours/{id}")
    public String detailRetour(@PathVariable Long id, Model model) {
        BonRetour retour = retourRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Retour introuvable : " + id));

        List<BonRetourLigne> lignes = retourLigneRepo.findByIdBonRetour(id);

        model.addAttribute("retour", retour);
        model.addAttribute("lignes", lignes);
        model.addAttribute("peutValider", retour.getStatut() == StatutBonRetour.BROUILLON);

        return "reception/retour-detail";
    }

    @PostMapping("/retours/{id}/valider")
    public String validerRetour(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.validerBonRetour(id, utilisateur.getId());
            ra.addFlashAttribute("success", "Bon de retour validé");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/receptions/retours/" + id;
    }

    // ==================== RÉCLAMATIONS ====================

    @GetMapping("/reclamations")
    public String listeReclamations(@RequestParam(required = false) Long bc,
                                     @RequestParam(required = false) Long bcLigne,
                                     @RequestParam(required = false) StatutReclamation statut,
                                     @RequestParam(required = false) LocalDate dateDebut,
                                     @RequestParam(required = false) LocalDate dateFin,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size,
                                     Model model) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("dateReclamation").descending().and(Sort.by("id").descending()));
        Page<Reclamation> recPage = reclamationRepo.findWithFiltres(bc, bcLigne, statut, dateDebut, dateFin, pageable);

        model.addAttribute("recPage", recPage);
        model.addAttribute("statuts", StatutReclamation.values());

        return "reception/reclamations-liste";
    }

    @GetMapping("/reclamations/nouvelle")
    public String nouvelleReclamationForm(@RequestParam(value = "bc", required = false) Long idBc,
                                           @RequestParam(value = "bcLigne", required = false) Long idBcLigne,
                                           Model model) {

        // Étape 1 : Pas de BC sélectionné -> afficher liste des BC disponibles
        if (idBc == null) {
            model.addAttribute("choisirBc", true);
            List<BonCommandeDto> bcs = bcQueryPort.getBcEnRetard(); // BC avec reliquat potentiel
            model.addAttribute("bcs", bcs);
            model.addAttribute("types", TypeReclamation.values());
            model.addAttribute("enteteSousTitre", "Choisissez un bon de commande");
            return "reception/reclamation-form";
        }

        // Étape 2 : BC sélectionné mais pas de ligne -> afficher les lignes du BC
        BonCommandeDto bc = bcQueryPort.findById(idBc);
        if (bc == null) {
            model.addAttribute("error", "Bon de commande introuvable : " + idBc);
            model.addAttribute("choisirBc", true);
            model.addAttribute("bcs", bcQueryPort.getBcEnRetard());
            model.addAttribute("types", TypeReclamation.values());
            model.addAttribute("enteteSousTitre", "Choisissez un bon de commande");
            return "reception/reclamation-form";
        }

        if (idBcLigne == null) {
            model.addAttribute("choisirLigne", true);
            model.addAttribute("bc", bc);
            model.addAttribute("lignes", bc.lignes());
            model.addAttribute("types", TypeReclamation.values());
            model.addAttribute("enteteSousTitre", bc.numero() + " - " + bc.fournisseur());
            return "reception/reclamation-form";
        }

        // Étape 3 : BC et ligne sélectionnés -> afficher formulaire de réclamation
        BonCommandeLigneDto ligne = bc.lignes().stream()
                .filter(l -> l.idBcLigne().equals(idBcLigne))
                .findFirst()
                .orElse(null);

        if (ligne == null) {
            model.addAttribute("error", "Ligne de BC introuvable : " + idBcLigne);
            model.addAttribute("choisirLigne", true);
            model.addAttribute("bc", bc);
            model.addAttribute("lignes", bc.lignes());
            model.addAttribute("types", TypeReclamation.values());
            model.addAttribute("enteteSousTitre", bc.numero() + " - " + bc.fournisseur());
            return "reception/reclamation-form";
        }

        model.addAttribute("idBc", idBc);
        model.addAttribute("idBcLigne", idBcLigne);
        model.addAttribute("bc", bc);
        model.addAttribute("ligne", ligne);
        model.addAttribute("types", TypeReclamation.values());
        model.addAttribute("enteteSousTitre", bc.numero() + " • " + ligne.articleLibelle());

        return "reception/reclamation-form";
    }

    @PostMapping("/reclamations/nouvelle")
    public String creerReclamation(@RequestParam("bc") Long idBc,
                                    @RequestParam("bcLigne") Long idBcLigne,
                                    @RequestParam("type") TypeReclamation type,
                                    @RequestParam("description") String description,
                                    @RequestParam("quantiteConcernee") BigDecimal quantiteConcernee,
                                    @RequestParam(value = "photos", required = false) List<MultipartFile> photos,
                                    RedirectAttributes ra) {
        try {
            Reclamation rec = service.creerReclamation(idBc, idBcLigne, type, description, quantiteConcernee, photos, utilisateur.getId());
            ra.addFlashAttribute("success", "Réclamation créée : " + rec.getNumero());
            return "redirect:/receptions/reclamations/" + rec.getId();
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/receptions/reclamations/nouvelle?bc=" + idBc + "&bcLigne=" + idBcLigne;
        }
    }

    @GetMapping("/reclamations/{id}")
    public String detailReclamation(@PathVariable Long id, Model model) {
        Reclamation rec = reclamationRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Réclamation introuvable : " + id));

        model.addAttribute("reclamation", rec);
        model.addAttribute("peutEnvoyer", rec.getStatut() == StatutReclamation.OUVERTE);
        model.addAttribute("peutCloturer", rec.getStatut() == StatutReclamation.REPONDUE);

        return "reception/reclamation-detail";
    }

    @PostMapping("/reclamations/{id}/envoyer")
    public String envoyerReclamation(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.envoyerReclamation(id, utilisateur.getId());
            ra.addFlashAttribute("success", "Réclamation envoyée au fournisseur");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/receptions/reclamations/" + id;
    }

    @PostMapping("/reclamations/{id}/cloturer")
    public String cloturerReclamation(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.cloturerReclamation(id, utilisateur.getId());
            ra.addFlashAttribute("success", "Réclamation clôturée");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/receptions/reclamations/" + id;
    }

    // ==================== RAPPROCHEMENT BC/BL/BR (Should) ====================

    @GetMapping("/rapprochement")
    public String rapprochementList(Model model) {
        // Liste de tous les BR pour choisir lequel rapprocher
        model.addAttribute("brList", brRepo.findAll(Sort.by("dateReception").descending()));
        return "reception/rapprochement";
    }

    @GetMapping("/{id}/rapprochement")
    public String rapprochement(@PathVariable Long id, Model model) {
        BonReception br = brRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("BR introuvable : " + id));

        // TODO: Récupérer BC + BL + BR lignes pour comparaison 3 colonnes
        model.addAttribute("br", br);
        model.addAttribute("lignes", brLigneRepo.findByIdBr(id));

        return "reception/rapprochement";
    }

    // ==================== ALERTES RETARD (Should) ====================

    @GetMapping("/alertes")
    public String alertesRetardAlias(Model model) {
        return alertesRetard(model);
    }

    @GetMapping("/alertes-retard")
    public String alertesRetard(Model model) {
        // TODO: BC ENVOYE/PARTIELLEMENT_RECU avec date_livraison_prevue dépassée et RAL > 0
        // Nécessite BonCommandeQueryPort (M2) + ReceptionQueryPort (ce module)
        model.addAttribute("alertes", List.of()); // Placeholder
        return "reception/alertes-retard";
    }

    // ==================== HELPERS (Stubs) ====================

    private List<LigneBcPourReception> getLignesBcDepuisM2(Long idBc) {
        // TODO: Appeler BonCommandeQueryPort de M2
        // Retourne : id_bc_ligne, article, quantite_commandee, quantite_deja_recue, quantite_restante
        // MOCK pour test UI
        if (idBc != null) {
            return List.of(
                new LigneBcPourReception(100L, "Article A - Réf 001", new BigDecimal("100"), BigDecimal.ZERO, new BigDecimal("100")),
                new LigneBcPourReception(101L, "Article B - Réf 002", new BigDecimal("50"), BigDecimal.ZERO, new BigDecimal("50")),
                new LigneBcPourReception(102L, "Article C - Réf 003", new BigDecimal("200"), new BigDecimal("30"), new BigDecimal("170"))
            );
        }
        return List.of();
    }

    private List<BlSimple> getBlsMock() {
        // MOCK pour test UI - BL fournisseurs en attente de réception
        return List.of(
            new BlSimple(1L, "BL-FOURN-001", "Fournisseur Alpha", LocalDate.now().minusDays(2)),
            new BlSimple(2L, "BL-FOURN-002", "Fournisseur Beta", LocalDate.now().minusDays(1)),
            new BlSimple(3L, "BL-FOURN-003", "Fournisseur Gamma", LocalDate.now())
        );
    }

    private List<DepotSimple> getDepotsDepuisM5() {
        // TODO: Appeler M5 pour liste dépôts type MAGASIN
        // MOCK pour test UI
        return List.of(
            new DepotSimple(1L, "MAG-CENTRAL", "Magasin Central"),
            new DepotSimple(2L, "MAG-SUD", "Magasin Sud"),
            new DepotSimple(3L, "MAG-NORD", "Magasin Nord"),
            new DepotSimple(4L, "DEPOT-PRINCIPAL", "Dépôt Principal")
        );
    }

    // DTOs internes
    public record LigneBcPourReception(Long idBcLigne, String article, BigDecimal qteCommandee,
                                        BigDecimal qteDejaRecue, BigDecimal qteRestante) {}
    public record BlSimple(Long id, String numeroBlFournisseur, String fournisseur, LocalDate dateLivraison) {}
    public record DepotSimple(Long id, String code, String libelle) {}
    public record ReceptionFiltres(Long bc, Long fournisseur, Long depot,
                                    StatutBonReception statut, LocalDate dateDebut, LocalDate dateFin) {}
}