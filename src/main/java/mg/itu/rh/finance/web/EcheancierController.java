package mg.itu.rh.finance.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.finance.model.Facture;
import mg.itu.rh.finance.repository.FactureRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/echeancier")
@RequiredArgsConstructor
public class EcheancierController {

    @Qualifier("factureFinanceRepository")
    private final FactureRepository factureRepo;

    @GetMapping
    public String index(Model model) {
        LocalDate fin = LocalDate.now().plusDays(7);
        List<Facture> aPayer = factureRepo.findAPayerAvant(fin);
        model.addAttribute("factures", aPayer);
        model.addAttribute("finSemaine", fin);
        return "echeancier/index";
    }
}
