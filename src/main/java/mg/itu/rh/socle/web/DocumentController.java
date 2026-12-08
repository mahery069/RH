package mg.itu.rh.socle.web;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    /** Appele depuis un formulaire d'un autre module (enctype multipart) ; retour = page a reafficher. */
    @PostMapping
    public String deposer(@RequestParam MultipartFile fichier,
                          @RequestParam TypeDocument type,
                          @RequestParam String entiteType,
                          @RequestParam Long entiteId,
                          @RequestParam(defaultValue = "/") String retour,
                          RedirectAttributes ra) {
        try {
            service.deposer(fichier, type, entiteType, entiteId);
            ra.addFlashAttribute("succes", "Document depose");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        boolean retourSur = retour.startsWith("/") && !retour.startsWith("//");
        return "redirect:" + (retourSur ? retour : "/");
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> telecharger(@PathVariable Long id) {
        Document d = service.getAutorise(id);
        Resource ressource = service.ressource(d);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(d.getNomFichier(), StandardCharsets.UTF_8).build().toString())
                .body(ressource);
    }
}