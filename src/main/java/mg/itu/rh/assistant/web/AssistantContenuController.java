package mg.itu.rh.assistant.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.assistant.model.DocumentGenere;
import mg.itu.rh.assistant.service.AssistantContenuService;
import mg.itu.rh.commun.RegleMetierException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/assistant")
@RequiredArgsConstructor
public class AssistantContenuController {

    private final AssistantContenuService service;

    @GetMapping("/documents")
    public String documents(Model model) {
        model.addAttribute("documents", service.documents());
        model.addAttribute("employes", service.employesActifs());
        model.addAttribute("types", DocumentGenere.Type.values());
        return "assistant/documents";
    }

    @PostMapping("/documents")
    public String creerDocument(@RequestParam DocumentGenere.Type type,
                                @RequestParam(required = false) Long employeId,
                                RedirectAttributes ra) {
        try {
            var document = service.creerBrouillon(type, employeId);
            ra.addFlashAttribute("succes", "Brouillon créé; relisez-le avant de le valider.");
            return "redirect:/assistant/documents#document-" + document.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/assistant/documents";
        }
    }

    @PostMapping("/documents/{id}")
    public String modifierDocument(@PathVariable Long id, @RequestParam String contenu,
                                  RedirectAttributes ra) {
        try {
            service.modifierBrouillon(id, contenu);
            ra.addFlashAttribute("succes", "Brouillon mis à jour.");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/assistant/documents#document-" + id;
    }

    @PostMapping("/documents/{id}/valider")
    public String validerDocument(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.validerEtGenererPdf(id);
            ra.addFlashAttribute("succes", "PDF généré et document validé.");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/assistant/documents#document-" + id;
    }

    @GetMapping("/briefing")
    public String briefing(Model model) {
        model.addAttribute("briefing", service.briefingManagerCourant());
        return "assistant/briefing";
    }

    @PostMapping("/briefing")
    public String genererBriefing(RedirectAttributes ra) {
        try {
            service.genererBriefingManager();
            ra.addFlashAttribute("succes", "Briefing hebdomadaire prêt.");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/assistant/briefing";
    }
}
