package mg.itu.rh.assistant.api;

import java.util.Map;
import java.util.Set;

public interface OutilAssistant {
    String nom();
    String description();
    String schemaParametresJson();
    Set<String> rolesAutorises();
    Map<String, Object> executer(Map<String, Object> arguments, ContexteUtilisateur contexte);
}
