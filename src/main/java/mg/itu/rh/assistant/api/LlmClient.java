package mg.itu.rh.assistant.api;

import java.util.List;
import java.util.Map;

public interface LlmClient {
    ResultatChat repondre(String message, List<String> outilsAutorises);

    record ResultatChat(String texte, String outil, Map<String, Object> arguments) {
        public ResultatChat(String texte, String outil) {
            this(texte, outil, Map.of());
        }
    }
}
