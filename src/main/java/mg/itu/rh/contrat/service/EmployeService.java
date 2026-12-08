package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.dto.EmployeForm;
import mg.itu.rh.contrat.dto.HistoriqueEmploye;
import mg.itu.rh.contrat.model.Affectation;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutEmploye;
import mg.itu.rh.contrat.repository.AffectationRepository;
import mg.itu.rh.contrat.repository.ContratRepository;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.dossier.service.HistoriqueEmployeService;
import mg.itu.rh.embauche.service.MatriculeService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.model.Role;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.RoleRepository;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service("contratEmployeService")
@RequiredArgsConstructor
@Transactional
public class EmployeService {

    private static final String MOT_DE_PASSE_PAR_DEFAUT = "Passw0rd!";

    private final EmployeRepository repo;
    private final MatriculeService matriculeService;
    private final JournalService journal;
    private final AccessGuard guard;
    private final ContratRepository contratRepo;
    private final AffectationRepository affectationRepo;
    private final HistoriqueEmployeService historiqueEmployeService;
    private final UtilisateurRepository utilisateurRepo;
    private final RoleRepository roleRepo;
    private final PasswordEncoder passwordEncoder;

    public Employe creer(EmployeForm f) {
        guard.requireRole("RH", "ADMIN");
        return creerInterne(f);
    }

    public Employe creerDepuisRecrutement(EmployeForm f) {
        return creerInterne(f);
    }

    private Employe creerInterne(EmployeForm f) {
        
        if (f.getMatricule() == null || f.getMatricule().isBlank()) {
            f.setMatricule(genererMatricule());
        }
        
        if (repo.existsByMatricule(f.getMatricule())) {
            throw new RegleMetierException("Ce matricule existe déjà : " + f.getMatricule());
        }
        
        Employe employe = new Employe();
        employe.setMatricule(f.getMatricule().trim());
        employe.setNom(f.getNom().trim());
        employe.setPrenom(f.getPrenom().trim());
        employe.setDateNaissance(f.getDateNaissance());
        employe.setEmail(f.getEmail());
        employe.setTelephone(f.getTelephone());
        employe.setAdresse(f.getAdresse());
        employe.setDateEmbauche(f.getDateEmbauche() != null ? f.getDateEmbauche() : LocalDate.now());
        employe.setStatut(StatutEmploye.ACTIF);
        
        employe = repo.save(employe);
        historiqueEmployeService.initialiserStatut(employe, employe.getDateEmbauche());
        journal.enregistrer("EMPLOYE", employe.getId(), "CREER", null, employe.getStatut().name(), employe.getMatricule());
        
        // Créer automatiquement un compte utilisateur pour l'employé
        creerCompteUtilisateur(employe);
        
        return employe;
    }
    
    private void creerCompteUtilisateur(Employe employe) {
        // Générer un login simple basé sur le matricule
        String login = "emp_" + employe.getMatricule().toLowerCase().replace("-", "_");
        
        // Vérifier si le login existe déjà
        if (utilisateurRepo.existsByLogin(login)) {
            login = login + "_" + employe.getId();
        }
        
        String motDePasseHache = passwordEncoder.encode(MOT_DE_PASSE_PAR_DEFAUT);
        
        // Récupérer le rôle EMPLOYE
        Role roleEmploye = roleRepo.findByCode("EMPLOYE")
                .orElseThrow(() -> new RegleMetierException("Rôle EMPLOYE introuvable"));
        
        // Créer l'utilisateur
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setLogin(login);
        utilisateur.setMotDePasseHash(motDePasseHache);
        utilisateur.setRole(roleEmploye);
        utilisateur.setActif(true);
        utilisateur.setIdEmploye(employe.getId());
        utilisateur.setCreatedAt(java.time.LocalDateTime.now());
        utilisateur.setUpdatedAt(java.time.LocalDateTime.now());
        
        utilisateurRepo.save(utilisateur);
        journal.enregistrer("UTILISATEUR", utilisateur.getId(), "CREER", null, login, "Compte auto pour " + employe.getMatricule());
    }

