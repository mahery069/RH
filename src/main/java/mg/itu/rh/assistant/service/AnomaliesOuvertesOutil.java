package mg.itu.rh.assistant.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.assistant.api.ContexteUtilisateur;
import mg.itu.rh.assistant.api.OutilAssistant;
import mg.itu.rh.temps.repository.AnomaliePointageRepository;
import mg.itu.rh.temps.model.AnomaliePointage;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AnomaliesOuvertesOutil implements OutilAssistant {
    private final AnomaliePointageRepository anomalies;

    @Override public String nom() { return "anomalies_ouvertes"; }
    @Override public String description() { return "Liste les anomalies de pointage ouvertes pour les rôles RH et ADMIN."; }
    @Override public String schemaParametresJson() { return "{\"type\":\"object\",\"properties\":{},\"additionalProperties\":false}"; }
    @Override public Set<String> rolesAutorises() { return Set.of("RH", "ADMIN"); }

    @Override
    public Map<String, Object> executer(Map<String, Object> arguments, ContexteUtilisateur contexte) {
        var resultats = anomalies.findByStatut(AnomaliePointage.Statut.OUVERTE).stream()
                .map(a -> Map.<String, Object>of("date", a.getDate(), "type", a.getType().name(),
                        "matricule", a.getEmploye().getMatricule()))
                .toList();
        return Map.of("anomalies", resultats);
    }
}
