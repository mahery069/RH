package mg.itu.rh.temps.dto;

import jakarta.validation.Validation;
import mg.itu.rh.temps.model.AppareilEmploye;
import mg.itu.rh.temps.model.Pointage;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PointageMobileRequestTest {

    @Test
    void exigeLaPositionEtLaPrecisionPourUnPointageMobile() {
        var demande = new PointageMobileRequest(
                Pointage.Mode.GPS, null, null, null, null,
                "device-test", "Test", AppareilEmploye.Plateforme.ANDROID);
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            Set<String> champsInvalides = factory.getValidator().validate(demande).stream()
                    .map(violation -> violation.getPropertyPath().toString())
                    .collect(java.util.stream.Collectors.toSet());

            assertThat(champsInvalides).contains("latitude", "longitude", "precision");
        }
    }
}
