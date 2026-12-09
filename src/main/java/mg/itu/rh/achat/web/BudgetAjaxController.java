package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.port.BudgetPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Year;
import java.util.Map;

@RestController
@RequestMapping("/api/achats/budget")
@RequiredArgsConstructor
public class BudgetAjaxController {

    private final BudgetPort budgetPort;

    @GetMapping("/disponible")
    public ResponseEntity<Map<String, Object>> getBudgetDisponible(
            @RequestParam Long idCentreCout,
            @RequestParam(required = false) Integer annee,
            @RequestParam(required = false) BigDecimal montantDemande) {
        
        if (annee == null) {
            annee = Year.now().getValue();
        }

        BigDecimal alloue = budgetPort.getBudgetAlloue(idCentreCout, annee);
        BigDecimal engage = budgetPort.getMontantEngage(idCentreCout, annee);
        BigDecimal consomme = budgetPort.getMontantConsomme(idCentreCout, annee);
        BigDecimal disponible = budgetPort.getBudgetDisponible(idCentreCout, annee);

        BigDecimal resteApresDemande = disponible;
        boolean depassement = false;

        if (montantDemande != null) {
            resteApresDemande = disponible.subtract(montantDemande);
            depassement = resteApresDemande.compareTo(BigDecimal.ZERO) < 0;
        }

        Map<String, Object> reponse = Map.of(
            "alloue", alloue,
            "engage", engage,
            "consomme", consomme,
            "disponible", disponible,
            "resteApresDemande", resteApresDemande,
            "depassement", depassement,
            "annee", annee
        );

        return ResponseEntity.ok(reponse);
    }

    @GetMapping("/verifier")
    public ResponseEntity<Map<String, Object>> verifierDisponibilite(
            @RequestParam Long idCentreCout,
            @RequestParam BigDecimal montant,
            @RequestParam(required = false) Integer annee) {
        
        if (annee == null) {
            annee = Year.now().getValue();
        }

        boolean disponible = budgetPort.verifierDisponibilite(idCentreCout, annee, montant);

        Map<String, Object> reponse = Map.of(
            "disponible", disponible,
            "montant", montant,
            "annee", annee
        );

        return ResponseEntity.ok(reponse);
    }
}
