package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.DemandeAchat;
import mg.itu.rh.achat.model.LigneDemandeAchat;
import mg.itu.rh.achat.model.StatutDemandeAchat;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import mg.itu.rh.achat.repository.LigneDemandeAchatRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DemandeAchatService {

    private final DemandeAchatRepository repository;
    private final LigneDemandeAchatRepository ligneRepository;
    private final SequenceNumerotationService sequenceService;

    @Transactional
    public DemandeAchat creerDemande(DemandeAchat demande, List<LigneDemandeAchat> lignes) {
        // Générer la référence de demande
        String reference = sequenceService.genererNumero("DA");
        demande.setReference(reference);
        
        // Initialiser le statut
        demande.setStatut(StatutDemandeAchat.BROUILLON);
        
        // Sauvegarder la demande
        DemandeAchat savedDemande = repository.save(demande);
        
        // Sauvegarder les lignes
        for (LigneDemandeAchat ligne : lignes) {
            ligne.setDemandeAchat(savedDemande);
            ligneRepository.save(ligne);
            savedDemande.addLigne(ligne);
        }
        
        return repository.save(savedDemande);
    }

    @Transactional
    public DemandeAchat soumettrePourValidation(Long id) {
        DemandeAchat demande = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));
        
        if (demande.getStatut() != StatutDemandeAchat.BROUILLON) {
            throw new IllegalStateException("Seule une demande en brouillon peut être soumise");
        }
        
        demande.setStatut(StatutDemandeAchat.SOUMISE);
        demande.setDateSoumission(LocalDate.now());
        
        return repository.save(demande);
    }

    @Transactional
    public DemandeAchat validerEtape(Long id, StatutDemandeAchat nouveauStatut) {
        DemandeAchat demande = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));
        
        StatutDemandeAchat statutActuel = demande.getStatut();
        
        // Vérifier la transition valide
        if (!transitionValide(statutActuel, nouveauStatut)) {
            throw new IllegalStateException("Transition de statut non valide : " + statutActuel + " -> " + nouveauStatut);
        }
        
        demande.setStatut(nouveauStatut);
        
        // Si validation finale, enregistrer la date
        if (nouveauStatut == StatutDemandeAchat.VALIDEE_DG) {
            demande.setDateValidationFinale(LocalDate.now());
        }
        
        return repository.save(demande);
    }

    @Transactional
    public DemandeAchat rejeter(Long id) {
        DemandeAchat demande = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));
        
        if (demande.getStatut() == StatutDemandeAchat.BROUILLON || 
            demande.getStatut() == StatutDemandeAchat.REJETEE ||
            demande.getStatut() == StatutDemandeAchat.ANNULEE ||
            demande.getStatut() == StatutDemandeAchat.CONVERTIE_EN_BC) {
            throw new IllegalStateException("Cette demande ne peut pas être rejetée");
        }
        
        demande.setStatut(StatutDemandeAchat.REJETEE);
        
        return repository.save(demande);
    }

    @Transactional
    public DemandeAchat annuler(Long id) {
        DemandeAchat demande = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));
        
        demande.setStatut(StatutDemandeAchat.ANNULEE);
        
        return repository.save(demande);
    }

    @Transactional
    public DemandeAchat convertirEnBC(Long id) {
        DemandeAchat demande = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));
        
        if (demande.getStatut() != StatutDemandeAchat.VALIDEE_DG) {
            throw new IllegalStateException("Seule une demande validée par la DG peut être convertie en BC");
        }
        
        demande.setStatut(StatutDemandeAchat.CONVERTIE_EN_BC);
        
        return repository.save(demande);
    }

    public DemandeAchat findById(Long id) {
        return repository.findById(id).orElse(null);
    }

    public List<DemandeAchat> findAll() {
        return repository.findAll();
    }

    public List<DemandeAchat> findByStatut(StatutDemandeAchat statut) {
        return repository.findByStatut(statut);
    }

    public List<DemandeAchat> findByDemandeur(Employe demandeur) {
        return repository.findByDemandeur(demandeur);
    }

    private boolean transitionValide(StatutDemandeAchat actuel, StatutDemandeAchat nouveau) {
        return switch (actuel) {
            case BROUILLON -> nouveau == StatutDemandeAchat.SOUMISE;
            case SOUMISE -> nouveau == StatutDemandeAchat.VALIDEE_CHEF || nouveau == StatutDemandeAchat.REJETEE;
            case VALIDEE_CHEF -> nouveau == StatutDemandeAchat.VALIDEE_ACHAT || nouveau == StatutDemandeAchat.REJETEE;
            case VALIDEE_ACHAT -> nouveau == StatutDemandeAchat.VALIDEE_FINANCE || nouveau == StatutDemandeAchat.REJETEE;
            case VALIDEE_FINANCE -> nouveau == StatutDemandeAchat.VALIDEE_DG || nouveau == StatutDemandeAchat.REJETEE;
            case VALIDEE_DG -> nouveau == StatutDemandeAchat.CONVERTIE_EN_BC;
            default -> false;
        };
    }
}
