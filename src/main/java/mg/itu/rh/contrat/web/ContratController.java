package mg.itu.rh.contrat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.service.PosteService;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.dto.ContratForm;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.StatutContrat;
import mg.itu.rh.contrat.service.ContratPdfService;
import mg.itu.rh.contrat.service.ContratService;
import mg.itu.rh.contrat.service.EmployeService;
import mg.itu.rh.contrat.service.TypeContratService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/contrats")
@RequiredArgsConstructor
public class ContratController {

    private final ContratService service;
    private final ContratPdfService pdfService;
    private final EmployeService employeService;
    private final TypeContratService typeContratService;
    private final PosteService posteService;

    @GetMapping
    public String liste(Model model) {
        List<Contrat> contrats = service.listerTous();
        model.addAttribute("contrats", contrats.stream().map(service::vue).toList());
        model.addAttribute("statuts", StatutContrat.values());
        return "contrats/liste";
    }

    @GetMapping("/new")
    public String nouveau(Model model) {
        model.addAttribute("form", new ContratForm());
        model.addAttribute("employes", employeService.listerActifs());
        model.addAttribute("typesContrat", typeContratService.listerTous());
        model.addAttribute("postes", posteService.listerActifs());
        return "contrats/form";
    }

    @PostMapping
    public String creer(@ModelAttribute ContratForm form, RedirectAttributes ra) {
        try {
            Contrat contrat = service.creer(form);
            ra.addFlashAttribute("succes", "Contrat créé : " + contrat.getNumero());
            return "redirect:/contrats/" + contrat.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/contrats/new";
        }
    }

    @GetMapping("/{id}/edit")
    public String editer(@PathVariable Long id, Model model) {
        Contrat c = service.getById(id);
        if (c.getStatut() != StatutContrat.CREE) {
            return "redirect:/contrats/" + id;
        }
        ContratForm form = new ContratForm();
        form.setEmployeId(c.getEmploye().getId());
        form.setTypeContratId(c.getTypeContrat().getId());
        form.setDateDebut(c.getDateDebut());
        form.setDateFin(c.getDateFin());
        form.setSalaireBase(c.getSalaireBase());
        model.addAttribute("id", id);
        model.addAttribute("form", form);
        model.addAttribute("employes", employeService.listerActifs());
        model.addAttribute("typesContrat", typeContratService.listerTous());
        model.addAttribute("postes", posteService.listerActifs());
        return "contrats/form";
    }

    @PostMapping("/{id}")
    public String modifier(@PathVariable Long id, @ModelAttribute ContratForm form, RedirectAttributes ra) {
        try {
            Contrat contrat = service.modifier(id, form);
            ra.addFlashAttribute("succes", "Contrat modifié : " + contrat.getNumero());
            return "redirect:/contrats/" + id;
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/contrats/" + id;
        }
    }

    @PostMapping("/{id}/renouveler")
    public String renouveler(@PathVariable Long id, @ModelAttribute ContratForm form, RedirectAttributes ra) {
        try {
            Contrat contrat = service.renouveler(id, form);
            ra.addFlashAttribute("succes", "Contrat renouvelé : " + contrat.getNumero());
            return "redirect:/contrats/" + contrat.getId();
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
            return "redirect:/contrats/" + id;
        }
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, Model model) {
        Contrat c = service.getById(id);
        model.addAttribute("vue", service.vue(c));
        model.addAttribute("peutRenouveler", service.peutRenouveler(c));
        model.addAttribute("typesContrat", typeContratService.listerTous());
        model.addAttribute("statuts", StatutContrat.values());
        return "contrats/fiche";
    }

    @PostMapping("/{id}/valider")
    public String valider(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.valider(id);
            ra.addFlashAttribute("succes", "Contrat valide");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/contrats/" + id;
    }

    @PostMapping("/{id}/signer")
    public String signer(@PathVariable Long id, @RequestParam LocalDate dateSignature, RedirectAttributes ra) {
        try {
            service.signer(id, dateSignature);
            ra.addFlashAttribute("succes", "Contrat signe");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/contrats/" + id;
    }

    @PostMapping("/{id}/terminer")
    public String terminer(@PathVariable Long id, @RequestParam String motif, RedirectAttributes ra) {
        try {
            service.terminer(id, motif);
            ra.addFlashAttribute("succes", "Contrat termine");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/contrats/" + id;
    }

    @PostMapping("/{id}/rompre")
    public String rompre(@PathVariable Long id, @RequestParam String motif, RedirectAttributes ra) {
        try {
            service.rompre(id, motif);
            ra.addFlashAttribute("succes", "Contrat rompu");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/contrats/" + id;
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> telechargerPdf(@PathVariable Long id) throws IOException {
        Contrat contrat = service.getById(id);
        byte[] pdf = pdfService.genererPdf(contrat);
        
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "contrat-" + contrat.getNumero() + ".pdf");
        headers.setContentLength(pdf.length);
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(pdf);
    }

}
