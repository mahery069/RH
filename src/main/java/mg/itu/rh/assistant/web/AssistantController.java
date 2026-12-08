package mg.itu.rh.assistant.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.assistant.service.AssistantService;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/assistant")
@RequiredArgsConstructor
public class AssistantController {
    private final AssistantService service;

    @GetMapping
    public String index(@RequestParam(required = false) Long conversationId, Model model) {
        model.addAttribute("assistant", service.chargerEcran(conversationId));
        return "assistant/index";
    }

    @PostMapping("/messages")
    public String envoyer(@RequestParam(required = false) Long conversationId,
                          @RequestParam String contenu, RedirectAttributes ra) {
        try {
            var reponse = service.envoyer(conversationId, contenu);
            if (!reponse.disponible()) {
                ra.addFlashAttribute("avertissement", "L'assistant est indisponible pour cette action.");
            }
            return "redirect:/assistant?conversationId=" + reponse.conversationId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/assistant";
        }
    }
}
