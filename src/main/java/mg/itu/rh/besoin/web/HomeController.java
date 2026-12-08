package mg.itu.rh.besoin.web;

import mg.itu.rh.commun.AccessGuard;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final AccessGuard guard;

    public HomeController(AccessGuard guard) {
        this.guard = guard;
    }

    @GetMapping("/")
    public String accueil(@AuthenticationPrincipal Object principal) {
        if (guard.hasRole("EMPLOYE")) {
            return "redirect:/mon-dossier";
        }
        if (guard.hasRole("RH")) {
            return "redirect:/employes";
        }
        return "redirect:/demandes";
    }
}
