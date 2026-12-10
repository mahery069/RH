package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.service.ComparateurFournisseurService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@RequestMapping("/achats/comparateur")
public class ComparateurFournisseurController {

    private final ComparateurFournisseurService comparateurService;

    @GetMapping
    public String afficherComparateur() {
        return "achats/comparateur/formulaire";
    }

    @PostMapping("/comparer")
    public String comparer(@RequestParam(required = false) List<Long> idsFournisseurs,
                          @RequestParam(required = false) String designation,
                          @RequestParam Map<String, String> allParams,
                          Model model) {
        
        // Extraire les critères prix (commencent par "prix_")
        Map<String, BigDecimal> criteresPrix = new HashMap<>();
        // Extraire les critères qualitatifs (commencent par "qualite_")
        Map<String, Integer> criteresQualitatifs = new HashMap<>();
        
        for (Map.Entry<String, String> entry : allParams.entrySet()) {
            if (entry.getKey().startsWith("prix_")) {
                String nomCritere = entry.getKey().substring(5);
                try {
                    criteresPrix.put(nomCritere, new BigDecimal(entry.getValue()));
                } catch (NumberFormatException e) {
                    // Ignorer les valeurs invalides
                }
            } else if (entry.getKey().startsWith("qualite_")) {
                String nomCritere = entry.getKey().substring(8);
                try {
                    criteresQualitatifs.put(nomCritere, Integer.parseInt(entry.getValue()));
                } catch (NumberFormatException e) {
                    // Ignorer les valeurs invalides
                }
            }
        }
        
        List<ComparateurFournisseurService.ResultatComparaison> resultats;
        
        if (idsFournisseurs != null && !idsFournisseurs.isEmpty()) {
            resultats = comparateurService.comparerFournisseurs(idsFournisseurs, criteresPrix, criteresQualitatifs);
        } else if (designation != null && !designation.isEmpty()) {
            resultats = comparateurService.comparerPourArticle(designation, criteresPrix, criteresQualitatifs);
        } else {
            resultats = List.of();
        }
        
        Map<String, Object> rapport = comparateurService.genererRapportComparaison(resultats);
        
        model.addAttribute("resultats", resultats);
        model.addAttribute("rapport", rapport);
        
        return "achats/comparateur/resultats";
    }
}
