package mg.itu.rh.fournisseur.service;

import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.repository.*;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ConsultationServiceTest {

    @Mock ConsultationRepository consultationRepo;
    @Mock ConsultationFournisseurRepository cfRepo;
    @Mock ProformaRepository proformaRepo;
    @Mock FournisseurRepository fournisseurRepo;
    @Mock DemandeAchatQueryPort daPort;
    @Mock SequenceNumerotationService numerotation;
    @Mock JournalService journal;
    @Mock UtilisateurCourant utilisateurCourant;
    @Mock EmailService email;
    @Mock JetonPortailService jetons;
    @InjectMocks ConsultationService service;

    @Test
    void daNonApprouvee_consultationRefusee() {
        when(daPort.trouverApprouvee(99L)).thenReturn(Optional.empty());
        assertThrows(RegleMetierException.class,
                () -> service.lancer(99L, List.of(1L, 2L, 3L), LocalDate.now().plusDays(5)));
    }

    @Test
    void fournisseurInactif_refuse() {
        Fournisseur f = new Fournisseur("MIN-01", "Minoterie A");
        f.setEstActif(false);
        when(daPort.trouverApprouvee(1L)).thenReturn(Optional.of(
                new DemandeAchatQueryPort.DaApprouvee(1L, "DA-1", 1L, List.of())));
        when(fournisseurRepo.findById(1L)).thenReturn(Optional.of(f));
        assertThrows(RegleMetierException.class,
                () -> service.lancer(1L, List.of(1L), LocalDate.now().plusDays(5)));
    }
}