    public Employe modifier(Long id, EmployeForm f) {
        guard.requireRole("RH", "ADMIN");
        Employe employe = getById(id);

        if (f.getMatricule() != null && !f.getMatricule().isBlank()) {
            throw new RegleMetierException("Le matricule ne peut pas être modifié");
        }

        if (f.getNom() != null) {
            employe.setNom(f.getNom().trim());
        }
        if (f.getPrenom() != null) {
            employe.setPrenom(f.getPrenom().trim());
        }
        employe.setDateNaissance(f.getDateNaissance());
        employe.setEmail(f.getEmail());
        employe.setTelephone(f.getTelephone());
        employe.setAdresse(f.getAdresse());
        
        employe = repo.save(employe);
        journal.enregistrer("EMPLOYE", id, "MODIFIER", null, null, employe.getMatricule());
        return employe;
    }

    public Employe changerStatut(Long id, StatutEmploye nouveau) {
        guard.requireRole("RH", "ADMIN");
        Employe employe = getById(id);
        StatutEmploye ancien = employe.getStatut();
        
        if (ancien == nouveau) {
            return employe;
        }
        
        employe.setStatut(nouveau);
        employe = repo.save(employe);
        historiqueEmployeService.enregistrerStatut(employe, nouveau, LocalDate.now());
        journal.enregistrer("EMPLOYE", id, "CHANGER_STATUT", ancien.name(), nouveau.name(), employe.getMatricule());
        return employe;
    }

    @Transactional(readOnly = true)
    public Employe getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Employé introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public Employe getByMatricule(String matricule) {
        return repo.findByMatricule(matricule)
                .orElseThrow(() -> new RegleMetierException("Employé introuvable avec matricule : " + matricule));
    }

    @Transactional(readOnly = true)
    public List<Employe> listerActifs() {
        return repo.findByStatut(StatutEmploye.ACTIF);
    }

    @Transactional(readOnly = true)
    public List<Employe> listerTous() {
        return repo.findAll();
    }

    private String genererMatricule() {
        return matriculeService.generer();
    }

    @Transactional(readOnly = true)
    public HistoriqueEmploye getHistorique(Long employeId) {
        Employe employe = getById(employeId);
        
        List<Contrat> contrats = contratRepo.findByEmployeIdOrderByDateDebut(employeId);
        List<Affectation> affectations = affectationRepo.findByEmployeIdOrderByDateDebut(employeId);
        
        List<HistoriqueEmploye.EvenementHistorique> evenements = new java.util.ArrayList<>();
        
        for (Contrat c : contrats) {
            String details = String.format("Contrat %s (%s) - Salaire: %s Ar",
                c.getNumero(),
                c.getTypeContrat().getLibelle(),
                c.getSalaireBase() != null ? c.getSalaireBase() : "N/A");
            evenements.add(new HistoriqueEmploye.EvenementHistorique(
                "CONTRAT",
                "Contrat " + c.getTypeContrat().getLibelle(),
                c.getDateDebut(),
                c.getDateFin(),
                details
            ));
        }
        
        for (Affectation a : affectations) {
            String details = String.format("Poste: %s - Contrat: %s",
                a.getPoste().getIntitule(),
                a.getContrat().getNumero());
            evenements.add(new HistoriqueEmploye.EvenementHistorique(
                "AFFECTATION",
                "Affectation au poste " + a.getPoste().getIntitule(),
                a.getDateDebut(),
                a.getDateFin(),
                details
            ));
        }
        
        evenements.sort((e1, e2) -> e1.dateDebut().compareTo(e2.dateDebut()));
        
        return new HistoriqueEmploye(
            employe.getId(),
            employe.getMatricule(),
            employe.getNom(),
            employe.getPrenom(),
            evenements
        );
    }
}
