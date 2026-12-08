package mg.itu.rh.embauche.port;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.model.DemandeRecrutement;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.OffreRecrutement;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutOffre;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.OffreRecrutementRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RealRecrutementPort implements RecrutementPort {

    private final CandidatureRepository candidatureRepo;
    private final OffreRecrutementRepository offreRepo;
    private final JournalService journal;
    private final NotificationService notifications;

    @Override
    public Optional<CandidatureInfo> trouverCandidature(Long idCandidature) {
        return candidatureRepo.findById(idCandidature)
                .map(this::toInfo);
    }

    @Override
    public List<CandidatureInfo> listerCandidaturesRetenues() {
        return candidatureRepo.findByStatut(StatutCandidature.RETENUE)
                .stream()
                .map(this::toInfo)
                .toList();
    }

    @Override
    @Transactional
    public Optional<CandidatureInfo> retenirSuivantEnAttente(Long idOffre) {
        Candidature candidature = candidatureRepo
                .findByOffreIdAndStatutOrderByDateCandidatureAsc(idOffre, StatutCandidature.LISTE_ATTENTE)
                .stream()
                .findFirst()
                .orElse(null);
        if (candidature == null) {
            return Optional.empty();
        }
        StatutCandidature ancien = candidature.getStatut();
        candidature.setStatut(StatutCandidature.RETENUE);
        candidatureRepo.save(candidature);
        journal.enregistrer("CANDIDATURE", candidature.getId(), "RETENIR_LISTE_ATTENTE",
                ancien.name(), candidature.getStatut().name(),
                "Candidature retenue depuis la liste d'attente de l'offre " + idOffre);
        return Optional.of(toInfo(candidature));
    }

    @Override
    @Transactional
    public void marquerPropositionEnvoyee(Long idCandidature) {
        changerStatut(idCandidature, StatutCandidature.PROPOSITION_ENVOYEE, "PROPOSITION_ENVOYEE", null);
    }

    @Override
    @Transactional
    public void marquerAcceptee(Long idCandidature) {
        changerStatut(idCandidature, StatutCandidature.ACCEPTEE, "ACCEPTEE", null);
    }

    @Override
    @Transactional
    public void marquerRefusee(Long idCandidature, String motif) {
        changerStatut(idCandidature, StatutCandidature.REFUSEE, "REFUSEE", motif);
    }

    @Override
    @Transactional
    public void cloturerOffre(Long idOffre, String motif) {
        OffreRecrutement offre = offreRepo.findById(idOffre)
                .orElseThrow(() -> new IllegalArgumentException("Offre introuvable : " + idOffre));
        StatutOffre ancienOffre = offre.getStatut();
        offre.setStatut(StatutOffre.CLOTUREE);
        offre.setDateCloture(LocalDate.now());
        offre.setMotifCloture(motif);
        offreRepo.save(offre);
        journal.enregistrer("OFFRE", offre.getId(), "CLOTURER",
                ancienOffre.name(), StatutOffre.CLOTUREE.name(), motif);

        for (Candidature candidature : candidatureRepo.findByOffreId(idOffre)) {
            if (candidature.getStatut() == StatutCandidature.ACCEPTEE
                    || candidature.getStatut() == StatutCandidature.REFUSEE
                    || candidature.getStatut() == StatutCandidature.CLOTUREE) {
                continue;
            }
            StatutCandidature ancien = candidature.getStatut();
            candidature.setStatut(StatutCandidature.CLOTUREE);
            candidature.setMotif(motif);
            candidatureRepo.save(candidature);
            journal.enregistrer("CANDIDATURE", candidature.getId(), "CLOTURER_OFFRE",
                    ancien.name(), StatutCandidature.CLOTUREE.name(), motif);
        }

        notifications.notifierRole("RH", "Offre cloturee : " + offre.getReference() + " - " + motif,
                "/offres/" + idOffre);
    }

    private void changerStatut(Long idCandidature, StatutCandidature nouveau, String action, String motif) {
        Candidature candidature = candidatureRepo.findById(idCandidature)
                .orElseThrow(() -> new IllegalArgumentException("Candidature introuvable : " + idCandidature));
        StatutCandidature ancien = candidature.getStatut();
        candidature.setStatut(nouveau);
        if (motif != null && !motif.isBlank()) {
            candidature.setMotif(motif);
        }
        candidatureRepo.save(candidature);
        journal.enregistrer("CANDIDATURE", idCandidature, action,
                ancien.name(), nouveau.name(), motif);
    }

    private CandidatureInfo toInfo(Candidature c) {
        DemandeRecrutement demande = c.getOffre() != null ? c.getOffre().getDemande() : null;
        return new CandidatureInfo(
                c.getId(),
                c.getCandidat() != null ? c.getCandidat().getId() : null,
                c.getOffre() != null ? c.getOffre().getId() : null,
                demande != null ? demande.getId() : null,
                c.getCandidat() != null ? c.getCandidat().getNom() : null,
                c.getCandidat() != null ? c.getCandidat().getPrenom() : null,
                c.getCandidat() != null ? c.getCandidat().getDateNaissance() : null,
                c.getCandidat() != null ? c.getCandidat().getEmail() : null,
                c.getCandidat() != null ? c.getCandidat().getTelephone() : null,
                c.getCandidat() != null ? c.getCandidat().getAdresse() : null,
                c.getStatut().name()
        );
    }
}
