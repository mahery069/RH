package mg.itu.rh.dossier.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.dossier.model.HistoriqueManagerEmploye;
import mg.itu.rh.dossier.model.HistoriqueStatutEmploye;
import mg.itu.rh.dossier.repository.HistoriqueManagerEmployeRepository;
import mg.itu.rh.dossier.repository.HistoriqueStatutEmployeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Transactional
public class HistoriqueEmployeService {

    private final HistoriqueStatutEmployeRepository statutRepo;
    private final HistoriqueManagerEmployeRepository managerRepo;

    public void initialiserStatut(Employe employe, LocalDate dateDebut) {
        enregistrerStatut(employe, employe.getStatut(), dateDebut);
    }

    public void enregistrerStatut(Employe employe, StatutEmploye statut, LocalDate dateDebut) {
        var courant = statutRepo.findFirstByEmployeIdAndDateFinIsNullOrderByDateDebutDesc(employe.getId())
                .orElse(null);
        if (courant != null && !dateDebut.isAfter(courant.getDateDebut())) {
            courant.setDateDebut(dateDebut);
            courant.setStatut(statut);
            statutRepo.save(courant);
            return;
        }
        fermerPeriode(courant, dateDebut);
        HistoriqueStatutEmploye historique = new HistoriqueStatutEmploye();
        historique.setEmploye(employe);
        historique.setStatut(statut);
        historique.setDateDebut(dateDebut);
        statutRepo.save(historique);
    }

    public void enregistrerManager(Employe employe, Employe manager, LocalDate dateDebut) {
        var courant = managerRepo.findFirstByEmployeIdAndDateFinIsNullOrderByDateDebutDesc(employe.getId())
                .orElse(null);
        if (courant != null && !dateDebut.isAfter(courant.getDateDebut())) {
            courant.setDateDebut(dateDebut);
            courant.setManager(manager);
            managerRepo.save(courant);
            return;
        }
        fermerPeriode(courant, dateDebut);
        HistoriqueManagerEmploye historique = new HistoriqueManagerEmploye();
        historique.setEmploye(employe);
        historique.setManager(manager);
        historique.setDateDebut(dateDebut);
        managerRepo.save(historique);
    }

    private void fermerPeriode(HistoriqueStatutEmploye historique, LocalDate prochaineDate) {
        if (historique != null) {
            historique.setDateFin(prochaineDate.minusDays(1));
            statutRepo.save(historique);
        }
    }

    private void fermerPeriode(HistoriqueManagerEmploye historique, LocalDate prochaineDate) {
        if (historique != null) {
            historique.setDateFin(prochaineDate.minusDays(1));
            managerRepo.save(historique);
        }
    }
}
