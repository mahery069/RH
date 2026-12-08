package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.dto.AffectationForm;
import mg.itu.rh.contrat.model.Affectation;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.AffectationRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.besoin.model.Poste;
import mg.itu.rh.besoin.repository.PosteRepository;
import mg.itu.rh.socle.JournalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AffectationService {

    private final AffectationRepository repo;
    private final PosteRepository posteRepo;
    private final ContratRepository contratRepo;
    private final EmployeService employeService;
    private final JournalService journal;
    private final AccessGuard guard;

    public Affectation creer(AffectationForm f) {
        guard.requireRole("RH", "ADMIN");
        return creerDepuisEmbauche(f.getEmployeId(), f.getPosteId(), f.getContratId(), f.getDateDebut());
    }

    public Affectation creerDepuisEmbauche(Long employeId, Long posteId, Long contratId, LocalDate dateDebut) {
        Employe employe = employeService.getById(employeId);
        Poste poste = posteRepo.findById(posteId)
                .orElseThrow(() -> new RegleMetierException("Poste introuvable"));
        Contrat contrat = contratRepo.findById(contratId)
                .orElseThrow(() -> new RegleMetierException("Contrat introuvable : " + contratId));

        if (!contrat.getEmploye().getId().equals(employe.getId())) {
            throw new RegleMetierException("Le contrat doit appartenir à l'employé affecté");
        }

        validerPeriodeContrat(contrat, dateDebut, contrat.getDateFin());
        validerEffectifPoste(poste.getId(), dateDebut, contrat.getDateFin());
        validerPasDoubleAffectation(employe.getId(), poste.getId(), dateDebut, contrat.getDateFin());

        Affectation affectation = new Affectation();
        affectation.setEmploye(employe);
        affectation.setPoste(poste);
        affectation.setContrat(contrat);
        affectation.setDateDebut(dateDebut);
        affectation.setDateFin(contrat.getDateFin());

        affectation = repo.save(affectation);
        journal.enregistrer("AFFECTATION", affectation.getId(), "CREER", null, null,
                employe.getMatricule() + " -> " + poste.getIntitule());
        return affectation;
    }

    public Affectation modifier(Long id, AffectationForm f) {
        guard.requireRole("RH", "ADMIN");
        Affectation affectation = getById(id);
        
        if (f.getDateFin() != null && f.getDateFin().isBefore(affectation.getDateDebut())) {
            throw new RegleMetierException("La date de fin ne peut pas être avant la date de début");
        }
        
        affectation.setDateFin(f.getDateFin());
        affectation = repo.save(affectation);
        journal.enregistrer("AFFECTATION", id, "MODIFIER", null, null, 
                affectation.getEmploye().getMatricule() + " -> " + affectation.getPoste().getIntitule());
        return affectation;
    }

    public void supprimer(Long id) {
        guard.requireRole("RH", "ADMIN");
        Affectation affectation = getById(id);
        repo.delete(affectation);
        journal.enregistrer("AFFECTATION", id, "SUPPRIMER", null, null, 
                affectation.getEmploye().getMatricule() + " -> " + affectation.getPoste().getIntitule());
    }

    @Transactional(readOnly = true)
    public Affectation getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Affectation introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Affectation> listerParEmploye(Long employeId) {
        return repo.findByEmployeIdOrderByDateDebutDesc(employeId);
    }

    @Transactional(readOnly = true)
    public List<Affectation> listerParPoste(Long posteId) {
        return repo.findByPosteIdOrderByDateDebutDesc(posteId);
    }

    @Transactional(readOnly = true)
    public long compterAffectationsActivesPourPoste(Long posteId) {
        return repo.countAffectationsActivesPourPoste(posteId, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public List<Affectation> listerTous() {
        return repo.findAll();
    }

    private void validerPeriodeContrat(Contrat contrat, LocalDate debut, LocalDate fin) {
        if (debut == null) {
            throw new RegleMetierException("La date de début de l'affectation est obligatoire");
        }
        
        if (debut.isBefore(contrat.getDateDebut())) {
            throw new RegleMetierException("L'affectation ne peut pas commencer avant le contrat");
        }
        
        LocalDate finContrat = contrat.getDateFin() != null ? contrat.getDateFin() : LocalDate.MAX;
        if (fin != null && fin.isAfter(finContrat)) {
            throw new RegleMetierException("L'affectation ne peut pas finir après le contrat");
        }
    }

    private void validerEffectifPoste(Long posteId, LocalDate debut, LocalDate fin) {
        long effectifActuel = repo.countAffectationsActivesPourPoste(posteId, debut);
        Poste poste = posteRepo.findById(posteId)
                .orElseThrow(() -> new RegleMetierException("Poste introuvable"));

        if (effectifActuel >= poste.getEffectifAutorise()) {
            throw new RegleMetierException("Le poste a atteint son effectif autorisé (" + poste.getEffectifAutorise() + ")");
        }
    }

    private void validerPasDoubleAffectation(Long employeId, Long posteId, LocalDate debut, LocalDate fin) {
        List<Affectation> affectationsExistantes = repo.findAffectationsActivesPourEmploye(employeId, debut);

        for (Affectation a : affectationsExistantes) {
            if (a.getPoste().getId().equals(posteId)) {
                LocalDate finExistante = a.getDateFin() != null ? a.getDateFin() : LocalDate.MAX;
                LocalDate finNouvelle = fin != null ? fin : LocalDate.MAX;

                if (debut.isBefore(finExistante) && finNouvelle.isAfter(a.getDateDebut())) {
                    throw new RegleMetierException("L'employé a déjà une affectation active sur ce poste");
                }
            }
        }
    }

    public Affectation promouvoir(Long affectationId, Long nouveauPosteId, LocalDate dateFinAncienne, LocalDate dateDebutNouvelle) {
        guard.requireRole("RH", "ADMIN");
        
        Affectation ancienneAffectation = getById(affectationId);
        
        // Clôturer l'ancienne affectation
        ancienneAffectation.setDateFin(dateFinAncienne);
        repo.save(ancienneAffectation);
        journal.enregistrer("AFFECTATION", affectationId, "CLOTURER", null, "Promotion interne", 
            ancienneAffectation.getEmploye().getMatricule());
        
        // Créer la nouvelle affectation
        Poste nouveauPoste = posteRepo.findById(nouveauPosteId)
                .orElseThrow(() -> new RegleMetierException("Nouveau poste introuvable"));
        
        AffectationForm nouvelleForm = new AffectationForm();
        nouvelleForm.setEmployeId(ancienneAffectation.getEmploye().getId());
        nouvelleForm.setPosteId(nouveauPosteId);
        nouvelleForm.setContratId(ancienneAffectation.getContrat().getId());
        nouvelleForm.setDateDebut(dateDebutNouvelle);
        nouvelleForm.setDateFin(null);
        
        Affectation nouvelleAffectation = creer(nouvelleForm);
        journal.enregistrer("AFFECTATION", nouvelleAffectation.getId(), "CREER", 
            "Promotion interne", "Nouveau poste: " + nouveauPoste.getIntitule(), 
            ancienneAffectation.getEmploye().getMatricule());
        
        return nouvelleAffectation;
    }
}
