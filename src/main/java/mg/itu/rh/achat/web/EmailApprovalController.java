package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.service.EmailApprovalService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/achats/email")
public class EmailApprovalController {

    private final EmailApprovalService emailApprovalService;

    @GetMapping("/approuver")
    public String approuver(@RequestParam String token, @RequestParam(required = false) String motif) {
        String resultat = emailApprovalService.traiterApprobation(token, true, motif);
        return "redirect:/achats/demandes-achat?message=" + resultat;
    }

    @GetMapping("/rejeter")
    public String rejeter(@RequestParam String token, @RequestParam(required = false) String motif) {
        String resultat = emailApprovalService.traiterApprobation(token, false, motif);
        return "redirect:/achats/demandes-achat?message=" + resultat;
    }
}
