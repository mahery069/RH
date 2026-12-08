package mg.itu.rh.dossier.port;

import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.repository.EmployeRepository;
import mg.itu.rh.dossier.model.HabilitationDossier;
import mg.itu.rh.dossier.repository.HabilitationDossierRepository;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class RealDossierAccessPortTest {

    @Test
    void managerNePeutVoirQueLesEmployesDeSonEquipe() {
        var current = mock(UtilisateurCourant.class);
        var users = mock(UtilisateurRepository.class);
        var employees = mock(EmployeRepository.class);
        var permissions = mock(HabilitationDossierRepository.class);
        when(current.getId()).thenReturn(3L);
        when(current.getRole()).thenReturn("MANAGER");
        when(users.findById(3L)).thenReturn(Optional.of(utilisateur(9L)));
        when(permissions.findByRoleAndRubrique("MANAGER", "IDENTITE"))
                .thenReturn(Optional.of(habilitation(HabilitationDossier.NiveauAcces.LECTURE)));
        var teamMember = employe(20L, 9L);
        var otherEmployee = employe(21L, 10L);
        when(employees.findById(20L)).thenReturn(Optional.of(teamMember));
        when(employees.findById(21L)).thenReturn(Optional.of(otherEmployee));

        var access = new RealDossierAccessPort(current, permissions, users, employees);

        assertThat(access.peutVoir(20L, HabilitationDossier.Rubrique.IDENTITE)).isTrue();
        assertThat(access.peutVoir(21L, HabilitationDossier.Rubrique.IDENTITE)).isFalse();
        assertThat(access.niveauAcces(21L, HabilitationDossier.Rubrique.IDENTITE)).isEqualTo("AUCUN");
    }

    @Test
    void adminNePeutPasAccederAuxDossiersMetier() {
        var current = mock(UtilisateurCourant.class);
        when(current.getRole()).thenReturn("ADMIN");
        var access = new RealDossierAccessPort(current, mock(HabilitationDossierRepository.class),
                mock(UtilisateurRepository.class), mock(EmployeRepository.class));

        assertThat(access.idEmployesVisibles()).isEmpty();
        assertThat(access.peutVoir(10L, HabilitationDossier.Rubrique.IDENTITE)).isFalse();
        assertThat(access.peutModifier(10L, HabilitationDossier.Rubrique.IDENTITE)).isFalse();
    }

    @Test
    void employePeutModifierSesCoordonneesEtTransmettreSesDocumentsSansLireLesDocumentsConfidentiels() {
        var current = mock(UtilisateurCourant.class);
        var users = mock(UtilisateurRepository.class);
        var permissions = mock(HabilitationDossierRepository.class);
        when(current.getId()).thenReturn(4L);
        when(current.getRole()).thenReturn("EMPLOYE");
        when(users.findById(4L)).thenReturn(Optional.of(utilisateur(11L)));
        when(permissions.findByRoleAndRubrique("EMPLOYE", "COORDONNEES"))
                .thenReturn(Optional.of(habilitation(HabilitationDossier.NiveauAcces.ECRITURE)));
        when(permissions.findByRoleAndRubrique("EMPLOYE", "IDENTITE"))
                .thenReturn(Optional.of(habilitation(HabilitationDossier.NiveauAcces.LECTURE)));
        when(permissions.findByRoleAndRubrique("EMPLOYE", "DOCUMENTS"))
                .thenReturn(Optional.of(habilitation(HabilitationDossier.NiveauAcces.ECRITURE)));
        when(permissions.findByRoleAndRubrique("EMPLOYE", "DOCUMENTS_CONFIDENTIELS"))
                .thenReturn(Optional.of(habilitation(HabilitationDossier.NiveauAcces.AUCUN)));
        var access = new RealDossierAccessPort(current, permissions, users, mock(EmployeRepository.class));

        assertThat(access.idEmployesVisibles()).containsExactly(11L);
        assertThat(access.peutModifier(11L, HabilitationDossier.Rubrique.COORDONNEES)).isTrue();
        assertThat(access.peutModifier(11L, HabilitationDossier.Rubrique.IDENTITE)).isFalse();
        assertThat(access.peutModifier(11L, HabilitationDossier.Rubrique.DOCUMENTS)).isTrue();
        assertThat(access.peutModifier(11L, HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS)).isTrue();
        assertThat(access.peutVoir(11L, HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS)).isFalse();
        assertThat(access.peutVoir(12L, HabilitationDossier.Rubrique.IDENTITE)).isFalse();
    }

    @Test
    void managerVoitSeulementLesIdsDeSonEquipe() {
        var current = mock(UtilisateurCourant.class);
        var users = mock(UtilisateurRepository.class);
        var employees = mock(EmployeRepository.class);
        when(current.getId()).thenReturn(3L);
        when(current.getRole()).thenReturn("MANAGER");
        when(users.findById(3L)).thenReturn(Optional.of(utilisateur(9L)));
        when(employees.findByManagerEmployeId(9L)).thenReturn(List.of(employe(20L, 9L)));
        var access = new RealDossierAccessPort(current, mock(HabilitationDossierRepository.class),
                users, employees);

        assertThat(access.idEmployesVisibles()).containsExactly(20L);
    }

    private Utilisateur utilisateur(Long employeId) {
        var utilisateur = new Utilisateur();
        utilisateur.setIdEmploye(employeId);
        return utilisateur;
    }

    private Employe employe(Long id, Long managerId) {
        var employe = new Employe();
        employe.setId(id);
        employe.setManagerEmployeId(managerId);
        return employe;
    }

    private HabilitationDossier habilitation(HabilitationDossier.NiveauAcces niveau) {
        var habilitation = new HabilitationDossier();
        habilitation.setNiveau(niveau);
        return habilitation;
    }
}
