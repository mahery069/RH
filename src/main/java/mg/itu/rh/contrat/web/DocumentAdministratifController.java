package mg.itu.rh.contrat.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.service.DocumentAdministratifService;
import mg.itu.rh.dossier.model.HabilitationDossier;
import mg.itu.rh.dossier.port.DossierAccessPort;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

@Controller
@RequiredArgsConstructor
public class DocumentAdministratifController {

    private final DocumentAdministratifService service;
    private final DocumentService fichierService;
    private final DossierAccessPort dossierAccess;

    @GetMapping("/documents-admin/types")
    public String types(Model model) {
        model.addAttribute("types", service.types());
        return "documents-admin/types";
    }

    @PostMapping("/documents-admin/types")
    public String creerType(@RequestParam String code, @RequestParam String libelle,
                            @RequestParam(defaultValue = "false") boolean obligatoire,
                            @RequestParam(required = false) Integer dureeValiditeMois,
                            @RequestParam(defaultValue = "false") boolean confidentiel,
                            RedirectAttributes ra) {
        try {
            service.creerType(code, libelle, obligatoire, dureeValiditeMois, confidentiel);
            ra.addFlashAttribute("succes", "Type de document créé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/documents-admin/types";
    }

    @PostMapping("/documents-admin/types/{id}")
    public String modifierType(@PathVariable Long id, @RequestParam String libelle,
                               @RequestParam(defaultValue = "false") boolean obligatoire,
                               @RequestParam(required = false) Integer dureeValiditeMois,
                               @RequestParam(defaultValue = "false") boolean confidentiel,
                               RedirectAttributes ra) {
        try {
            service.modifierType(id, libelle, obligatoire, dureeValiditeMois, confidentiel);
            ra.addFlashAttribute("succes", "Type de document mis à jour");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/documents-admin/types";
    }

    @GetMapping("/employes/{id}/documents")
    public String documentsEmploye(@PathVariable Long id, Model model) {
        model.addAttribute("employeId", id);
        model.addAttribute("documents", service.documentsEmploye(id));
        model.addAttribute("types", service.types().stream()
                .filter(type -> dossierAccess.peutModifier(id, type.getConfidentiel()
                        ? HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS
                        : HabilitationDossier.Rubrique.DOCUMENTS))
                .toList());
        return "documents-admin/employe";
    }

    @PostMapping("/employes/{id}/documents")
    public String deposerDocument(@PathVariable Long id, @RequestParam Long typeId,
                                  @RequestParam MultipartFile fichier,
                                  @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateEmission,
                                  RedirectAttributes ra) {
        try {
            service.deposer(id, typeId, fichier, dateEmission);
            ra.addFlashAttribute("succes", "Document transmis pour vérification RH");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/employes/" + id + "/documents";
    }

    @GetMapping("/employes/{id}/documents/{documentId}/telecharger")
    public ResponseEntity<Resource> telecharger(@PathVariable Long id, @PathVariable Long documentId) {
        Document document = service.telecharger(id, documentId);
        Resource ressource = fichierService.ressource(document);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(document.getNomFichier(), StandardCharsets.UTF_8)
                                .build().toString())
                .body(ressource);
    }

    @GetMapping("/documents-admin/a-valider")
    public String aValider(Model model) {
        model.addAttribute("documents", service.documentsEnAttente());
        return "documents-admin/a-valider";
    }

    @PostMapping("/documents-admin/{id}/decision")
    public String decider(@PathVariable Long id, @RequestParam boolean accepter,
                          @RequestParam(required = false) String commentaire,
                          @RequestParam Long employeId, RedirectAttributes ra) {
        try {
            service.valider(id, accepter, commentaire);
            ra.addFlashAttribute("succes", accepter ? "Document validé" : "Document refusé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/employes/" + employeId + "/documents";
    }

    @GetMapping("/documents-admin/a-renouveler")
    public String aRenouveler(Model model) {
        model.addAttribute("documents", service.aRenouveler());
        return "documents-admin/a-renouveler";
    }
}
