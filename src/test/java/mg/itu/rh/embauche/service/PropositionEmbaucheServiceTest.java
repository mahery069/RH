package mg.itu.rh.embauche.service;

import mg.itu.rh.besoin.model.*;
import mg.itu.rh.besoin.repository.DemandeRecrutementRepository;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.dto.PropositionForm;
import mg.itu.rh.embauche.model.*;
import mg.itu.rh.embauche.port.CandidatureInfo;
import mg.itu.rh.embauche.port.RecrutementPort;
import mg.itu.rh.embauche.repository.PropositionEmbaucheRepository;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PropositionEmbaucheServiceTest {

    @Mock
    private PropositionEmbaucheRepository repo;

    @Mock
    private ConditionEmbaucheService conditions;

    @Mock
    private DemandeRecrutementRepository demandeRepo;

    @Mock
    private UtilisateurRepository utilisateurRepo;

    @Mock
    private RecrutementPort recrutement;

    @Mock
    private ParametreService parametres;

    @Mock
    private JournalService journal;

    @Mock
    private NotificationService notifications;

    @Mock
    private AccessGuard guard;

    @Mock
    private EmailService emails;

    private PropositionEmbaucheService service;

    @BeforeEach
    void setUp() {
        service = new PropositionEmbaucheService(repo, conditions, demandeRepo, utilisateurRepo, recrutement,
                parametres, journal, notifications, guard, emails);
    }

    @Test
    void rg01_refuse_une_proposition_si_la_candidature_n_est_pas_retenue() {
        CandidatureInfo candidature = new CandidatureInfo(10L, 20L, 30L, 40L,
                "Doe", "Jane", LocalDate.of(1990, 1, 1), "jane@example.com", null, null, "EN_ATTENTE");
        when(recrutement.trouverCandidature(10L)).thenReturn(Optional.of(candidature));

        PropositionForm form = new PropositionForm();
        form.setIdCandidature(10L);
        form.setSalairePropose(new BigDecimal("1500"));
        form.setHoraires("9h-17h");
        form.setLieuTravail("Antananarivo");
        form.setDateDebutPrevue(LocalDate.now().plusDays(30));
        form.setDateLimiteReponse(LocalDate.now().plusDays(15));

        RegleMetierException ex = assertThrows(RegleMetierException.class,
                () -> service.creerDepuisCandidature(form, null));

        assertTrue(ex.getMessage().contains("RETENUE"));
    }

    @Test
    void rg02_refuse_une_proposition_sans_champs_obligatoires() {
        PropositionEmbauche proposition = new PropositionEmbauche();
        proposition.setId(55L);
        proposition.setIdCandidature(11L);
        proposition.setDemande(demandeLancee());
        proposition.setSalairePropose(new BigDecimal("120000"));
        proposition.setHoraires(" ");
        proposition.setLieuTravail("Tana");
        proposition.setDateDebutPrevue(LocalDate.now().plusDays(20));
        proposition.setDateLimiteReponse(LocalDate.now().plusDays(10));
        proposition.setStatut(StatutPropositionEnum.BROUILLON);

        assertThrows(RegleMetierException.class, () -> service.controlerContenu(proposition));
    }

    @Test
    void rg03_refuse_si_le_salaire_depasse_le_budget() {
        PropositionEmbauche proposition = new PropositionEmbauche();
        proposition.setDemande(demandeLancee());
        proposition.setSalairePropose(new BigDecimal("200000"));
        proposition.setDateLimiteReponse(LocalDate.now().plusDays(5));

        RegleMetierException ex = assertThrows(RegleMetierException.class,
                () -> service.verifierBudget(proposition));

        assertTrue(ex.getMessage().contains("budget"));
    }

    @Test
    void rg04_expiere_automatiquement_une_proposition_en_retard() {
        PropositionEmbauche proposition = new PropositionEmbauche();
        proposition.setId(100L);
        proposition.setIdCandidature(77L);
        proposition.setReference("PROP-2026-0001");
        proposition.setNomCandidat("Rakoto Hery");
        proposition.setDateLimiteReponse(LocalDate.now().minusDays(1));
        proposition.setStatut(StatutPropositionEnum.ENVOYEE);

        when(repo.findByStatutAndDateLimiteReponseBefore(StatutPropositionEnum.ENVOYEE, LocalDate.now()))
                .thenReturn(List.of(proposition));

        int compte = service.expirerPropositionsEnRetard();

        assertEquals(1, compte);
        assertEquals(StatutPropositionEnum.EXPIREE, proposition.getStatut());
        verify(recrutement).marquerRefusee(eq(77L), contains("expiree"));
    }

    @Test
    void rg05_refuse_si_l_effectif_est_deja_atteint() {
        DemandeRecrutement demande = demandeLancee();
        demande.setEffectifDemande(1);

        when(repo.countByDemandeIdAndStatut(demande.getId(), StatutPropositionEnum.ACCEPTEE)).thenReturn(1L);

        RegleMetierException ex = assertThrows(RegleMetierException.class,
                () -> service.controlerEffectifRestant(demande));

        assertTrue(ex.getMessage().contains("effectif"));
    }

    @Test
    void droit_rh_obligatoire_pour_creer_une_proposition() {
        doThrow(new RegleMetierException("Action non autorisee pour le role null"))
                .when(guard).requireRole("RH");

        PropositionForm form = new PropositionForm();
        form.setIdCandidature(99L);

        assertThrows(RegleMetierException.class, () -> service.creerDepuisCandidature(form, null));
    }

    private DemandeRecrutement demandeLancee() {
        DemandeRecrutement demande = new DemandeRecrutement();
        demande.setId(41L);
        demande.setReference("D-2026-001");
        demande.setStatut(StatutDemande.LANCEE);
        demande.setEffectifDemande(2);
        demande.setBudgetPropose(new BigDecimal("150000"));
        demande.setDateSouhaitee(LocalDate.now().plusDays(30));

        Poste poste = new Poste();
        poste.setIntitule("Développeur Java");
        poste.setSalaireMax(new BigDecimal("170000"));
        poste.setDepartement(new Departement());
        poste.getDepartement().setNom("Informatique");
        demande.setPoste(poste);
        return demande;
    }
}