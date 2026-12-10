package mg.itu.rh.dashboard.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.dashboard.service.DashboardService;
import mg.itu.rh.dashboard.service.AchatVenteStockKpiService;
import mg.itu.rh.dashboard.dto.DashboardMetrics;
import mg.itu.rh.dashboard.dto.AchatVenteStockKpi;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService service;
    private final AchatVenteStockKpiService achatVenteStockService;
    private final AccessGuard guard;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        guard.requireRole("RH", "DIRECTION", "ADMIN", "ACHAT", "FINANCE");
        
        // KPI RH existants
        var dashboardRh = service.calculer();
        model.addAttribute("dashboardRh", dashboardRh);
        model.addAttribute("totalDemandesEnAttente",
                dashboardRh.demandesEnAttenteParEtape().values().stream().mapToLong(Long::longValue).sum());
        
        // KPI Achat-Vente-Stock
        var dashboardAchatVenteStock = achatVenteStockService.calculerKpi();
        model.addAttribute("dashboardAchatVenteStock", dashboardAchatVenteStock);
        
        return "dashboard";
    }
}
