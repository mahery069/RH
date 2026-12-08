package mg.itu.rh.temps.service;

import mg.itu.rh.temps.repository.JetonQrUtiliseRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class JetonQrServiceTest {

    @Test
    void accepteUnJetonSigneEtRefuseUneSignatureModifiee() {
        JetonQrService service = new JetonQrService(mock(JetonQrUtiliseRepository.class));
        ReflectionTestUtils.setField(service, "secret", "cle-de-test-de-32-caracteres-min");
        ReflectionTestUtils.setField(service, "dureeSecondes", 45L);

        String jeton = service.generer();
        String[] segments = jeton.split("\\.");
        String premiereLettre = segments[1].substring(0, 1);
        segments[1] = (premiereLettre.equals("A") ? "B" : "A") + segments[1].substring(1);

        assertThat(service.verifierEtExtraireNonce(jeton)).isNotBlank();
        assertThatThrownBy(() -> service.verifierEtExtraireNonce(String.join(".", segments)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Jeton QR invalide ou expiré");
    }
}
