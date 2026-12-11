package mg.itu.rh.fournisseur.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.fournisseur.dto.OffreProforma;
import mg.itu.rh.fournisseur.dto.Proposition;
import mg.itu.rh.fournisseur.model.*;
import mg.itu.rh.fournisseur.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PropositionService {

    private final ConsultationRepository consultationRepo;
    private final ProformaRepository proformaRepo;
    private final MoteurPropositionService moteur;
    private final CriterePrioriteService criteres;

    @Transactional(readOnly = true)
    public List<OffreProforma> offres(Long idConsultation) {
        return proformaRepo.findByConsultationId(idConsultation).stream()
                .filter(p -> p.getStatut() != StatutProforma.ECARTEE && !p.estExpire())
                .map(p -> {
                    Fournisseur f = p.getFournisseur();
                    BigDecimal qualite = f.getNoteQualite() == null ? null : BigDecimal.valueOf(f.getNoteQualite());
                    return new OffreProforma(p.getId(), f.getId(), f.getRaisonSociale(), p.getMontantHt(),
                            p.getDelaiLivraisonJ(), p.getDelaiPaiementJ(), qualite);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public Proposition proposer(Long idConsultation) {
        Consultation c = consultationRepo.findById(idConsultation)
                .orElseThrow(() -> new RegleMetierException("Consultation introuvable."));
        if (c.getStatut() == StatutConsultation.ANNULEE) {
            throw new RegleMetierException("La consultation est annulée.");
        }
        boolean exception = c.getMotifExceptionFournisseurUnique() != null;
        // Poids enregistrés via critere_priorite s'ils existent, sinon défauts paramètres
        return criteres.poidsCourants(idConsultation)
                .map(poids -> moteur.proposer(offres(idConsultation), exception, poids))
                .orElseGet(() -> moteur.proposer(offres(idConsultation), exception));
    }
}
