package mg.itu.rh.finance.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.finance.dto.TresoreriePrevisionnelleDto;
import mg.itu.rh.finance.service.TresorerieService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Controller("financeTresorerieController")
@RequestMapping("/tresorerie")
@RequiredArgsConstructor
public class TresorerieController {

    private final TresorerieService tresorerieService;

    @GetMapping
    public String index(@RequestParam(required = false) Integer horizon, Model model) {
        List<TresoreriePrevisionnelleDto> prevision = tresorerieService.calculerPrevision(horizon != null ? horizon : 60);
        Optional<BigDecimal> soldeActuel = tresorerieService.getSoldeActuel();

        model.addAttribute("prevision", prevision);
        model.addAttribute("soldeActuel", soldeActuel.orElse(BigDecimal.ZERO));
        model.addAttribute("horizon", horizon != null ? horizon : 60);

        return "tresorerie/index";
    }
}
