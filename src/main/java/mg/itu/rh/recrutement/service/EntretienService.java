package mg.itu.rh.recrutement.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.recrutement.model.Candidature;
import mg.itu.rh.recrutement.model.Entretien;
import mg.itu.rh.recrutement.model.StatutCandidature;
import mg.itu.rh.recrutement.model.StatutEntretien;
import mg.itu.rh.recrutement.repository.CandidatureRepository;
import mg.itu.rh.recrutement.repository.EntretienRepository;
import mg.itu.rh.socle.JournalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Transactional
public class EntretienService {

    private final CandidatureRepository candidatureRepo;
    private final EntretienRepository entretienRepo;
    private final AccessGuard accessGuard;
    private final JournalService journal;

    public Entretien planifier(Long idCandidature, LocalDate dateEntretien, String lieu) {
        accessGuard.requireRole("RH", "ADMIN");
        if (idCandidature == null) {
            throw new RegleMetierException("La candidature est obligatoire");
        }
        if (dateEntretien == null) {
            throw new RegleMetierException("La date de l'entretien est obligatoire");
        }
        if (dateEntretien.isBefore(LocalDate.now())) {
            throw new RegleMetierException("La date de l'entretien ne peut pas être dans le passé");
        }
        if (lieu == null || lieu.isBlank()) {
            throw new RegleMetierException("Le lieu de l'entretien est obligatoire");
        }

        Candidature candidature = candidatureRepo.findById(idCandidature)
                .orElseThrow(() -> new RegleMetierException("Candidature introuvable : " + idCandidature));

        if (candidature.getStatut() == StatutCandidature.CLOTUREE
                || candidature.getStatut() == StatutCandidature.REFUSEE
                || candidature.getStatut() == StatutCandidature.ECARTEE
                || candidature.getStatut() == StatutCandidature.ACCEPTEE
                || candidature.getStatut() == StatutCandidature.RETENUE
                || candidature.getStatut() == StatutCandidature.PROPOSITION_ENVOYEE) {
            throw new RegleMetierException("Une candidature avec décision finale ne peut plus être programmée");
        }

        Entretien entretien = new Entretien();
        entretien.setCandidature(candidature);
        entretien.setDateEntretien(dateEntretien);
        entretien.setLieu(lieu.trim());
        entretien.setStatut(StatutEntretien.PLANIFIE);
        entretien = entretienRepo.save(entretien);
        if (entretien == null) {
            entretien = new Entretien();
            entretien.setCandidature(candidature);
            entretien.setDateEntretien(dateEntretien);
            entretien.setLieu(lieu.trim());
            entretien.setStatut(StatutEntretien.PLANIFIE);
        }
        journal.enregistrer("ENTRETIEN", entretien.getId(), "PLANIFIER", null, StatutEntretien.PLANIFIE.name(),
                "Entretien planifie pour la candidature " + candidature.getId() + " le " + dateEntretien);
        return entretien;
    }

    public Entretien annuler(Long idEntretien) {
        accessGuard.requireRole("RH", "ADMIN");
        Entretien entretien = entretienRepo.findById(idEntretien)
                .orElseThrow(() -> new RegleMetierException("Entretien introuvable : " + idEntretien));
        if (entretien.getStatut() == StatutEntretien.REALISE || entretien.getStatut() == StatutEntretien.ANNULE) {
            throw new RegleMetierException("Cet entretien ne peut plus être annulé");
        }
        StatutEntretien ancien = entretien.getStatut();
        entretien.setStatut(StatutEntretien.ANNULE);
        entretien = entretienRepo.save(entretien);
        if (entretien == null) {
            entretien = new Entretien();
            entretien.setStatut(StatutEntretien.ANNULE);
        }
        journal.enregistrer("ENTRETIEN", entretien.getId(), "ANNULER", ancien.name(), StatutEntretien.ANNULE.name(),
                "Entretien annulé");
        return entretien;
    }

    public Entretien realiser(Long idEntretien) {
        accessGuard.requireRole("RH", "ADMIN");
        Entretien entretien = entretienRepo.findById(idEntretien)
                .orElseThrow(() -> new RegleMetierException("Entretien introuvable : " + idEntretien));
        if (entretien.getStatut() == StatutEntretien.ANNULE) {
            throw new RegleMetierException("Un entretien annulé ne peut plus être réalisé");
        }
        if (entretien.getStatut() == StatutEntretien.REALISE) {
            return entretien;
        }
        StatutEntretien ancien = entretien.getStatut();
        entretien.setStatut(StatutEntretien.REALISE);
        entretien = entretienRepo.save(entretien);
        if (entretien == null) {
            entretien = new Entretien();
            entretien.setStatut(StatutEntretien.REALISE);
        }
        journal.enregistrer("ENTRETIEN", entretien.getId(), "REALISER", ancien.name(), StatutEntretien.REALISE.name(),
                "Entretien réalisé");
        return entretien;
    }
}
