package mg.itu.rh.fournisseur.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.fournisseur.dto.PoidsCriteres;
import mg.itu.rh.fournisseur.model.*;
import mg.itu.rh.fournisseur.repository.ConsultationRepository;
import mg.itu.rh.fournisseur.repository.CriterePrioriteRepository;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Critères de priorité persistés par consultation (spec §1) :
 * le dernier poids enregistré par critère est utilisé par le moteur de proposition.
 */
@Service
@RequiredArgsConstructor
public class CriterePrioriteService {

    private final CriterePrioriteRepository repo;
    private final ConsultationRepository consultationRepo;
    private final UtilisateurCourant user;

    /** Enregistre les 4 poids (prix, livraison, paiement, qualité) pour la consultation. */
    @Transactional
    public void enregistrer(Long idConsultation, PoidsCriteres poids, DefiniPar definiPar) {
        Consultation c = consultationRepo.findById(idConsultation)
                .orElseThrow(() -> new RegleMetierException("Consultation introuvable."));
        if (c.getStatut() == StatutConsultation.ANNULEE || c.getStatut() == StatutConsultation.CLOTUREE) {
            throw new RegleMetierException("Impossible de modifier les critères d'une consultation close.");
        }
        enregistrer(c, TypeCritere.PRIX, poids.prix(), definiPar);
        enregistrer(c, TypeCritere.DELAI_LIVRAISON, poids.livraison(), definiPar);
        enregistrer(c, TypeCritere.DELAI_PAIEMENT, poids.paiement(), definiPar);
        enregistrer(c, TypeCritere.QUALITE, poids.qualite(), definiPar);
    }

    private void enregistrer(Consultation c, TypeCritere critere, double poids, DefiniPar definiPar) {
        CriterePriorite cp = new CriterePriorite();
        cp.setConsultation(c);
        cp.setCritere(critere);
        cp.setPoids(poids);
        cp.setDefiniPar(definiPar);
        cp.setIdUtilisateur(user.getId());
        repo.save(cp);
    }

    /**
     * Poids courants : dernier poids enregistré pour chacun des 4 critères notés.
     * Vide si aucun critère n'a été enregistré (le moteur utilise alors ses défauts).
     */
    @Transactional(readOnly = true)
    public Optional<PoidsCriteres> poidsCourants(Long idConsultation) {
        Map<TypeCritere, Double> derniers = new EnumMap<>(TypeCritere.class);
        List<CriterePriorite> tous = repo.findByConsultationIdOrderByIdDesc(idConsultation);
        // trié du plus récent au plus ancien : le premier vu par critère gagne
        for (CriterePriorite cp : tous) {
            derniers.putIfAbsent(cp.getCritere(), cp.getPoids());
        }
        if (!derniers.containsKey(TypeCritere.PRIX) && !derniers.containsKey(TypeCritere.DELAI_LIVRAISON)
                && !derniers.containsKey(TypeCritere.DELAI_PAIEMENT) && !derniers.containsKey(TypeCritere.QUALITE)) {
            return Optional.empty();
        }
        return Optional.of(new PoidsCriteres(
                derniers.getOrDefault(TypeCritere.PRIX, 0.0),
                derniers.getOrDefault(TypeCritere.DELAI_LIVRAISON, 0.0),
                derniers.getOrDefault(TypeCritere.DELAI_PAIEMENT, 0.0),
                derniers.getOrDefault(TypeCritere.QUALITE, 0.0)).normalise());
    }
}
