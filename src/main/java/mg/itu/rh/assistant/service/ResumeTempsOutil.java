package mg.itu.rh.assistant.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.assistant.api.ContexteUtilisateur;
import mg.itu.rh.assistant.api.OutilAssistant;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.temps.service.PointageService;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ResumeTempsOutil implements OutilAssistant {
    private final UtilisateurRepository utilisateurRepo;
    private final EmployeRepository employeRepo;
    private final PointageService pointageService;

    @Override public String nom() { return "resume_temps"; }
    @Override public String description() { return "Résumé du temps de travail du mois pour l'employé courant."; }
    @Override public String schemaParametresJson() { return "{\"type\":\"object\",\"properties\":{},\"additionalProperties\":false}"; }
    @Override public Set<String> rolesAutorises() { return Set.of("EMPLOYE"); }

    @Override
    public Map<String, Object> executer(Map<String, Object> arguments, ContexteUtilisateur contexte) {
        Utilisateur compte = utilisateurRepo.findById(contexte.utilisateurId())
                .orElseThrow(() -> new IllegalStateException("Compte utilisateur introuvable"));
        if (compte.getIdEmploye() == null) {
            throw new IllegalStateException("Aucun dossier employé associé au compte");
        }
        Employe employe = employeRepo.findById(compte.getIdEmploye())
                .orElseThrow(() -> new IllegalStateException("Dossier employé introuvable"));
        var recap = pointageService.recapitulatif(employe.getId(), YearMonth.now());
        return Map.of("mois", recap.periode().toString(),
                "heuresTravaillees", recap.heuresTravaillees(),
                "minutesRetard", recap.minutesRetard(),
                "heuresSupplementaires", recap.heuresSupplementaires());
    }
}
