package mg.itu.rh.achat.service;

import jakarta.persistence.EntityManager;
import mg.itu.rh.achat.model.*;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import mg.itu.rh.achat.service.BonCommandeService.ModifLigne;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.repository.FournisseurArticleRepository;
import mg.itu.rh.fournisseur.repository.ProformaRepository;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BonCommandeServiceTest {

    @Mock BonCommandeRepository bcRepo;
    @Mock DemandeAchatRepository daRepo;
    @Mock FournisseurRepository fournisseurRepo;
    @Mock ProformaRepository proformaRepo;
    @Mock FournisseurArticleRepository fournisseurArticleRepo;
    @Mock DemandeAchatQueryPort daPort;
    @Mock EntityManager em;
    @Mock SequenceNumerotationService numerotation;
    @Mock JournalService journal;
    @Mock NotificationService notifications;
    @Mock UtilisateurCourant user;
    @Mock BonCommandePdfService pdfService;
    @Mock EmailService emailService;
    @InjectMocks BonCommandeService service;

    private BonCommande bcApprouve() {
        BonCommande v1 = new BonCommande();
        v1.setId(1L);
        v1.setReference("BC-2026-0001");
        v1.setStatut(StatutBonCommande.APPROUVE);
        v1.setVersion(1);
        v1.setVersionCourante(true);
        v1.setFournisseur(new Fournisseur("MIN-01", "Minoterie A"));
        v1.setDateCommande(LocalDate.now());
        LigneBonCommande l = new LigneBonCommande("Farine T55", 100, BigDecimal.valueOf(1000));
        l.setId(11L);
        l.setBonCommande(v1);
        l.setTauxTva(BigDecimal.valueOf(20));
        v1.getLignes().add(l);
        return v1;
    }

    @Test
    void modificationDunBcApprouve_creeLaVersion2_etGardeLaV1() {
        BonCommande v1 = bcApprouve();
        when(user.getRole()).thenReturn("ACHETEUR");
        when(bcRepo.findById(1L)).thenReturn(Optional.of(v1));
        when(bcRepo.existsByIdBcOrigineAndStatut(1L, StatutBonCommande.SOUMIS)).thenReturn(false);
        when(bcRepo.save(any(BonCommande.class))).thenAnswer(i -> i.getArgument(0));

        BonCommande v2 = service.creerAvenant(1L, List.of(new ModifLigne(11L, 120, null)), "Besoin accru");

        assertEquals(2, v2.getVersion());
        assertEquals("BC-2026-0001-V2", v2.getReference());
        assertEquals(StatutBonCommande.SOUMIS, v2.getStatut());
        assertEquals(1L, v2.getIdBcOrigine());
        assertEquals(120, v2.getLignes().get(0).getQuantite());
        assertEquals(0, v2.getMontantTtc().compareTo(BigDecimal.valueOf(144000)));
        // la v1 est inchangée tant que l'avenant n'est pas approuvé
        assertEquals(StatutBonCommande.APPROUVE, v1.getStatut());
        assertTrue(v1.isVersionCourante());
        assertEquals(100, v1.getLignes().get(0).getQuantite());
    }

    @Test
    void avenantSansMotif_refuse() {
        when(user.getRole()).thenReturn("ACHETEUR");
        when(bcRepo.findById(1L)).thenReturn(Optional.of(bcApprouve()));
        assertThrows(RegleMetierException.class,
                () -> service.creerAvenant(1L, List.of(new ModifLigne(11L, 120, null)), " "));
    }

    @Test
    void avenantSurBcDejaRecu_refuse() {
        BonCommande v1 = bcApprouve();
        v1.setStatut(StatutBonCommande.PARTIELLEMENT_RECU);
        when(user.getRole()).thenReturn("ACHETEUR");
        when(bcRepo.findById(1L)).thenReturn(Optional.of(v1));
        assertThrows(RegleMetierException.class,
                () -> service.creerAvenant(1L, List.of(new ModifLigne(11L, 120, null)), "Test"));
    }
}
