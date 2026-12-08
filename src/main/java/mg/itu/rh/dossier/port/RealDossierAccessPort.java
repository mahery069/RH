package mg.itu.rh.dossier.port;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.dossier.model.HabilitationDossier;
import mg.itu.rh.dossier.model.HabilitationDossier.NiveauAcces;
import mg.itu.rh.dossier.repository.HabilitationDossierRepository;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RealDossierAccessPort implements DossierAccessPort {

    private final UtilisateurCourant utilisateurCourant;
    private final HabilitationDossierRepository habilitationRepo;
    private final UtilisateurRepository utilisateurRepo;
    private final EmployeRepository employeRepo;

    @Override
    public boolean peutVoir(Long idEmploye, HabilitationDossier.Rubrique rubrique) {
        if (!dansLePerimetre(idEmploye)) {
            return false;
        }
        NiveauAcces niveau = niveauPourRole(utilisateurCourant.getRole(), rubrique);
        return niveau == NiveauAcces.LECTURE || niveau == NiveauAcces.ECRITURE;
    }

    @Override
    public boolean peutModifier(Long idEmploye, HabilitationDossier.Rubrique rubrique) {
        String role = utilisateurCourant.getRole();
        if ("ADMIN".equals(role) || !dansLePerimetre(idEmploye)) {
            return false;
        }
        if ("EMPLOYE".equals(role)) {
            if (rubrique == HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS) {
                return niveauPourRole(role, HabilitationDossier.Rubrique.DOCUMENTS)
                        == NiveauAcces.ECRITURE;
            }
            if (rubrique != HabilitationDossier.Rubrique.COORDONNEES
                    && rubrique != HabilitationDossier.Rubrique.DOCUMENTS) {
                return false;
            }
        }
        return niveauPourRole(role, rubrique) == NiveauAcces.ECRITURE;
    }

    @Override
    public List<Long> idEmployesVisibles() {
        String role = utilisateurCourant.getRole();
        if ("EMPLOYE".equals(role)) {
            return employeIdCourant().map(List::of).orElse(List.of());
        }
        if ("MANAGER".equals(role)) {
            return employeIdCourant()
                    .map(employeRepo::findByManagerEmployeId)
                    .orElse(List.of())
                    .stream()
                    .map(Employe::getId)
                    .toList();
        }
        if ("RH".equals(role) || "FINANCE".equals(role) || "DIRECTION".equals(role)) {
            return employeRepo.findAll().stream().map(Employe::getId).toList();
        }
        return List.of();
    }

    @Override
    public String niveauAcces(Long idEmploye, HabilitationDossier.Rubrique rubrique) {
        if (!dansLePerimetre(idEmploye)) {
            return NiveauAcces.AUCUN.name();
        }
        return niveauPourRole(utilisateurCourant.getRole(), rubrique).name();
    }

    private boolean dansLePerimetre(Long idEmploye) {
        if (idEmploye == null) {
            return false;
        }
        String role = utilisateurCourant.getRole();
        if ("EMPLOYE".equals(role)) {
            return employeIdCourant().filter(idEmploye::equals).isPresent();
        }
        if ("MANAGER".equals(role)) {
            return employeIdCourant()
                    .map(managerId -> employeRepo.findById(idEmploye)
                            .map(employe -> managerId.equals(employe.getManagerEmployeId()))
                            .orElse(false))
                    .orElse(false);
        }
        return ("RH".equals(role) || "FINANCE".equals(role) || "DIRECTION".equals(role))
                && employeRepo.existsById(idEmploye);
    }

    private Optional<Long> employeIdCourant() {
        return utilisateurRepo.findById(utilisateurCourant.getId())
                .map(Utilisateur::getIdEmploye);
    }

    private NiveauAcces niveauPourRole(String role, HabilitationDossier.Rubrique rubrique) {
        return habilitationRepo.findByRoleAndRubrique(role, rubrique.name())
                .map(HabilitationDossier::getNiveau)
                .orElse(NiveauAcces.AUCUN);
    }
}
