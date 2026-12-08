package mg.itu.rh.assistant.service;

import mg.itu.rh.assistant.api.OutilAssistant;
import mg.itu.rh.commun.RegleMetierException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenAiCompatibleLlmClientTest {

    @Test
    void transmetSeulementLesOutilsAutorisesEtParseUnAppelDeFonction() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OutilAssistant outil = mock(OutilAssistant.class);
        when(outil.nom()).thenReturn("solde_conges");
        when(outil.description()).thenReturn("Consulter les soldes de congés");
        when(outil.schemaParametresJson()).thenReturn("{\"type\":\"object\",\"properties\":{}}");
        when(outil.rolesAutorises()).thenReturn(Set.of("EMPLOYE"));
        server.expect(requestTo("https://ai.example.test/v1/chat/completions"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-secret"))
                .andExpect(content().json("""
                        {"model":"test-model","messages":[
                          {"role":"system","content":"Tu es l'assistant RH. Réponds dans la langue de l'utilisateur. N'invente aucune donnée RH. Pour consulter une donnée, utilise uniquement un outil autorisé. Ne prétends jamais avoir soumis une demande."},
                          {"role":"user","content":"Quel est mon solde ?"}
                        ],"temperature":0.2,"tools":[{"type":"function","function":{
                          "name":"solde_conges","description":"Consulter les soldes de congés",
                          "parameters":{"type":"object","properties":{}}
                        }}],"tool_choice":"auto"}
                        """))
                .andRespond(withSuccess("""
                        {"choices":[{"message":{"content":"Je consulte votre solde.",
                          "tool_calls":[{"function":{"name":"solde_conges","arguments":"{\\"type\\":\\"annuel\\"}"}}]}}]}
                        """, MediaType.APPLICATION_JSON));
        OpenAiCompatibleLlmClient client = new OpenAiCompatibleLlmClient(builder,
                new ObjectMapper(), List.of(outil), "https://ai.example.test/v1",
                "test-secret", "test-model");

        var result = client.repondre("Quel est mon solde ?", List.of("solde_conges"));

        assertThat(result.outil()).isEqualTo("solde_conges");
        assertThat(result.arguments()).containsEntry("type", "annuel");
        server.verify();
    }

    @Test
    void refuseDeDemarrerSansCleApiLorsDuModeOpenAi() {
        assertThatThrownBy(() -> new OpenAiCompatibleLlmClient(RestClient.builder(),
                new ObjectMapper(), List.of(), "https://ai.example.test/v1", " ", "test-model"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("OPENAI_API_KEY");
    }

    @Test
    void remonteUneErreurExpliciteLorsqueLeServiceDistantEchoue() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://ai.example.test/v1/chat/completions"))
                .andRespond(withServerError());
        var client = new OpenAiCompatibleLlmClient(builder, new ObjectMapper(), List.of(),
                "https://ai.example.test/v1", "test-secret", "test-model");

        assertThatThrownBy(() -> client.repondre("Bonjour", List.of()))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("service IA est indisponible");
        server.verify();
    }
}
