package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.LigneBonReception;
import mg.itu.rh.achat.model.StatutReception;
import mg.itu.rh.achat.repository.BonReceptionRepository;
import mg.itu.rh.achat.repository.LigneBonReceptionRepository;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BonReceptionService {

    private final BonReceptionRepository repository;
    private final LigneBonReceptionRepository ligneRepository;
    private final BonCommandeRepository bcRepo;
    private final SequenceNumerotationService sequenceService;

    @Transactional
    public BonReception creerDepuisBC(Long idBC, String observation) {
        BonCommande bc = bcRepo.findById(idBC)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));

        if (bc.getStatut() != mg.itu.rh.achat.model.StatutBonCommande.ACCEPTE) {
            throw new IllegalStateException("Le BC doit être accepté pour créer une réception");
        }

        // Générer la référence du BR
        String reference = sequenceService.genererNumero("BR");

        BonReception br = new BonReception();
        br.setReference(reference);
        br.setBonCommande(bc);
        br.setStatut(StatutReception.ATTENTE);
        br.setDateReception(LocalDate.now());
        br.setHeureReception(LocalDateTime.now());
        br.setObservation(observation);

        // Copier les lignes du BC vers le BR
        List<LigneBonReception> lignesBR = bc.getLignes().stream()
                .map(ligneBC -> {
                    LigneBonReception ligneBR = new LigneBonReception();
                    ligneBR.setDesignation(ligneBC.getDesignation());
                    ligneBR.setQuantiteCommandee(ligneBC.getQuantite());
                    ligneBR.setQuantiteRecue(ligneBC.getQuantiteLivree());
                    ligneBR.setQuantiteConforme(ligneBC.getQuantiteLivree());
                    ligneBR.setQuantiteDefectueuse(0);
                    ligneBR.setEstConforme(true);
                    ligneBR.setLigneBonCommande(ligneBC);
                    return ligneBR;
                })
                .collect(Collectors.toList());

        // Sauvegarder le BR
        BonReception savedBR = repository.save(br);

        // Sauvegarder les lignes
        for (LigneBonReception ligne : lignesBR) {
            ligne.setBonReception(savedBR);
            ligneRepository.save(ligne);
        }

        return savedBR;
    }

    @Transactional
    public BonReception valider(Long id) {
        BonReception br = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception non trouvé"));

        if (br.getStatut() != StatutReception.ATTENTE) {
            throw new IllegalStateException("Le BR doit être en attente pour être validé");
        }

        // Vérifier si toutes les lignes sont conformes
        boolean toutesConformes = br.getLignes().stream().allMatch(l -> l.isEstConforme());
        br.setStatut(toutesConformes ? StatutReception.RECEPTION_COMPLETE : StatutReception.RECEPTION_PARTIELLE);

        // Mettre à jour les quantités livrées dans le BC
        BonCommande bc = br.getBonCommande();
        for (LigneBonReception ligneBR : br.getLignes()) {
            if (ligneBR.getLigneBonCommande() != null) {
                ligneBR.getLigneBonCommande().setQuantiteLivree(ligneBR.getQuantiteConforme());
            }
        }
        bcRepo.save(bc);

        return repository.save(br);
    }

    @Transactional
    public BonReception rejeter(Long id) {
        BonReception br = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception non trouvé"));

        if (br.getStatut() != StatutReception.ATTENTE) {
            throw new IllegalStateException("Le BR doit être en attente pour être rejeté");
        }

        br.setStatut(StatutReception.REJETEE);

        return repository.save(br);
    }

    @Transactional
    public BonReception annuler(Long id) {
        BonReception br = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception non trouvé"));

        if (br.getStatut() == StatutReception.ANNULEE) {
            throw new IllegalStateException("Ce BR est déjà annulé");
        }

        br.setStatut(StatutReception.ANNULEE);

        return repository.save(br);
    }

    public BonReception findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public List<BonReception> findAll() {
        return repository.findAll();
    }

    public List<BonReception> findByStatut(StatutReception statut) {
        return repository.findByStatut(statut);
    }

    public List<BonReception> findByBonCommande(Long idBC) {
        return repository.findByBonCommandeId(idBC);
    }
}
