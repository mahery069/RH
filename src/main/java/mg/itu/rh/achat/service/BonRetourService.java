package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.BonRetour;
import mg.itu.rh.achat.repository.BonReceptionRepository;
import mg.itu.rh.achat.repository.BonRetourRepository;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BonRetourService {

    private final BonRetourRepository repository;
    private final BonReceptionRepository brRepo;
    private final SequenceNumerotationService sequenceService;

    @Transactional
    public BonRetour creer(Long idBR, String designation, Integer quantite, String motifRetour) {
        BonReception br = brRepo.findById(idBR)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception non trouvé"));

        if (br.getStatut() != mg.itu.rh.achat.model.StatutReception.RECEPTION_COMPLETE && 
            br.getStatut() != mg.itu.rh.achat.model.StatutReception.RECEPTION_PARTIELLE) {
            throw new IllegalStateException("Le BR doit être réceptionné pour créer un retour");
        }

        // Générer la référence du bon de retour
        String reference = sequenceService.genererNumero("RET");

        BonRetour retour = new BonRetour();
        retour.setReference(reference);
        retour.setBonReception(br);
        retour.setDesignation(designation);
        retour.setQuantite(quantite);
        retour.setMotifRetour(motifRetour);
        retour.setDateRetour(LocalDate.now());

        return repository.save(retour);
    }

    public BonRetour findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public List<BonRetour> findAll() {
        return repository.findAll();
    }

    public List<BonRetour> findByBonReception(Long idBR) {
        return repository.findByBonReceptionId(idBR);
    }

    @Transactional
    public void supprimer(Long id) {
        repository.deleteById(id);
    }
}
