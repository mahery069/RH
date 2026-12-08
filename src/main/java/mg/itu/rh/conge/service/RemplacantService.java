package mg.itu.rh.conge.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.conge.model.DemandeConge;
import mg.itu.rh.conge.model.Remplacant;
import mg.itu.rh.conge.repository.RemplacantRepository;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.conge.port.AbsencePort;
import mg.itu.rh.conge.repository.DemandeCongeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class RemplacantService {

    private final RemplacantRepository remplacantRepository;
    private final EmployeRepository employeRepository;
    private final DemandeCongeRepository demandeCongeRepository;
    private final AbsencePort absencePort;

    /**
     * Vérifie si un employé est disponible pour remplacer sur une période donnée
     */
    public boolean estDisponiblePourRemplacement(Long employeId, LocalDate dateDebut, LocalDate dateFin) {
        Employe employe = employeRepository.findById(employeId)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));

        if (employe.getStatut() != StatutEmploye.ACTIF) {
            return false;
        }

        // Vérifier si l'employé est déjà en remplacement sur cette période
        List<Remplacant> remplacementsExistants = remplacantRepository
                .findRemplacementsForEmployeInPeriod(employeId, dateDebut, dateFin);
        if (!remplacementsExistants.isEmpty()) {
            return false;
        }

        // Vérifier si l'employé est absent sur cette période
        if (absencePort.estAbsentSurPeriode(employeId, dateDebut, dateFin)) {
            return false;
        }

        // Vérifier si l'employé a une demande de congé approuvée sur cette période
        List<DemandeConge> demandes = demandeCongeRepository.findByEmployeId(employeId);
        for (DemandeConge demande : demandes) {
            if (demande.getStatut() == DemandeConge.Statut.APPROUVEE) {
                if (!dateDebut.isAfter(demande.getDateFin()) && !dateFin.isBefore(demande.getDateDebut())) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Trouve les remplaçants potentiels pour une période donnée
     */
    public List<Employe> trouverRemplacantsPotentiels(LocalDate dateDebut, LocalDate dateFin) {
        return employeRepository.findByStatut(StatutEmploye.ACTIF).stream()
                .filter(employe -> estDisponiblePourRemplacement(employe.getId(), dateDebut, dateFin))
                .collect(Collectors.toList());
    }

    /**
     * Enregistre un remplaçant pour une demande de congé
     */
    public Remplacant assignerRemplacant(Long demandeId, Long remplacantId) {
        DemandeConge demande = demandeCongeRepository.findById(demandeId)
                .orElseThrow(() -> new RegleMetierException("Demande de congé introuvable"));

        Employe remplacant = employeRepository.findById(remplacantId)
                .orElseThrow(() -> new RegleMetierException("Remplaçant introuvable"));

        if (!estDisponiblePourRemplacement(remplacantId, demande.getDateDebut(), demande.getDateFin())) {
            throw new RegleMetierException("Le remplaçant n'est pas disponible sur cette période");
        }

        if (remplacant.getId().equals(demande.getEmploye().getId())) {
            throw new RegleMetierException("Un employé ne peut pas être son propre remplaçant");
        }

        Remplacant remplacantEntity = new Remplacant();
        remplacantEntity.setEmployeRemplace(demande.getEmploye());
        remplacantEntity.setEmployeRemplacant(remplacant);
        remplacantEntity.setDateDebut(demande.getDateDebut());
        remplacantEntity.setDateFin(demande.getDateFin());
        remplacantEntity.setDemandeConge(demande);
        remplacantEntity.setAccepte(true);

        demande.setRemplacant(remplacant);
        demandeCongeRepository.save(demande);

        return remplacantRepository.save(remplacantEntity);
    }

    /**
     * Vérifie si un remplaçant est disponible pour une demande de congé
     */
    public boolean verifierRemplacantDisponible(Long demandeId, Long remplacantId) {
        DemandeConge demande = demandeCongeRepository.findById(demandeId)
                .orElseThrow(() -> new RegleMetierException("Demande de congé introuvable"));

        return estDisponiblePourRemplacement(remplacantId, demande.getDateDebut(), demande.getDateFin());
    }
}
