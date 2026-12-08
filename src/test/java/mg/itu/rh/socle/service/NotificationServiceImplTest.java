package mg.itu.rh.socle.service;

import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Notification;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.NotificationRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository repo;

    @Mock
    private UtilisateurRepository utilisateurRepo;

    @Mock
    private UtilisateurCourant courant;

    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NotificationServiceImpl(repo, utilisateurRepo, courant);
    }

    @Test
    void notifier_should_allow_same_message_and_link_multiple_times() {
        service.notifier(42L, "Demande renvoyée", "/demandes/7");
        service.notifier(42L, "Demande renvoyée", "/demandes/7");

        verify(repo, times(2)).save(any(Notification.class));
    }

    @Test
    void notifierRole_should_allow_same_message_and_link_multiple_times() {
        Utilisateur user = new Utilisateur();
        user.setId(12L);
        when(utilisateurRepo.findByRoleCodeAndActifTrue("RH")).thenReturn(List.of(user));

        service.notifierRole("RH", "Demande renvoyée", "/demandes/7");
        service.notifierRole("RH", "Demande renvoyée", "/demandes/7");

        verify(repo, times(2)).save(any(Notification.class));
    }
}
