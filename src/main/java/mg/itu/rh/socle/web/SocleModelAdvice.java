package mg.itu.rh.socle.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.service.NotificationServiceImpl;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Compteur de notifications non lues, disponible dans tous les templates (menu du haut). */
@ControllerAdvice
@RequiredArgsConstructor
public class SocleModelAdvice {

    private final NotificationServiceImpl notifications;

    @ModelAttribute("nbNotifications")
    public long nbNotifications() {
        return notifications.compterNonLues();
    }
}