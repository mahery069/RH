package mg.itu.rh.finance.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.finance.model.Encaissement;
import mg.itu.rh.finance.service.EncaissementService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/encaissements")
@RequiredArgsConstructor
public class EncaissementController {

    private final EncaissementService service;

    @GetMapping
    public String liste(Model model) {
        List<Encaissement> encaissements = service.lister();
        model.addAttribute("encaissements", encaissements);
        return "encaissements/liste";
    }
}
