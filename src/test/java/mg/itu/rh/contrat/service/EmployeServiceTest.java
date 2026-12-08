package mg.itu.rh.contrat.service;

import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.AffectationRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.dossier.service.HistoriqueEmployeService;
import mg.itu.rh.embauche.service.MatriculeService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.model.Role;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.RoleRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.lang.reflect.Method;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeServiceTest {

    @Test
    void creerCompteUtilisateurHacheLeMotDePasse() throws Exception {
        var employeRepo = mock(EmployeRepository.class);
        var matriculeService = mock(MatriculeService.class);
        var journal = mock(JournalService.class);
        var guard = mock(AccessGuard.class);
        var contratRepo = mock(ContratRepository.class);
        var affectationRepo = mock(AffectationRepository.class);
        var historiqueService = mock(HistoriqueEmployeService.class);
        var utilisateurRepo = mock(UtilisateurRepository.class);
        var roleRepo = mock(RoleRepository.class);
        var passwordEncoder = mock(PasswordEncoder.class);

        Role roleEmploye = new Role();
        roleEmploye.setCode("EMPLOYE");

        when(utilisateurRepo.existsByLogin("emp_123456")).thenReturn(false);
        when(roleRepo.findByCode("EMPLOYE")).thenReturn(Optional.of(roleEmploye));
        when(passwordEncoder.encode("Passw0rd!")).thenReturn("$2a$10$hashedPassword");

        var service = new EmployeService(
                employeRepo,
                matriculeService,
                journal,
                guard,
                contratRepo,
                affectationRepo,
                historiqueService,
                utilisateurRepo,
                roleRepo,
                passwordEncoder
        );

        Employe employe = new Employe();
        employe.setId(42L);
        employe.setMatricule("123456");

        Method method = EmployeService.class.getDeclaredMethod("creerCompteUtilisateur", Employe.class);
        method.setAccessible(true);
        method.invoke(service, employe);

        verify(utilisateurRepo).save(argThat((Utilisateur u) ->
                "emp_123456".equals(u.getLogin())
                        && "$2a$10$hashedPassword".equals(u.getMotDePasseHash())
                        && "EMPLOYE".equals(u.getRole().getCode())
                        && u.isActif()));
        assertThat(passwordEncoder.encode("Passw0rd!")).isEqualTo("$2a$10$hashedPassword");
    }
}
