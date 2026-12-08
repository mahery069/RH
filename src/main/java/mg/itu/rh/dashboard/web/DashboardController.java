package mg.itu.rh.dashboard.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.dashboard.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService service;
    private final AccessGuard guard;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        guard.requireRole("RH", "DIRECTION", "ADMIN");
        var dashboard = service.calculer();
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("totalDemandesEnAttente",
                dashboard.demandesEnAttenteParEtape().values().stream().mapToLong(Long::longValue).sum());
        return "dashboard";
    }
}
