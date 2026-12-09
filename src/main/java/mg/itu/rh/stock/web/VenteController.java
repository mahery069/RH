package mg.itu.rh.stock.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.stock.service.StockService;
import mg.itu.rh.stock.service.StockService.Article;
import mg.itu.rh.stock.service.VenteService;
import mg.itu.rh.stock.service.VenteService.Client;
import mg.itu.rh.stock.service.VenteService.Commande;
import mg.itu.rh.stock.service.VenteService.Devis;
import mg.itu.rh.stock.service.VenteService.LigneCommandeDetail;
import mg.itu.rh.stock.service.VenteService.LigneVenteForm;
import mg.itu.rh.stock.service.VenteService.Livraison;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class VenteController {

    private final VenteService service;
    private final StockService stockService;

    @GetMapping("/devis")
    public String devis(Model model) {
        model.addAttribute("devis", service.devis());
        model.addAttribute("clients", actifs(service.clients()));
        model.addAttribute("articles", articlesVendables());
        model.addAttribute("clientForm", new ClientForm(null, null, null));
        return "stock/devis";
    }

    @PostMapping("/devis/client")
    public String creerClient(@RequestParam String code, @RequestParam String nom,
                              @RequestParam(required = false) String email,
                              @RequestParam(required = false) String telephone,
                              RedirectAttributes ra) {
        try {
            service.creerClient(code, nom, email, telephone);
            ra.addFlashAttribute("succes", "Client créé");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/devis";
    }

    @PostMapping("/devis")
    public String creerDevis(@RequestParam Long clientId,
                             @RequestParam("articleId") List<Long> articleIds,
                             @RequestParam("quantite") List<BigDecimal> quantites,
                             @RequestParam("prixUnitaire") List<BigDecimal> prix,
                             RedirectAttributes ra) {
        try {
            Long id = service.creerDevis(clientId, lignes(articleIds, quantites, prix));
            ra.addFlashAttribute("succes", "Devis créé");
            return "redirect:/devis";
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
            return "redirect:/devis";
        }
    }

    @PostMapping("/devis/{id}/accepter")
    public String accepterDevis(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Long commandeId = service.convertirDevis(id);
            ra.addFlashAttribute("succes", "Devis accepté et commande réservée");
            return "redirect:/commandes/" + commandeId;
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
            return "redirect:/devis";
        }
    }

    @GetMapping("/commandes")
    public String commandes(Model model) {
        model.addAttribute("commandes", service.commandes());
        model.addAttribute("clients", actifs(service.clients()));
        model.addAttribute("articles", articlesVendables());
        return "stock/commandes";
    }

    @PostMapping("/commandes")
    public String creerCommande(@RequestParam Long clientId,
                                @RequestParam("articleId") List<Long> articleIds,
                                @RequestParam("quantite") List<BigDecimal> quantites,
                                @RequestParam("prixUnitaire") List<BigDecimal> prix,
                                RedirectAttributes ra) {
        try {
            Long id = service.creerCommande(clientId, lignes(articleIds, quantites, prix));
            ra.addFlashAttribute("succes", "Commande enregistrée et stock réservé");
            return "redirect:/commandes/" + id;
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
            return "redirect:/commandes";
        }
    }

    @GetMapping("/commandes/{id}")
    public String commande(@PathVariable Long id, Model model) {
        Commande commande = service.commandes().stream().filter(c -> c.id().equals(id))
                .findFirst().orElseThrow(() -> new RegleMetierException("Commande introuvable"));
        List<LigneCommandeDetail> lignes = service.lignesCommande(id);
        model.addAttribute("commande", commande);
        model.addAttribute("lignes", lignes);
        model.addAttribute("depots", stockService.depots());
        return "stock/commande-fiche";
    }

    @PostMapping("/commandes/{id}/livrer")
    public String livrer(@PathVariable Long id, @RequestParam Long ligneId,
                         @RequestParam BigDecimal quantite, RedirectAttributes ra) {
        try {
            service.livrer(id, ligneId, quantite);
            ra.addFlashAttribute("succes", "Livraison validée et stock sorti selon FEFO");
        } catch (RegleMetierException | DataIntegrityViolationException e) {
            ra.addFlashAttribute("erreur", messageErreur(e));
        }
        return "redirect:/commandes/" + id;
    }

    @GetMapping("/livraisons")
    public String livraisons(Model model) {
        List<Livraison> livraisons = service.livraisons();
        model.addAttribute("livraisons", livraisons);
        model.addAttribute("factureEnAttente", true);
        return "stock/livraisons";
    }

    private List<Article> articlesVendables() {
        return stockService.articles(null, null).stream()
                .filter(a -> a.actif() && "PRODUIT_FINI".equals(a.type())).toList();
    }

    private static List<Client> actifs(List<Client> clients) {
        return clients.stream().filter(Client::actif).toList();
    }

    private static List<LigneVenteForm> lignes(List<Long> articles, List<BigDecimal> quantites,
                                               List<BigDecimal> prix) {
        if (articles.size() != quantites.size() || articles.size() != prix.size()) {
            throw new RegleMetierException("Les articles, quantités et prix ne correspondent pas");
        }
        List<LigneVenteForm> lignes = new ArrayList<>();
        for (int i = 0; i < articles.size(); i++) {
            lignes.add(new LigneVenteForm(articles.get(i), quantites.get(i), prix.get(i)));
        }
        return lignes;
    }

    private String messageErreur(Exception e) {
        return e instanceof RegleMetierException ? e.getMessage()
                : "Enregistrement impossible : vérifiez les références et les codes saisis.";
    }

    public record ClientForm(String code, String nom, String email) {}
}
