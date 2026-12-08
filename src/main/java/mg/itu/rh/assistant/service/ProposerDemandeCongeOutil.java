package mg.itu.rh.assistant.service;

import mg.itu.rh.assistant.api.ContexteUtilisateur;
import mg.itu.rh.assistant.api.OutilAssistant;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

@Component
public class ProposerDemandeCongeOutil implements OutilAssistant {
    @Override public String nom() { return "proposer_demande_conge"; }
    @Override public String description() { return "Propose uniquement le lien vers le formulaire de congé; n'enregistre aucune demande."; }
    @Override public String schemaParametresJson() {
        return "{\"type\":\"object\",\"properties\":{\"debut\":{\"type\":\"string\",\"format\":\"date\"},\"fin\":{\"type\":\"string\",\"format\":\"date\"}},\"additionalProperties\":false}";
    }
    @Override public Set<String> rolesAutorises() { return Set.of("EMPLOYE"); }

    @Override
    public Map<String, Object> executer(Map<String, Object> arguments, ContexteUtilisateur contexte) {
        if (arguments == null) {
            throw new RegleMetierException("Les paramètres de la proposition sont obligatoires");
        }
        if (arguments.keySet().stream().anyMatch(cle -> !Set.of("debut", "fin").contains(cle))) {
            throw new RegleMetierException("Paramètres de demande de congé non autorisés");
        }
        UriComponentsBuilder url = UriComponentsBuilder.fromPath("/conges/demandes/new");
        Object debut = arguments.get("debut");
        Object fin = arguments.get("fin");
        if (debut == null ^ fin == null) {
            throw new RegleMetierException("Les deux dates doivent être renseignées");
        }
        if (debut instanceof String dateDebut && fin instanceof String dateFin) {
            try {
                LocalDate start = LocalDate.parse(dateDebut);
                LocalDate end = LocalDate.parse(dateFin);
                if (end.isBefore(start)) {
                    throw new RegleMetierException("La date de fin précède la date de début");
                }
                url.queryParam("debut", start).queryParam("fin", end);
            } catch (java.time.format.DateTimeParseException e) {
                throw new RegleMetierException("Format de date invalide pour la proposition de congé");
            }
        }
        return Map.of("message", "Aucune demande n'a été créée. Vérifiez le formulaire puis confirmez vous-même.",
                "url", url.build().encode().toUriString());
    }
}
