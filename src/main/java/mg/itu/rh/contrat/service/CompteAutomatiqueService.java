package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.event.ContratSigneEvent;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.socle.model.Role;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.RoleRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompteAutomatiqueService {

    private final UtilisateurRepository utilisateurRepo;
    private final RoleRepository roleRepo;
    private final EmployeRepository employeRepo;
    private final PasswordEncoder passwordEncoder;

    @EventListener
    @Transactional
    public void onContratSigne(ContratSigneEvent event) {
        Employe employe = employeRepo.findById(event.idEmploye())
                .orElseThrow(() -> new RegleMetierException("Employé introuvable"));

        // Vérifier si un compte existe déjà pour cet employé
        if (utilisateurRepo.findByIdEmploye(employe.getId()).isPresent()) {
            return;
        }

        // Créer le compte utilisateur EMPLOYE
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setLogin(employe.getEmail() != null ? employe.getEmail() : generateLogin(employe));
        utilisateur.setMotDePasseHash(passwordEncoder.encode(generateTempPassword()));
        utilisateur.setRole(roleRepo.findByCode("EMPLOYE")
                .orElseThrow(() -> new RegleMetierException("Role EMPLOYE introuvable")));
        utilisateur.setActif(true);
        utilisateur.setIdEmploye(employe.getId());

        utilisateurRepo.save(utilisateur);
    }

    private String generateLogin(Employe employe) {
        String base = (employe.getPrenom() + "." + employe.getNom()).toLowerCase().replaceAll(" ", ".");
        String login = base;
        int counter = 1;
        while (utilisateurRepo.findByLogin(login).isPresent()) {
            login = base + counter++;
        }
        return login;
    }

    private String generateTempPassword() {
        return UUID.randomUUID().toString().substring(0, 12);
    }
}
