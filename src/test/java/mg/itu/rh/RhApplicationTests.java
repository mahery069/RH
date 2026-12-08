package mg.itu.rh;

import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.service.EntretienService;
import mg.itu.rh.socle.security.UtilisateurDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rh-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "rh.donnees-initiales.enabled=false"
})
class RhApplicationTests {

    @Autowired
    private CandidatureRepository candidatureRepository;

    @Autowired
    private EntretienService entretienService;

    @BeforeEach
    void setRoleRh() {
        var auth = new UsernamePasswordAuthenticationToken(
                new UtilisateurDetails(1L, "rh", "pw", "RH", true),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_RH"))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    void contextLoads() {
    }

    @Test
    void repositoryCanReadTestDatabase() {
        assertDoesNotThrow(() -> candidatureRepository.count());
    }

    @Test
    void entretienShouldRejectPastDate() {
        assertThrows(RegleMetierException.class,
                () -> entretienService.planifier(999L, LocalDate.now().minusDays(1), "Antananarivo"));
    }
}
