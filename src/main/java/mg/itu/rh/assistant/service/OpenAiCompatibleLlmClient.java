package mg.itu.rh.assistant.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import mg.itu.rh.assistant.api.LlmClient;
import mg.itu.rh.assistant.api.OutilAssistant;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "rh.assistant.provider", havingValue = "openai-compatible")
public class OpenAiCompatibleLlmClient implements LlmClient {

    private final RestClient client;
    private final ObjectMapper objectMapper;
    private final List<OutilAssistant> outils;
    private final String model;

    public OpenAiCompatibleLlmClient(
            RestClient.Builder builder,
            ObjectMapper objectMapper,
            List<OutilAssistant> outils,
            @Value("${rh.assistant.openai.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${rh.assistant.openai.api-key:}") String apiKey,
            @Value("${rh.assistant.openai.model:gpt-4o-mini}") String model) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Le fournisseur OpenAI compatible est activé, mais OPENAI_API_KEY n'est pas configurée");
        }
        this.client = builder.baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.objectMapper = objectMapper;
        this.outils = outils;
        this.model = model;
    }

    @Override
    public ResultatChat repondre(String message, List<String> outilsAutorises) {
        Map<String, OutilAssistant> outilsParNom = new LinkedHashMap<>();
        outils.stream().filter(outil -> outilsAutorises.contains(outil.nom()))
                .forEach(outil -> outilsParNom.put(outil.nom(), outil));
        List<Map<String, Object>> messages = List.of(
                Map.of("role", "system", "content",
                        "Tu es l'assistant RH. Réponds dans la langue de l'utilisateur. "
                                + "N'invente aucune donnée RH. Pour consulter une donnée, utilise uniquement "
                                + "un outil autorisé. Ne prétends jamais avoir soumis une demande."),
                Map.of("role", "user", "content", message));
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", model);
        request.put("messages", messages);
        request.put("temperature", 0.2);
        if (!outilsParNom.isEmpty()) {
            request.put("tools", schemas(outilsParNom.values()));
            request.put("tool_choice", "auto");
        }

        JsonNode response;
        try {
            response = client.post().uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException e) {
            throw new RegleMetierException(
                    "Le service IA est indisponible. Réessayez plus tard ou repassez en mode démo.");
        }
        JsonNode messageNode = response == null ? null
                : response.path("choices").path(0).path("message");
        if (messageNode == null || messageNode.isMissingNode()) {
            throw new RegleMetierException("Le service IA a renvoyé une réponse invalide");
        }
        JsonNode toolCall = messageNode.path("tool_calls").path(0);
        if (toolCall.isObject()) {
            String nomOutil = toolCall.path("function").path("name").asText("");
            if (!outilsParNom.containsKey(nomOutil)) {
                return new ResultatChat("L'outil demandé n'est pas disponible pour votre rôle.", nomOutil);
            }
            String argumentsJson = toolCall.path("function").path("arguments").asText("{}");
            try {
                Map<String, Object> arguments = objectMapper.readValue(argumentsJson,
                        objectMapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class));
                return new ResultatChat(texte(messageNode.path("content")), nomOutil, arguments);
            } catch (JacksonException e) {
                throw new RegleMetierException("Le service IA a renvoyé des arguments d'outil invalides");
            }
        }
        String texte = texte(messageNode.path("content"));
        if (texte.isBlank()) {
            throw new RegleMetierException("Le service IA a renvoyé une réponse vide");
        }
        return new ResultatChat(texte, null);
    }

    private List<Map<String, Object>> schemas(Iterable<OutilAssistant> outilsAutorises) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (OutilAssistant outil : outilsAutorises) {
            try {
                Map<String, Object> fonction = new LinkedHashMap<>();
                fonction.put("name", outil.nom());
                fonction.put("description", outil.description());
                fonction.put("parameters", objectMapper.readTree(outil.schemaParametresJson()));
                result.add(Map.of("type", "function", "function", fonction));
            } catch (JacksonException e) {
                throw new IllegalStateException("Schéma d'outil assistant invalide : " + outil.nom(), e);
            }
        }
        return result;
    }

    private String texte(JsonNode contenu) {
        if (contenu == null || contenu.isNull() || contenu.isMissingNode()) {
            return "";
        }
        return contenu.isTextual() ? contenu.asText() : contenu.toString();
    }
}
