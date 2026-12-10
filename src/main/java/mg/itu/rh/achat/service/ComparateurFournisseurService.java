package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ComparateurFournisseurService {

    private final FournisseurRepository fournisseurRepository;

    public List<ResultatComparaison> comparerFournisseurs(List<Long> idsFournisseurs, 
                                                          Map<String, BigDecimal> criteresPrix,
                                                          Map<String, Integer> criteresQualitatifs) {
        
        List<Fournisseur> fournisseurs = fournisseurRepository.findAllById(idsFournisseurs);
        
        return fournisseurs.stream()
                .map(f -> calculerScore(f, criteresPrix, criteresQualitatifs))
                .sorted(Comparator.comparing(ResultatComparaison::getScoreTotal).reversed())
                .collect(Collectors.toList());
    }

    public List<ResultatComparaison> comparerPourArticle(String designation, 
                                                          Map<String, BigDecimal> criteresPrix,
                                                          Map<String, Integer> criteresQualitatifs) {
        
        // Récupérer tous les fournisseurs actifs
        List<Fournisseur> fournisseurs = fournisseurRepository.findAll().stream()
                .filter(f -> f.isEstActif())
                .collect(Collectors.toList());
        
        return fournisseurs.stream()
                .map(f -> calculerScore(f, criteresPrix, criteresQualitatifs))
                .sorted(Comparator.comparing(ResultatComparaison::getScoreTotal).reversed())
                .collect(Collectors.toList());
    }

    private ResultatComparaison calculerScore(Fournisseur fournisseur, 
                                              Map<String, BigDecimal> criteresPrix,
                                              Map<String, Integer> criteresQualitatifs) {
        
        ResultatComparaison resultat = new ResultatComparaison();
        resultat.setIdFournisseur(fournisseur.getId());
        resultat.setNomFournisseur(fournisseur.getRaisonSociale());
        
        Map<String, Double> scores = new HashMap<>();
        double scoreTotal = 0.0;
        double ponderationTotale = 0.0;
        
        // Calculer les scores pour chaque critère
        for (Map.Entry<String, BigDecimal> entry : criteresPrix.entrySet()) {
            String critere = entry.getKey();
            BigDecimal valeur = entry.getValue();
            double ponderation = 0.4; // Ponderation par défaut pour les critères prix
            
            // Score inversé pour le prix (moins cher = meilleur score)
            double scorePrix = calculerScorePrix(valeur);
            scores.put(critere, scorePrix);
            scoreTotal += scorePrix * ponderation;
            ponderationTotale += ponderation;
        }
        
        for (Map.Entry<String, Integer> entry : criteresQualitatifs.entrySet()) {
            String critere = entry.getKey();
            Integer valeur = entry.getValue();
            double ponderation = 0.3; // Ponderation par défaut pour les critères qualitatifs
            
            // Score direct pour les critères qualitatifs (plus élevé = meilleur score)
            double scoreQualitatif = calculerScoreQualitatif(valeur);
            scores.put(critere, scoreQualitatif);
            scoreTotal += scoreQualitatif * ponderation;
            ponderationTotale += ponderation;
        }
        
        // Normaliser le score total
        if (ponderationTotale > 0) {
            resultat.setScoreTotal(scoreTotal / ponderationTotale);
        } else {
            resultat.setScoreTotal(0.0);
        }
        
        resultat.setScoresParCritere(scores);
        
        return resultat;
    }

    private double calculerScorePrix(BigDecimal prix) {
        // Score inversé : prix bas = score élevé
        // Normalisation entre 0 et 10
        double prixDouble = prix.doubleValue();
        double score = 10.0 / (1.0 + (prixDouble / 1000000.0)); // Ajuster selon l'échelle des prix
        return Math.min(10.0, Math.max(0.0, score));
    }

    private double calculerScoreQualitatif(Integer valeur) {
        // Score direct : valeur élevée = score élevé
        // Normalisation entre 0 et 10
        double score = valeur / 10.0; // Sur une échelle de 0 à 100
        return Math.min(10.0, Math.max(0.0, score));
    }

    public Map<String, Object> genererRapportComparaison(List<ResultatComparaison> resultats) {
        Map<String, Object> rapport = new HashMap<>();
        
        rapport.put("nombreFournisseurs", resultats.size());
        rapport.put("meilleurFournisseur", resultats.isEmpty() ? null : resultats.get(0));
        rapport.put("classement", resultats);
        
        // Statistiques
        if (!resultats.isEmpty()) {
            double moyenneScore = resultats.stream()
                    .mapToDouble(ResultatComparaison::getScoreTotal)
                    .average()
                    .orElse(0.0);
            
            double ecartType = Math.sqrt(resultats.stream()
                    .mapToDouble(r -> Math.pow(r.getScoreTotal() - moyenneScore, 2))
                    .average()
                    .orElse(0.0));
            
            rapport.put("scoreMoyen", BigDecimal.valueOf(moyenneScore).setScale(2, RoundingMode.HALF_UP));
            rapport.put("ecartType", BigDecimal.valueOf(ecartType).setScale(2, RoundingMode.HALF_UP));
        }
        
        return rapport;
    }

    public static class ResultatComparaison {
        private Long idFournisseur;
        private String nomFournisseur;
        private double scoreTotal;
        private Map<String, Double> scoresParCritere;

        public Long getIdFournisseur() { return idFournisseur; }
        public void setIdFournisseur(Long idFournisseur) { this.idFournisseur = idFournisseur; }
        
        public String getNomFournisseur() { return nomFournisseur; }
        public void setNomFournisseur(String nomFournisseur) { this.nomFournisseur = nomFournisseur; }
        
        public double getScoreTotal() { return scoreTotal; }
        public void setScoreTotal(double scoreTotal) { this.scoreTotal = scoreTotal; }
        
        public Map<String, Double> getScoresParCritere() { return scoresParCritere; }
        public void setScoresParCritere(Map<String, Double> scoresParCritere) { this.scoresParCritere = scoresParCritere; }
    }
}
