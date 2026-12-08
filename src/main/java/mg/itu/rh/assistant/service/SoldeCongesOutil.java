package mg.itu.rh.assistant.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.assistant.api.ContexteUtilisateur;
import mg.itu.rh.assistant.api.OutilAssistant;
import mg.itu.rh.conge.service.CongesService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class SoldeCongesOutil implements OutilAssistant {
    private final CongesService congesService;

    @Override public String nom() { return "solde_conges"; }
    @Override public String description() { return "Retourne les soldes de congés visibles pour l'utilisateur courant."; }
    @Override public String schemaParametresJson() { return "{\"type\":\"object\",\"properties\":{},\"additionalProperties\":false}"; }
    @Override public Set<String> rolesAutorises() { return Set.of("EMPLOYE"); }

    @Override
    public Map<String, Object> executer(Map<String, Object> arguments, ContexteUtilisateur contexte) {
        List<Map<String, Object>> soldes = congesService.mesSoldes().stream().map(s -> Map.<String, Object>of(
                "annee", s.getAnnee(),
                "type", s.getTypeConge().getLibelle(),
                "joursDisponibles", s.getSoldeActuel())).toList();
        return Map.of("soldes", soldes);
    }
}
