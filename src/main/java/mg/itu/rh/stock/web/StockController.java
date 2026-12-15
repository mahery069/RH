package mg.itu.rh.stock.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.stock.service.StockService;
import mg.itu.rh.stock.service.StockService.Article;
import mg.itu.rh.stock.service.StockService.ArticleForm;
import mg.itu.rh.stock.service.StockService.Depot;
import mg.itu.rh.stock.service.StockService.EvolutionStock;
import mg.itu.rh.stock.service.StockService.Inventaire;
import mg.itu.rh.stock.service.StockService.InventaireLigne;
import mg.itu.rh.stock.service.StockService.Mouvement;
import mg.itu.rh.stock.service.StockService.MouvementForm;
import mg.itu.rh.stock.service.StockService.Quarantaine;
import mg.itu.rh.stock.service.StockService.StockLigne;
import mg.itu.rh.stock.service.StockService.TransfertForm;
import mg.itu.rh.stock.service.StockAlertService;
import mg.itu.rh.stock.service.StockAlertService.AlerteStock;
import mg.itu.rh.stock.service.InventaireLivePublisher;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.http.MediaType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class StockController {

    private final StockService service;
    private final StockAlertService alertService;
    private final InventaireLivePublisher livePublisher;

    @GetMapping("/articles")
    public String articles(@RequestParam(required = false) String q,
                           @RequestParam(required = false) Long depotId,
                           Model model) {
        model.addAttribute("articles", service.articles(q, depotId));
        model.addAttribute("stocks", service.stocks(null, depotId));
        model.addAttribute("depots", service.depots());
        model.addAttribute("q", q);
        model.addAttribute("depotId", depotId);
        model.addAttribute("articleForm", new ArticleForm(null, null, null, null, null,
                "MATIERE_PREMIERE", null, null, null, null, new BigDecimal("20")));
        model.addAttribute("depotForm", new DepotForm(null, null, "MAGASIN"));
        return "stock/articles";
    }

    @PostMapping("/articles")
    public String enregistrerArticle(@ModelAttribute ArticleForm articleForm, RedirectAttributes ra) {
        try {
            service.enregistrerArticle(articleForm);
            ra.addFlashAttribute("succes", articleForm.id() == null ? "Article créé" : "Article modifié");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/articles";
    }

    @PostMapping("/articles/depot")
    public String creerDepot(@ModelAttribute DepotForm form, RedirectAttributes ra) {
        try {
            service.creerDepot(form.code(), form.libelle(), form.type());
            ra.addFlashAttribute("succes", "Dépôt créé");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/articles";
    }

    @PostMapping("/articles/depot/{id}/actif")
    public String changerDepotActif(@PathVariable Long id, @RequestParam boolean actif, RedirectAttributes ra) {
        try {
            service.activerDepot(id, actif);
            ra.addFlashAttribute("succes", actif ? "Dépôt activé" : "Dépôt désactivé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/articles";
    }

    @GetMapping("/articles/{id}/edit")
    public String editerArticle(@PathVariable Long id, Model model) {
        Article article = service.articles(null, null).stream().filter(a -> a.id().equals(id))
                .findFirst().orElseThrow(() -> new RegleMetierException("Article introuvable"));
        model.addAttribute("articles", service.articles(null, null));
        model.addAttribute("stocks", service.stocks(null, null));
        model.addAttribute("depots", service.depots());
        model.addAttribute("articleForm", new ArticleForm(article.id(), article.code(),
                article.codeBarre(), article.libelle(), article.categorie(), article.type(),
                article.unite(), article.stockMin(), article.stockMax(), article.prixVente(), article.tauxTva()));
        model.addAttribute("depotForm", new DepotForm(null, null, "MAGASIN"));
        model.addAttribute("edition", true);
        return "stock/articles";
    }

    @PostMapping("/articles/{id}/actif")
    public String changerActif(@PathVariable Long id, @RequestParam boolean actif, RedirectAttributes ra) {
        try {
            service.activerArticle(id, actif);
            ra.addFlashAttribute("succes", actif ? "Article activé" : "Article désactivé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/articles";
    }

    @GetMapping(value = "/articles/{id}/etiquette.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> etiquetteArticlePdf(@PathVariable Long id) {
        Article article = service.articles(null, null).stream()
                .filter(item -> item.id().equals(id)).findFirst()
                .orElseThrow(() -> new RegleMetierException("Article introuvable"));
        byte[] pdf = etiquettePdf(article.code(), "ARTICLE:" + article.code(),
                article.code() + " - " + article.libelle());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "inline; filename=\"etiquette-" + article.code() + ".pdf\"")
                .body(pdf);
    }

    @GetMapping(value = "/depots/{depotId}/emplacements/{code}/etiquette.pdf",
            produces = MediaType.APPLICATION_PDF_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> etiquetteEmplacementPdf(@PathVariable Long depotId,
                                                          @PathVariable String code) {
        Depot depot = service.depots().stream().filter(item -> item.id().equals(depotId)).findFirst()
                .orElseThrow(() -> new RegleMetierException("Dépôt introuvable"));
        if (code == null || code.isBlank()) throw new RegleMetierException("Code d'emplacement obligatoire");
        String codeNettoye = code.trim();
        byte[] pdf = etiquettePdf(codeNettoye, "EMPLACEMENT:" + depotId + ":" + codeNettoye,
                depot.libelle() + " - " + codeNettoye);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "inline; filename=\"emplacement-" + codeNettoye + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/stock")
    public String stock(@RequestParam(required = false) Long articleId,
                        @RequestParam(required = false) Long depotId, Model model) {
        model.addAttribute("stocks", service.stocks(articleId, depotId));
        model.addAttribute("articles", service.articles(null, null));
        model.addAttribute("depots", service.depots());
        model.addAttribute("articleId", articleId);
        model.addAttribute("depotId", depotId);
        return "stock/liste";
    }

    @GetMapping("/stock/alertes")
    public String alertes(Model model) {
        List<AlerteStock> alertes = alertService.alertes();
        model.addAttribute("alertes", alertes);
        model.addAttribute("sousSeuil", alertes.stream().filter(AlerteStock::sousSeuil).count());
        return "stock/alertes";
    }

    @PostMapping("/stock/alertes/declencher")
    public String declencherDAAutomatiques(RedirectAttributes ra) {
        try {
            alertService.creerDemandesAutomatiques();
            ra.addFlashAttribute("succes", "Demandes d'achat automatiques créées pour les articles sous le seuil.");
        } catch (Exception e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/stock/alertes";
    }

    @GetMapping("/stock/{articleId}")
    public String ficheStock(@PathVariable Long articleId,
                             @RequestParam(required = false) Long depotId, Model model) {
        List<StockLigne> lignes = service.stocks(articleId, depotId);
        if (lignes.isEmpty()) throw new RegleMetierException("Aucune fiche stock trouvée pour cet article");
        model.addAttribute("lignes", lignes);
        model.addAttribute("article", lignes.get(0));
        model.addAttribute("mouvements", service.mouvements(articleId, depotId));
        model.addAttribute("lots", service.lots(articleId, depotId));
        model.addAttribute("evolution", service.evolution(articleId, depotId));
        return "stock/fiche";
    }

    @GetMapping("/stock/mouvements")
    public String mouvements(@RequestParam(required = false) Long articleId,
                             @RequestParam(required = false) Long depotId, Model model) {
        model.addAttribute("mouvements", service.mouvements(articleId, depotId));
        model.addAttribute("articles", service.articles(null, null));
        model.addAttribute("depots", service.depots());
        model.addAttribute("articleId", articleId);
        model.addAttribute("depotId", depotId);
        boolean peutApprouver = service.peutApprouver();
        model.addAttribute("peutApprouver", peutApprouver);
        model.addAttribute("operationsEnAttente", peutApprouver ? service.operationsEnAttente() : List.of());
        model.addAttribute("mouvementForm", new MouvementForm(null, null, null, null,
                null, null, "SORTIE_SERVICE", "SORTIE", null));
        model.addAttribute("transfertForm", new TransfertForm(null, null, null, null, null, null));
        return "stock/mouvements";
    }

    @PostMapping("/stock/mouvements")
    public String mouvement(@ModelAttribute MouvementForm form, RedirectAttributes ra) {
        try {
            boolean enAttente = service.mouvement(form);
            ra.addFlashAttribute("succes", enAttente
                    ? "Ajustement soumis à l'approbation d'un autre responsable"
                    : "Mouvement de stock enregistré");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/stock/mouvements";
    }

    @PostMapping("/stock/mouvements/{id}/decision")
    public String deciderOperation(@PathVariable Long id, @RequestParam boolean approuver,
                                   @RequestParam String motif, RedirectAttributes ra) {
        try {
            service.deciderOperation(id, approuver, motif);
            ra.addFlashAttribute("succes", approuver ? "Ajustement approuvé et exécuté" : "Ajustement rejeté");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/stock/mouvements";
    }

    @PostMapping("/stock/mouvements/transfert")
    public String transfert(@ModelAttribute TransfertForm form, RedirectAttributes ra) {
        try {
            service.transferer(form);
            ra.addFlashAttribute("succes", "Transfert de stock enregistré");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/stock/mouvements";
    }

    @GetMapping("/stock/quarantaine")
    public String quarantaine(Model model) {
        preparerQuarantaine(model);
        return "stock/quarantaine";
    }

    @PostMapping("/stock/quarantaine")
    public String mettreEnQuarantaine(@RequestParam Long articleId, @RequestParam Long depotId,
                                      @RequestParam BigDecimal quantite, @RequestParam String motif,
                                      @RequestParam String origine, @RequestParam(required = false) String lot,
                                      @RequestParam(required = false) LocalDate datePeremption,
                                      RedirectAttributes ra) {
        try {
            service.mettreEnQuarantaine(articleId, depotId, quantite, motif, origine, lot, datePeremption);
            ra.addFlashAttribute("succes", "Article mis en quarantaine");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/stock/quarantaine";
    }

    @PostMapping("/stock/quarantaine/{id}/decision")
    public String deciderQuarantaine(@PathVariable Long id, @RequestParam boolean liberer,
                                     @RequestParam(required = false) Long depotCibleId,
                                     @RequestParam String motif, RedirectAttributes ra) {
        try {
            service.deciderQuarantaine(id, liberer, depotCibleId, motif);
            ra.addFlashAttribute("succes", liberer ? "Article libéré et transféré" : "Article mis au rebut");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/stock/quarantaine";
    }

    @GetMapping("/inventaires")
    public String inventaires(Model model) {
        model.addAttribute("inventaires", service.inventaires());
        model.addAttribute("depots", service.depots());
        model.addAttribute("date", LocalDate.now());
        return "stock/inventaires";
    }

    @PostMapping("/inventaires")
    public String ouvrirInventaire(@RequestParam String numero, @RequestParam Long depotId,
                                   @RequestParam String type, RedirectAttributes ra) {
        try {
            Long id = service.ouvrirInventaire(numero, depotId, type);
            ra.addFlashAttribute("succes", "Inventaire ouvert. Les quantités théoriques sont figées.");
            return "redirect:/inventaires/" + id;
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
            return "redirect:/inventaires";
        }
    }

    @GetMapping("/inventaires/{id}")
    public String detailInventaire(@PathVariable Long id, Model model) {
        Inventaire inventaire = service.inventaires().stream().filter(i -> i.id().equals(id))
                .findFirst().orElseThrow(() -> new RegleMetierException("Inventaire introuvable"));
        List<InventaireLigne> lignes = service.lignesInventaire(id);
        model.addAttribute("inventaire", inventaire);
        model.addAttribute("lignes", lignes);
        return "stock/inventaire-fiche";
    }

    @GetMapping("/inventaires/mobile/{id}")
    public String inventaireMobile(@PathVariable Long id, Model model) {
        Inventaire inventaire = service.inventaires().stream().filter(i -> i.id().equals(id))
                .findFirst().orElseThrow(() -> new RegleMetierException("Inventaire introuvable"));
        if (!"OUVERT".equals(inventaire.statut())) {
            throw new RegleMetierException("Le comptage mobile est fermé pour cet inventaire");
        }
        model.addAttribute("inventaire", inventaire);
        model.addAttribute("lignes", service.lignesInventaire(id));
        return "stock/inventaire-mobile";
    }

    @GetMapping("/inventaires/{id}/rechercher")
    @ResponseBody
    public ResponseEntity<?> rechercherArticleScanne(@PathVariable Long id, @RequestParam String code) {
        try {
            return ResponseEntity.ok(service.trouverLigneInventaireParCode(id, code));
        } catch (RegleMetierException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", e.getMessage()));
        }
    }

    @PostMapping("/inventaires/{id}/mobile/compter")
    public String compterMobile(@PathVariable Long id, @RequestParam Long ligneId,
                                @RequestParam BigDecimal quantite, @RequestParam(required = false) String motif,
                                RedirectAttributes ra) {
        try {
            service.compterInventaire(ligneId, quantite, motif);
            ra.addFlashAttribute("succes", "Comptage mobile enregistré");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/inventaires/mobile/" + id;
    }

    @GetMapping("/inventaires/{id}/flux")
    @ResponseBody
    public SseEmitter fluxInventaire(@PathVariable Long id) {
        service.lignesInventaire(id);
        return livePublisher.connecter(id);
    }

    @PostMapping("/inventaires/{id}/compter")
    public String compter(@PathVariable Long id, @RequestParam Long ligneId,
                          @RequestParam BigDecimal quantite, @RequestParam(required = false) String motif,
                          RedirectAttributes ra) {
        try {
            service.compterInventaire(ligneId, quantite, motif);
            ra.addFlashAttribute("succes", "Comptage enregistré");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/inventaires/" + id;
    }

    @PostMapping("/inventaires/{id}/approuver")
    public String approuverInventaire(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.approuverInventaire(id);
            ra.addFlashAttribute("succes", "Écarts approuvés et mouvements correctifs générés");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/inventaires/" + id;
    }

    @PostMapping("/inventaires/{id}/rapprocher")
    public String rapprocherInventaire(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.terminerComptageInventaire(id);
            ra.addFlashAttribute("succes", "Comptage terminé. Les écarts peuvent être rapprochés.");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/inventaires/" + id;
    }

    @PostMapping("/inventaires/{id}/cloturer")
    public String cloturerInventaire(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.cloturerInventaire(id);
            ra.addFlashAttribute("succes", "Inventaire clôturé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/inventaires/" + id;
    }

    private void preparerQuarantaine(Model model) {
        List<Depot> depots = service.depots();
        model.addAttribute("lignes", service.quarantaine());
        model.addAttribute("articles", service.articles(null, null));
        model.addAttribute("depots", depots);
        model.addAttribute("depotsCibles", depots.stream().filter(d -> !"QUARANTAINE".equals(d.type())).toList());
    }

    private byte[] etiquettePdf(String codeCourt, String payload, String libelle) {
        try {
            var hints = Map.<EncodeHintType, Object>of(EncodeHintType.MARGIN, 1);
            var matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 180, 180, hints);
            ByteArrayOutputStream image = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(MatrixToImageWriter.toBufferedImage(matrix), "PNG", image);
            String qrBase64 = Base64.getEncoder().encodeToString(image.toByteArray());
            String html = """
                    <html><head><style>
                    body { font-family: sans-serif; margin: 8mm; }
                    .label { width: 70mm; border: 1px solid #333; padding: 5mm; text-align: center; }
                    img { width: 45mm; height: 45mm; }
                    h1 { font-size: 14pt; margin: 3mm 0 2mm; }
                    p { font-size: 10pt; margin: 1mm 0; }
                    </style></head><body><div class="label">
                    <img src="data:image/png;base64,%s"/>
                    <h1>%s</h1><p>%s</p>
                    </div></body></html>
                    """.formatted(qrBase64, HtmlUtils.htmlEscape(codeCourt),
                    HtmlUtils.htmlEscape(libelle));
            ByteArrayOutputStream pdf = new ByteArrayOutputStream();
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(html, "");
            builder.toStream(pdf);
            builder.run();
            return pdf.toByteArray();
        } catch (WriterException | java.io.IOException e) {
            throw new IllegalStateException("Impossible de générer l'étiquette QR", e);
        }
    }

    private String messageErreur(Exception e) {
        return e instanceof RegleMetierException ? e.getMessage()
                : "Enregistrement impossible : une contrainte de la base de données a été violée. "
                        + "Vérifiez les données saisies et consultez les journaux pour le détail.";
    }

    public record DepotForm(String code, String libelle, String type) {}
}
