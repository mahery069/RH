package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.service.EmailApprovalV2Service;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/achats/v2/email")
public class EmailApprovalV2Controller {

    private final EmailApprovalV2Service emailApprovalService;

    @GetMapping("/approuver")
    public String approuver(@RequestParam String token, @RequestParam(required = false) String motif) {
        String resultat = emailApprovalService.traiterApprobation(token, true, motif);
        return "redirect:/achats/demandes-achat-v2?message=" + resultat;
    }

    @GetMapping("/rejeter")
    public String rejeter(@RequestParam String token, @RequestParam(required = false) String motif) {
        String resultat = emailApprovalService.traiterApprobation(token, false, motif);
        return "redirect:/achats/demandes-achat-v2?message=" + resultat;
    }
}
