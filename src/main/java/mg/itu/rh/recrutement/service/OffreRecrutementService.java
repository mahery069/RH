package mg.itu.rh.recrutement.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.besoin.event.DemandeLanceeEvent;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.util.EnumSet;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class OffreRecrutementService {

    private final OffreRecrutementRepository offreRepo;
    private final DemandeRecrutementRepository demandeRepo;
    private final JournalService journal;
    private final NotificationService notifications;
    private final AccessGuard guard;

    public OffreRecrutement creer(Long idDemande, String intitule, String description) {
        guard.requireRole("RH");
        DemandeRecrutement demande = demandeRepo.findById(idDemande)
                .orElseThrow(() -> new RegleMetierException("Demande introuvable : " + idDemande));

        if (demande.getStatut() != StatutDemande.LANCEE) {
            throw new RegleMetierException("Seule une demande LANCEE peut devenir une offre de recrutement");
        }
        if (offreRepo.existsByDemandeIdAndStatutIn(idDemande, EnumSet.of(StatutOffre.BROUILLON, StatutOffre.PUBLIEE))) {
            throw new RegleMetierException("Une offre active existe deja pour cette demande");
        }

        OffreRecrutement offre = new OffreRecrutement();
        offre.setDemande(demande);
        offre.setReference(genererReference());
        offre.setIntitule(intitule == null || intitule.isBlank() ? demande.getPoste().getIntitule() : intitule);
        offre.setDescription(description);
        offre.setLieu(demande.getPoste().getDepartement().getNom());
        offre.setStatut(StatutOffre.BROUILLON);
        offre = offreRepo.save(offre);

        journal.enregistrer("OFFRE", offre.getId(), "CREER", null, offre.getStatut().name(),
                "Offre " + offre.getReference() + " pour la demande " + demande.getReference());
        return offre;
    }

    private OffreRecrutement creerInterne(Long idDemande, String intitule, String description) {
        DemandeRecrutement demande = demandeRepo.findById(idDemande)
                .orElseThrow(() -> new RegleMetierException("Demande introuvable : " + idDemande));

        if (demande.getStatut() != StatutDemande.LANCEE) {
            throw new RegleMetierException("Seule une demande LANCEE peut devenir une offre de recrutement");
        }
        if (offreRepo.existsByDemandeIdAndStatutIn(idDemande, EnumSet.of(StatutOffre.BROUILLON, StatutOffre.PUBLIEE))) {
            throw new RegleMetierException("Une offre active existe deja pour cette demande");
        }

        OffreRecrutement offre = new OffreRecrutement();
        offre.setDemande(demande);
        offre.setReference(genererReference());
        offre.setIntitule(intitule == null || intitule.isBlank() ? demande.getPoste().getIntitule() : intitule);
        offre.setDescription(description);
        offre.setLieu(demande.getPoste().getDepartement().getNom());
        offre.setStatut(StatutOffre.BROUILLON);
        offre = offreRepo.save(offre);

        journal.enregistrer("OFFRE", offre.getId(), "CREER_AUTO", null, offre.getStatut().name(),
                "Offre " + offre.getReference() + " creee automatiquement pour la demande " + demande.getReference());
        return offre;
    }

    public OffreRecrutement modifier(Long idOffre, String intitule, String description, String lieu) {
        guard.requireRole("RH");
        OffreRecrutement offre = getById(idOffre);
        if (offre.getStatut() != StatutOffre.BROUILLON) {
            throw new RegleMetierException("Seule une offre en BROUILLON peut etre modifiee");
        }
        if (intitule == null || intitule.isBlank()) {
            throw new RegleMetierException("L'intitule de l'offre est obligatoire");
        }
        if (description == null || description.isBlank()) {
            throw new RegleMetierException("La description de l'offre est obligatoire");
        }
        offre.setIntitule(intitule.trim());
        offre.setDescription(description.trim());
        offre.setLieu(lieu == null || lieu.isBlank() ? offre.getLieu() : lieu.trim());
        offre = offreRepo.save(offre);
        journal.enregistrer("OFFRE", offre.getId(), "MODIFIER", offre.getStatut().name(), offre.getStatut().name(),
                offre.getReference());
        return offre;
    }

    public OffreRecrutement publier(Long idOffre) {
        return publier(idOffre, LocalDate.now(), null);
    }

    public OffreRecrutement publier(Long idOffre, LocalDate datePublication, LocalDate dateCloture) {
        guard.requireRole("RH");
        OffreRecrutement offre = getById(idOffre);
        if (offre.getDemande().getStatut() != StatutDemande.LANCEE) {
            throw new RegleMetierException("La demande associée n'est pas lancee : l'offre ne peut pas etre publiee");
        }
        if (offre.getStatut() != StatutOffre.BROUILLON) {
            throw new RegleMetierException("Seule une offre en BROUILLON peut etre publiee");
        }
        if (offre.getIntitule() == null || offre.getIntitule().isBlank()) {
            throw new RegleMetierException("L'intitule de l'offre est obligatoire avant publication");
        }
        if (offre.getDescription() == null || offre.getDescription().isBlank()) {
            throw new RegleMetierException("La description de l'offre est obligatoire avant publication");
        }

        LocalDate publication = datePublication != null ? datePublication : LocalDate.now();
        if (publication.isAfter(LocalDate.now())) {
            throw new RegleMetierException("La date de publication ne peut pas être dans le futur");
        }
        if (dateCloture != null && dateCloture.isBefore(publication)) {
            throw new RegleMetierException("La date de cloture doit être supérieure ou égale à la date de publication");
        }
        if (dateCloture != null && dateCloture.isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date de cloture ne peut pas être dans le passé");
        }

        offre.setStatut(StatutOffre.PUBLIEE);
        offre.setDatePublication(publication);
        offre.setDateCloture(dateCloture);
        offre = offreRepo.save(offre);
        journal.enregistrer("OFFRE", offre.getId(), "PUBLIER", StatutOffre.BROUILLON.name(), StatutOffre.PUBLIEE.name(),
                "Offre publiee : " + offre.getReference());
        notifications.notifierRole("RH", "Offre publiee : " + offre.getReference(), "/offres/" + offre.getId());
        return offre;
    }

    public OffreRecrutement cloturer(Long idOffre, String motif) {
        guard.requireRole("RH");
        OffreRecrutement offre = getById(idOffre);
        if (offre.getStatut() == StatutOffre.CLOTUREE || offre.getStatut() == StatutOffre.ANNULEE) {
            throw new RegleMetierException("Cette offre est deja cloturee ou annulee");
        }
        offre.setStatut(StatutOffre.CLOTUREE);
        offre.setDateCloture(LocalDate.now());
        offre.setMotifCloture(motif);
        offre = offreRepo.save(offre);
        journal.enregistrer("OFFRE", offre.getId(), "CLOTURER", null, offre.getStatut().name(), motif);
        notifications.notifierRole("RH", "Offre cloturee : " + offre.getReference() + " - " + motif, "/offres/" + offre.getId());
        return offre;
    }

    public OffreRecrutement annuler(Long idOffre, String motif) {
        guard.requireRole("RH");
        OffreRecrutement offre = getById(idOffre);
        if (offre.getStatut() == StatutOffre.CLOTUREE || offre.getStatut() == StatutOffre.ANNULEE) {
            throw new RegleMetierException("Cette offre ne peut pas etre annulee dans son etat actuel");
        }
        String motifFinal = (motif == null || motif.isBlank()) ? "Annulation manuelle" : motif.trim();
        offre.setStatut(StatutOffre.ANNULEE);
        offre.setMotifCloture(motifFinal);
        offre.setDateCloture(LocalDate.now());
        offre = offreRepo.save(offre);
        journal.enregistrer("OFFRE", offre.getId(), "ANNULER", null, offre.getStatut().name(), motifFinal);
        notifications.notifierRole("RH", "Offre annulee : " + offre.getReference() + " - " + motifFinal, "/offres/" + offre.getId());
        return offre;
    }

    public List<OffreRecrutement> listerActives() {
        return offreRepo.findByStatutIn(List.of(StatutOffre.BROUILLON, StatutOffre.PUBLIEE));
    }

    public List<OffreRecrutement> listerPubliques() {
        LocalDate today = LocalDate.now();
        return offreRepo.findByStatut(StatutOffre.PUBLIEE).stream()
                .filter(offre -> offre.getDatePublication() != null && !offre.getDatePublication().isAfter(today))
                .filter(offre -> offre.getDateCloture() == null || !offre.getDateCloture().isBefore(today))
                .toList();
    }

    @Transactional(readOnly = true)
    public OffreRecrutement getById(Long idOffre) {
        return offreRepo.findById(idOffre)
                .orElseThrow(() -> new RegleMetierException("Offre introuvable : " + idOffre));
    }

    @EventListener
    public void onDemandeLancee(DemandeLanceeEvent event) {
        if (offreRepo.existsByDemandeId(event.idDemande())) {
            return;
        }
        DemandeRecrutement demande = demandeRepo.findById(event.idDemande()).orElse(null);
        if (demande == null || demande.getStatut() != StatutDemande.LANCEE) {
            return;
        }
        creerInterne(event.idDemande(), demande.getPoste().getIntitule(), demande.getPoste().getDescription());
    }

    private String genererReference() {
        Long sequence = offreRepo.nextReferenceNumber();
        return String.format("OFF-%d-%04d", Year.now().getValue(), sequence);
    }
}
