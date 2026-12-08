package mg.itu.rh.assistant.service;

import mg.itu.rh.assistant.api.LlmClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@ConditionalOnProperty(name = "rh.assistant.provider", havingValue = "demo", matchIfMissing = true)
public class FakeLlmClient implements LlmClient {
    private static final Pattern DATE_ISO = Pattern.compile("\\b\\d{4}-\\d{2}-\\d{2}\\b");
    private static final Pattern DATE_FRANCAISE = Pattern.compile(
            "\\bdu\\s+(\\d{1,2})\\s+au\\s+(\\d{1,2})\\s+"
                    + "(janvier|fevrier|mars|avril|mai|juin|juillet|aout|septembre|octobre|novembre|decembre)"
                    + "(?:\\s+(\\d{4}))?\\b");

    @Override
    public ResultatChat repondre(String message, List<String> outilsAutorises) {
        String normalise = normaliser(message);
        if (normalise.contains("pose") && (normalise.contains("conge") || normalise.contains("absence"))
                && outilsAutorises.contains("proposer_demande_conge")) {
            return new ResultatChat("Je ne crée aucune demande sans votre confirmation. Vérifiez le formulaire puis soumettez-le vous-même.",
                    "proposer_demande_conge", dates(message));
        }
        if ((normalise.contains("solde") || normalise.contains("conge"))
                && outilsAutorises.contains("solde_conges")) {
            return new ResultatChat("Voici les soldes enregistrés dans votre dossier :", "solde_conges");
        }
        if ((normalise.contains("pointage") || normalise.contains("retard") || normalise.contains("heures"))
                && outilsAutorises.contains("resume_temps")) {
            return new ResultatChat("Voici le récapitulatif calculé pour le mois en cours :", "resume_temps");
        }
        if (normalise.contains("anomalie") && outilsAutorises.contains("anomalies_ouvertes")) {
            return new ResultatChat("Voici les anomalies de pointage ouvertes auxquelles votre rôle donne accès :", "anomalies_ouvertes");
        }
        return new ResultatChat("L'assistant fonctionne en mode local de démonstration. Je peux consulter vos soldes de congés ou votre récapitulatif de temps selon vos droits.", null);
    }

    private Map<String, Object> dates(String message) {
        Matcher matcher = DATE_ISO.matcher(message);
        if (matcher.find()) {
            String debut = matcher.group();
            if (!matcher.find()) {
                return Map.of();
            }
            String fin = matcher.group();
            return dateValide(debut) && dateValide(fin) ? Map.of("debut", debut, "fin", fin) : Map.of();
        }

        matcher = DATE_FRANCAISE.matcher(normaliser(message));
        if (!matcher.find()) {
            return Map.of();
        }
        try {
            int jourDebut = Integer.parseInt(matcher.group(1));
            int jourFin = Integer.parseInt(matcher.group(2));
            int mois = mois(matcher.group(3));
            int annee = matcher.group(4) == null ? LocalDate.now().getYear() : Integer.parseInt(matcher.group(4));
            LocalDate debut = LocalDate.of(annee, mois, jourDebut);
            LocalDate fin = LocalDate.of(annee, mois, jourFin);
            if (matcher.group(4) == null && debut.isBefore(LocalDate.now())) {
                debut = debut.plusYears(1);
                fin = fin.plusYears(1);
            }
            return fin.isBefore(debut) ? Map.of() : Map.of("debut", debut.toString(), "fin", fin.toString());
        } catch (DateTimeParseException | NumberFormatException e) {
            return Map.of();
        }
    }

    private boolean dateValide(String date) {
        try {
            LocalDate.parse(date);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    private String normaliser(String texte) {
        return Normalizer.normalize(texte, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private int mois(String nom) {
        return switch (nom) {
            case "janvier" -> 1;
            case "fevrier" -> 2;
            case "mars" -> 3;
            case "avril" -> 4;
            case "mai" -> 5;
            case "juin" -> 6;
            case "juillet" -> 7;
            case "aout" -> 8;
            case "septembre" -> 9;
            case "octobre" -> 10;
            case "novembre" -> 11;
            case "decembre" -> 12;
            default -> throw new IllegalArgumentException("Mois inconnu");
        };
    }
}
