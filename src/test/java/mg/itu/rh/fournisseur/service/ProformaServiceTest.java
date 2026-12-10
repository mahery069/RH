package mg.itu.rh.fournisseur.service;

import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.fournisseur.dto.ProformaSaisieDto;
import mg.itu.rh.fournisseur.dto.ProformaSaisieDto.LigneSaisie;
import mg.itu.rh.fournisseur.model.*;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort.*;
import mg.itu.rh.fournisseur.repository.*;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.service.DocumentService;
import org.junit.jupiter.api.BeforeEach;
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
class ProformaServiceTest {

    @Mock ConsultationRepository consultationRepo;
    @Mock ConsultationFournisseurRepository cfRepo;
    @Mock ProformaRepository proformaRepo;
    @Mock DemandeAchatQueryPort daPort;
    @Mock ParametreService parametres;
    @Mock JournalService journal;
    @Mock DocumentService documentService;
    @InjectMocks ProformaService service;

    private ConsultationFournisseur cf;

    @BeforeEach
    void init() {
        Consultation c = new Consultation();
        c.setId(1L);
        c.setIdDa(10L);
        c.setStatut(StatutConsultation.OUVERTE);
        Fournisseur f = new Fournisseur("MIN-01", "Minoterie A");
        f.setId(5L);
        cf = new ConsultationFournisseur();
        cf.setConsultation(c);
        cf.setFournisseur(f);

        when(consultationRepo.findById(1L)).thenReturn(Optional.of(c));
        when(cfRepo.findByConsultationIdAndFournisseurId(1L, 5L)).thenReturn(Optional.of(cf));
        when(proformaRepo.existsByConsultationIdAndFournisseurId(1L, 5L)).thenReturn(false);
        when(daPort.trouverApprouvee(10L)).thenReturn(Optional.of(new DaApprouvee(10L, "DA-X", 1L, List.of(
                new LigneDa(100L, 1L, "Farine", BigDecimal.valueOf(3)),
                new LigneDa(101L, 2L, "Sucre", BigDecimal.TEN)))));
        when(parametres.getDecimal("TVA_TAUX_DEFAUT")).thenReturn(Optional.of(BigDecimal.valueOf(20)));
        when(proformaRepo.save(any(Proforma.class))).thenAnswer(i -> i.getArgument(0));
    }

    private ProformaSaisieDto dto(LocalDate validite, Long idLigne) {
        return new ProformaSaisieDto("REF-F1", LocalDate.now(), validite, 3, 30, null, List.of(
                new LigneSaisie(idLigne, 1L, BigDecimal.valueOf(3), BigDecimal.valueOf(20000), null, null),
                new LigneSaisie(101L, 2L, BigDecimal.TEN, BigDecimal.valueOf(5000), null, null)));
    }

    @Test
    void saisieValide_calculeLeMontantHt_etLaDateDeLivraison() {
        Proforma p = service.enregistrer(1L, 5L, dto(LocalDate.now().plusDays(10), 100L));
        assertEquals(0, p.getMontantHt().compareTo(BigDecimal.valueOf(110000)));
        assertEquals(LocalDate.now().plusDays(3), p.getDateLivraisonPrevue());
        assertEquals(StatutProforma.RECUE, p.getStatut());
        assertEquals(0, p.getLignes().get(0).getTauxTva().compareTo(BigDecimal.valueOf(20)));
        assertTrue(cf.isARepondu());
    }

    @Test
    void proformaDejaExpire_refuse() {
        assertThrows(RegleMetierException.class,
                () -> service.enregistrer(1L, 5L, dto(LocalDate.now().minusDays(1), 100L)));
    }

    @Test
    void ligneHorsDa_refusee() {
        assertThrows(RegleMetierException.class,
                () -> service.enregistrer(1L, 5L, dto(LocalDate.now().plusDays(10), 999L)));
    }

    @Test
    void fournisseurNonConsulte_refuse() {
        when(cfRepo.findByConsultationIdAndFournisseurId(1L, 5L)).thenReturn(Optional.empty());
        assertThrows(RegleMetierException.class,
                () -> service.enregistrer(1L, 5L, dto(LocalDate.now().plusDays(10), 100L)));
    }
}
