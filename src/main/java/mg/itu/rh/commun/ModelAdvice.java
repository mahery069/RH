package mg.itu.rh.commun;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Rend le role et l'identifiant de l'utilisateur disponibles dans tous les templates. */
@ControllerAdvice
@RequiredArgsConstructor
public class ModelAdvice {

    private final UtilisateurCourant utilisateur;

    @ModelAttribute("roleCourant")
    public String roleCourant() {
        return utilisateur.getRole();
    }

    @ModelAttribute("idCourant")
    public Long idCourant() {
        return utilisateur.getId();
    }
}
