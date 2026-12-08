package mg.itu.rh.assistant.service;

import mg.itu.rh.assistant.api.ContexteUtilisateur;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FakeLlmClientTest {

    private final FakeLlmClient client = new FakeLlmClient();

    @Test
    void choisitUnOutilSeulementParmiCeuxAutorises() {
        var result = client.repondre("Quel est mon solde de congés ?", List.of("solde_conges"));

        assertThat(result.outil()).isEqualTo("solde_conges");
    }

    @Test
    void neProposePasDeDemandeSiLeRoleNAutorisePasCetOutil() {
        var result = client.repondre("Pose-moi un congé la semaine prochaine", List.of());

        assertThat(result.outil()).isNull();
        assertThat(result.texte()).contains("mode local");
    }

    @Test
    void proposeLeFormulaireSansCreerDeDemande() {
        var result = client.repondre("Pose-moi un congé du 2026-03-12 au 2026-03-16",
                List.of("proposer_demande_conge"));

        assertThat(result.outil()).isEqualTo("proposer_demande_conge");
        assertThat(result.texte()).contains("ne crée aucune demande");
        assertThat(result.arguments()).containsEntry("debut", "2026-03-12")
                .containsEntry("fin", "2026-03-16");
    }

    @Test
    void comprendUnePeriodeDecriteEnFrancais() {
        var result = client.repondre("Pose-moi un congé du 12 au 16 mars",
                List.of("proposer_demande_conge"));

        assertThat(result.arguments().get("debut").toString()).endsWith("-03-12");
        assertThat(result.arguments().get("fin").toString()).endsWith("-03-16");
    }

    @Test
    void leLienDeDemandePreRemplitLesDatesSansSoumettreLeFormulaire() {
        var outil = new ProposerDemandeCongeOutil();

        var resultat = outil.executer(Map.of("debut", "2026-03-12", "fin", "2026-03-16"),
                new ContexteUtilisateur(1L, "EMPLOYE"));

        assertThat(resultat.get("url")).isEqualTo("/conges/demandes/new?debut=2026-03-12&fin=2026-03-16");
        assertThat(resultat.get("message")).asString().contains("Aucune demande n'a été créée");
    }
}
