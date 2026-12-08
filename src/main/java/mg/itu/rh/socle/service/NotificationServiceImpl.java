package mg.itu.rh.socle.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Notification;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.NotificationRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/** Implementation reelle de NotificationService. Remplace StubNotificationService. */
@Service
@RequiredArgsConstructor
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private static final int LONGUEUR_MAX = 500;

    private final NotificationRepository repo;
    private final UtilisateurRepository utilisateurRepo;
    private final UtilisateurCourant courant;

    @Override
    public void notifier(Long idDestinataire, String message, String lien) {
        if (idDestinataire == null || message == null || message.isBlank()) {
            return;
        }
        repo.save(creer(idDestinataire, message, lien));
    }

    /** Une notification par utilisateur actif ayant ce role. */
    @Override
    public void notifierRole(String role, String message, String lien) {
        if (message == null || message.isBlank()) {
            return;
        }
        for (Utilisateur u : utilisateurRepo.findByRoleCodeAndActifTrue(role)) {
            repo.save(creer(u.getId(), message, lien));
        }
    }

    @Transactional(readOnly = true)
    public Page<Notification> mesNotifications(Pageable pageable) {
        return repo.findByIdDestinataireOrderByLueAscDateCreationDesc(courant.getId(), pageable);
    }

    @Transactional(readOnly = true)
    public long compterNonLues() {
        Long id = courant.getId();
        return id == null ? 0 : repo.countByIdDestinataireAndLueFalse(id);
    }

    /** Un utilisateur ne peut marquer que ses propres notifications. */
    public void marquerLue(Long idNotification) {
        repo.findByIdAndIdDestinataire(idNotification, courant.getId()).ifPresent(n -> n.setLue(true));
    }

    public void toutMarquerLu() {
        repo.marquerToutesLues(courant.getId());
    }

    private Notification creer(Long idDestinataire, String message, String lien) {
        Notification n = new Notification();
        n.setIdDestinataire(idDestinataire);
        n.setMessage(message.length() > LONGUEUR_MAX ? message.substring(0, LONGUEUR_MAX) : message);
        n.setLien(lien);
        n.setLue(false);
        n.setDateCreation(LocalDateTime.now());
        return n;
    }
}