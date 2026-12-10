package mg.itu.rh.fournisseur.controller;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.fournisseur.dto.*;
import mg.itu.rh.fournisseur.service.MoteurPropositionService;
import mg.itu.rh.fournisseur.service.PropositionService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** WOW 2 : classement des offres en JSON, recalcule en direct par les curseurs de poids. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/consultations")
public class ClassementApiController {

    private final PropositionService propositionService;
    private final MoteurPropositionService moteur;

    @GetMapping("/{id}/classement")
    public List<ResultatOffre> classement(@PathVariable Long id,
                                          @RequestParam(required = false) Double poidsPrix,
                                          @RequestParam(required = false) Double poidsLivraison,
                                          @RequestParam(required = false) Double poidsPaiement,
                                          @RequestParam(required = false) Double poidsQualite) {
        List<OffreProforma> offres = propositionService.offres(id);
        if (poidsPrix == null && poidsLivraison == null && poidsPaiement == null && poidsQualite == null) {
            return moteur.proposer(offres).classement();
        }
        PoidsCriteres poids = new PoidsCriteres(
                poidsPrix == null ? 0.4 : poidsPrix,
                poidsLivraison == null ? 0.3 : poidsLivraison,
                poidsPaiement == null ? 0.2 : poidsPaiement,
                poidsQualite == null ? 0.1 : poidsQualite);
        return moteur.classer(offres, poids);
    }
}
