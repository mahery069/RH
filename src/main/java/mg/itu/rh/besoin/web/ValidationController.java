package mg.itu.rh.besoin.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.service.ValidationQueryService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/validations")
@RequiredArgsConstructor
public class ValidationController {

    private final ValidationQueryService service;
    private final UtilisateurCourant utilisateur;

    /** Demandes qui attendent une decision du role de l'utilisateur connecte. */
    @GetMapping
    public String mesValidations(Model model) {
        model.addAttribute("attentes", service.getEnAttentePourRole(utilisateur.getRole()));
        return "validations/liste";
    }
}
