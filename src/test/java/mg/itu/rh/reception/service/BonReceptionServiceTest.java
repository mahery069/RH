package mg.itu.rh.reception.service;

import mg.itu.rh.reception.model.*;
import mg.itu.rh.reception.repository.BonLivraisonRepository;
import mg.itu.rh.reception.repository.BonLivraisonLigneRepository;
import mg.itu.rh.reception.repository.ReceptionBonReceptionRepository;
import mg.itu.rh.reception.repository.BonReceptionLigneRepository;
import mg.itu.rh.reception.repository.ReceptionBonRetourRepository;
import mg.itu.rh.reception.repository.BonRetourLigneRepository;
import mg.itu.rh.reception.repository.ReclamationRepository;
import mg.itu.rh.reception.port.BonCommandeQueryPort;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.service.DocumentService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.commun.RegleMetierException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BonReceptionServiceTest {

    @Mock BonLivraisonRepository blRepo;
    @Mock BonLivraisonLigneRepository blLigneRepo;
    @Mock ReceptionBonReceptionRepository brRepo;
    @Mock BonReceptionLigneRepository brLigneRepo;
    @Mock ReceptionBonRetourRepository retourRepo;
    @Mock BonRetourLigneRepository retourLigneRepo;
    @Mock ReclamationRepository reclamationRepo;
    @Mock JournalService journal;
    @Mock NotificationService notification;
    @Mock EmailService emailService;
    @Mock DocumentService documentService;
    @Mock BonCommandeQueryPort bonCommandeQueryPort;
    @Mock MouvementStockService mouvementStockService;
    @Mock SequenceNumerotationService sequenceService;

    BonReceptionService service;

    @BeforeEach
    void setUp() {
        service = new BonReceptionService(
                blRepo, blLigneRepo, brRepo, brLigneRepo,
                retourRepo, retourLigneRepo, reclamationRepo,
                journal, notification, documentService,
                bonCommandeQueryPort, mouvementStockService, emailService,
                sequenceService
        );
        // Config via reflection pour les @Value
        setField(service, "accepterSurplus", true);
        setField(service, "surplusMaxPct", 50);
        setField(service, "tokenSecret", "test-secret");
        setField(service, "tokenValidityHours", 48);
        setField(service, "qualitePenalite", 5);
        setField(service, "baseUrl", "http://localhost:8080");
        lenient().when(sequenceService.genererNumero("BR")).thenReturn("BR-26-000001");
    }

    // ===== TESTS CRÉATION BL =====

    @Test
    void creerBonLivraison_ok() {
        // Given
        when(blRepo.save(any())).thenAnswer(inv -> {
            BonLivraison saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(blLigneRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // When
        BonLivraison bl = service.creerBonLivraison(
                1L, 10L, "BL-FOURN-001", LocalDate.now(),
                "Jean Livreur", List.of(new BonReceptionService.BlLigneInput(1L, new BigDecimal("100"))),
                5L
        );

        // Then
        assertThat(bl.getNumeroBlFournisseur()).isEqualTo("BL-FOURN-001");
        assertThat(bl.getStatut()).isEqualTo(StatutBonLivraison.SAISI);
        verify(journal).enregistrer(eq("BON_LIVRAISON"), eq(1L), eq("CREER"), any(), eq("SAISI"), anyString());
    }

    // ===== TESTS CRÉATION BR =====

    @Test
    void creerBonReception_ok_sommeCoherente() {
        // Given
        BonLivraison bl = new BonLivraison();
        bl.setId(1L);
        bl.setIdBc(10L);
        bl.setNumeroBlFournisseur("BL-FOURN-001");
        bl.setStatut(StatutBonLivraison.SAISI);
        when(blRepo.findById(1L)).thenReturn(Optional.of(bl));
        when(blRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BonLivraisonLigne blLigne = new BonLivraisonLigne();
        blLigne.setId(1L);
        blLigne.setIdBl(1L);
        blLigne.setIdBcLigne(100L);
        blLigne.setQteLivree(new BigDecimal("100.000"));
        when(blLigneRepo.findByIdBl(1L)).thenReturn(List.of(blLigne));

        when(brRepo.save(any())).thenAnswer(inv -> {
            BonReception saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(brLigneRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // When
        BonReception br = service.creerBonReception(
                1L, 5L, 10L,
                List.of(new BonReceptionService.BrLigneInput(
                        100L, new BigDecimal("80"), new BigDecimal("10"),
                        new BigDecimal("5"), new BigDecimal("5"),
                        "Écart qualité", "LOT-001", LocalDate.now().plusMonths(6)
                )),
                10L
        );

        // Then
        assertThat(br.getStatut()).isEqualTo(StatutBonReception.BROUILLON);
        assertThat(bl.getStatut()).isEqualTo(StatutBonLivraison.BR_CREE);
        // mouvementStockService is called in validerBonReception, NOT in creerBonReception
        verify(mouvementStockService, never()).traiterReceptionComplete(anyList(), anyLong(), anyLong());
    }

    @Test
    void creerBonReception_echec_sommeIncoherente() {
        // Given
        BonLivraison bl = new BonLivraison();
        bl.setId(1L);
        bl.setIdBc(10L);
        bl.setStatut(StatutBonLivraison.SAISI);
        when(blRepo.findById(1L)).thenReturn(Optional.of(bl));
        when(brRepo.save(any())).thenAnswer(inv -> {
            BonReception saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        BonLivraisonLigne blLigne = new BonLivraisonLigne();
        blLigne.setIdBcLigne(100L);
        blLigne.setQteLivree(new BigDecimal("100.000"));
        when(blLigneRepo.findByIdBl(1L)).thenReturn(List.of(blLigne));

        // When / Then
        assertThatThrownBy(() -> service.creerBonReception(
                1L, 5L, 10L,
                List.of(new BonReceptionService.BrLigneInput(
                        100L, new BigDecimal("50"), new BigDecimal("10"),
                        new BigDecimal("5"), new BigDecimal("5"), // somme = 70 ≠ 100
                        "Écart", "LOT-001", null
                )),
                10L
        )).isInstanceOf(RegleMetierException.class)
          .hasMessageContaining("somme des quantités");
    }

    @Test
    void creerBonReception_echec_surplusDepassePourcent() {
        // Given
        BonLivraison bl = new BonLivraison();
        bl.setId(1L);
        bl.setIdBc(10L);
        bl.setStatut(StatutBonLivraison.SAISI);
        when(blRepo.findById(1L)).thenReturn(Optional.of(bl));
        when(brRepo.save(any())).thenAnswer(inv -> {
            BonReception saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        BonLivraisonLigne blLigne = new BonLivraisonLigne();
        blLigne.setIdBcLigne(100L);
        blLigne.setQteLivree(new BigDecimal("151.000")); // 100 commandé + 51 surplus (pour test surplus > 50%)
        when(blLigneRepo.findByIdBl(1L)).thenReturn(List.of(blLigne));

        // M2 dit : qteCommandee = 100
        when(bonCommandeQueryPort.getLignesWithRestantes(10L))
                .thenReturn(List.of(new mg.itu.rh.reception.model.BonCommandeLigneDto(
                        100L, 1L, "ART-1", "Article 1", "KG",
                        new BigDecimal("100.000"), BigDecimal.ZERO, new BigDecimal("100.000"), null, null
                )));

        // When / Then : surplus 51 > 50% de 100 = 50 → Exception
        assertThatThrownBy(() -> service.creerBonReception(
                1L, 5L, 10L,
                List.of(new BonReceptionService.BrLigneInput(
                        100L, new BigDecimal("100"), BigDecimal.ZERO,
                        BigDecimal.ZERO, new BigDecimal("51"), // 51 > 50% de 100
                        "Surplus", "LOT-001", null
                )),
                10L
        )).isInstanceOf(RegleMetierException.class)
          .hasMessageContaining("surplus");
    }

    @Test
    void creerBonReception_echec_refusSansMotif() {
        // Given
        BonLivraison bl = new BonLivraison();
        bl.setId(1L);
        bl.setIdBc(10L);
        bl.setStatut(StatutBonLivraison.SAISI);
        when(blRepo.findById(1L)).thenReturn(Optional.of(bl));
        when(brRepo.save(any())).thenAnswer(inv -> {
            BonReception saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        BonLivraisonLigne blLigne = new BonLivraisonLigne();
        blLigne.setIdBcLigne(100L);
        blLigne.setQteLivree(new BigDecimal("100.000"));
        when(blLigneRepo.findByIdBl(1L)).thenReturn(List.of(blLigne));

        // When / Then
        assertThatThrownBy(() -> service.creerBonReception(
                1L, 5L, 10L,
                List.of(new BonReceptionService.BrLigneInput(
                        100L, new BigDecimal("80"), new BigDecimal("20"),
                        BigDecimal.ZERO, BigDecimal.ZERO,
                        "", "LOT-001", null // motif vide
                )),
                10L
        )).isInstanceOf(RegleMetierException.class)
          .hasMessageContaining("Motif obligatoire");
    }

    // ===== TESTS VALIDATION BR =====

    @Test
    void validerBonReception_ok() {
        // Given
        BonReception br = new BonReception();
        br.setId(1L);
        br.setNumero("BR-2026-0001");
        br.setIdBl(10L);
        br.setIdBc(100L);
        br.setIdDepot(5L);
        br.setStatut(StatutBonReception.BROUILLON);
        when(brRepo.findById(1L)).thenReturn(Optional.of(br));
        when(brRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BonReceptionLigne ligne = new BonReceptionLigne();
        ligne.setIdBr(1L);
        ligne.setIdBcLigne(100L);
        ligne.setQteLivree(new BigDecimal("100"));
        ligne.setQteAcceptee(new BigDecimal("100"));
        ligne.setQteRefusee(BigDecimal.ZERO);
        ligne.setQteQuarantaine(BigDecimal.ZERO);
        ligne.setQteSurplus(BigDecimal.ZERO);
        when(brLigneRepo.findByIdBr(1L)).thenReturn(List.of(ligne));

        // Mock BR pour mouvementStockService
        when(brRepo.findById(1L)).thenReturn(Optional.of(br));

        // When
        BonReception result = service.validerBonReception(1L, 10L);

        // Then
        assertThat(result.getStatut()).isEqualTo(StatutBonReception.VALIDE);
        verify(mouvementStockService).traiterReceptionComplete(anyList(), eq(5L), eq(1L));
        verify(notification).notifierRole(eq("ACHETEUR"), anyString(), anyString());
        verify(notification).notifierRole(eq("CHEF_COMPTABLE"), anyString(), anyString());
    }

    @Test
    void validerBonReception_echec_dejaValide() {
        // Given
        BonReception br = new BonReception();
        br.setId(1L);
        br.setStatut(StatutBonReception.VALIDE);
        when(brRepo.findById(1L)).thenReturn(Optional.of(br));

        // When / Then
        assertThatThrownBy(() -> service.validerBonReception(1L, 10L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("déjà validé");
    }

    @Test
    void validerBonReception_genereRetourSiRefus() {
        // Given
        BonReception br = new BonReception();
        br.setId(1L);
        br.setIdBl(10L);
        br.setIdBc(100L);
        br.setIdDepot(5L);
        br.setStatut(StatutBonReception.BROUILLON);
        when(brRepo.findById(1L)).thenReturn(Optional.of(br));
        when(brRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BonReceptionLigne ligne = new BonReceptionLigne();
        ligne.setIdBr(1L);
        ligne.setIdBcLigne(100L);
        ligne.setQteLivree(new BigDecimal("100"));
        ligne.setQteAcceptee(new BigDecimal("80"));
        ligne.setQteRefusee(new BigDecimal("20")); // REFUS
        ligne.setQteQuarantaine(BigDecimal.ZERO);
        ligne.setQteSurplus(BigDecimal.ZERO);
        when(brLigneRepo.findByIdBr(1L)).thenReturn(List.of(ligne));

        when(retourRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(retourLigneRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // When
        service.validerBonReception(1L, 10L);

        // Then
        verify(retourRepo).save(any(BonRetour.class));
        verify(retourLigneRepo).save(argThat(l ->
                l.getQuantite().compareTo(new BigDecimal("20")) == 0
                        && l.getMotif() == MotifRetour.MAUVAIS_ETAT
        ));
    }

    // ===== TESTS RÉCLAMATION =====

    @Test
    void creerReclamation_ok_apresReception() {
        // Given
        when(brRepo.quantiteAccepteeCumulee(100L)).thenReturn(new BigDecimal("100.000"));
        when(reclamationRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // When
        Reclamation rec = service.creerReclamation(
                100L, 100L, TypeReclamation.NON_CONFORMITE,
                "Produits abîmés", new BigDecimal("50"), List.of(), 10L
        );

        // Then
        assertThat(rec.getStatut()).isEqualTo(StatutReclamation.OUVERTE);
        assertThat(rec.getQuantiteConcernee()).isEqualByComparingTo("50");
    }

    @Test
    void creerReclamation_echec_ligneJamaisRecue() {
        // Given
        when(brRepo.quantiteAccepteeCumulee(100L)).thenReturn(BigDecimal.ZERO);

        // When / Then
        assertThatThrownBy(() -> service.creerReclamation(
                100L, 100L, TypeReclamation.NON_CONFORMITE,
                "Produits abîmés", new BigDecimal("50"), List.of(), 10L
        )).isInstanceOf(RegleMetierException.class)
          .hasMessageContaining("pas encore été reçue");
    }

    @Test
    void creerReclamation_echec_quantiteSuperieureAcceptee() {
        // Given
        when(brRepo.quantiteAccepteeCumulee(100L)).thenReturn(new BigDecimal("50.000"));

        // When / Then
        assertThatThrownBy(() -> service.creerReclamation(
                100L, 100L, TypeReclamation.NON_CONFORMITE,
                "Produits abîmés", new BigDecimal("100"), List.of(), 10L
        )).isInstanceOf(RegleMetierException.class)
          .hasMessageContaining("Quantité réclamée");
    }

    // ===== TESTS TOKEN HMAC RÉPONSE FOURNISSEUR =====

    @Test
    void repondreReclamation_ok_tokenValide() {
        // Given
        Reclamation rec = new Reclamation();
        rec.setId(1L);
        rec.setNumero("REC-2026-0001");
        rec.setIdBc(100L);
        rec.setStatut(StatutReclamation.ENVOYEE);

        // Générer un vrai token via la méthode privée
        String token = invokePrivate(service, "generateReponseToken", 1L);
        rec.setReponseToken(token);
        rec.setReponseTokenExpire(LocalDateTime.now().plusHours(1));

        when(reclamationRepo.findById(1L)).thenReturn(Optional.of(rec));
        when(reclamationRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // When
        Reclamation result = service.repondreReclamation(1L, "On remplace les produits", token, 10L);

        // Then
        assertThat(result.getStatut()).isEqualTo(StatutReclamation.REPONDUE);
        assertThat(result.getReponseFournisseur()).isEqualTo("On remplace les produits");
        assertThat(result.getReponseToken()).isNull(); // Token invalidé (usage unique)
        assertThat(result.getQualiteScoreFournisseur()).isEqualByComparingTo("75.00"); // 80 - 5
    }

    @Test
    void repondreReclamation_echec_tokenExpire() {
        // Given
        Reclamation rec = new Reclamation();
        rec.setId(1L);
        rec.setStatut(StatutReclamation.ENVOYEE);

        String token = invokePrivate(service, "generateReponseToken", 1L);
        rec.setReponseToken(token);
        rec.setReponseTokenExpire(LocalDateTime.now().minusHours(1)); // EXPIRÉ

        when(reclamationRepo.findById(1L)).thenReturn(Optional.of(rec));

        // When / Then
        assertThatThrownBy(() -> service.repondreReclamation(1L, "Réponse", token, 10L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("expiré");
    }

    @Test
    void repondreReclamation_echec_tokenDejaUtilise() {
        // Given - Après 1ère réponse, le statut devient REPONDUE
        // Donc 2ème tentative échoue car statut != ENVOYEE
        Reclamation rec = new Reclamation();
        rec.setId(1L);
        rec.setStatut(StatutReclamation.REPONDUE); // Déjà répondu
        rec.setReponseToken(null); // Token déjà consommé

        when(reclamationRepo.findById(1L)).thenReturn(Optional.of(rec));

        String token = invokePrivate(service, "generateReponseToken", 1L);

        // When / Then
        assertThatThrownBy(() -> service.repondreReclamation(1L, "Réponse 2", token, 10L))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("non en attente de réponse");
    }

    // ===== HELPERS =====

    private void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> T invokePrivate(Object target, String methodName, Object... args) {
        try {
            var method = target.getClass().getDeclaredMethod(methodName, getClasses(args));
            method.setAccessible(true);
            return (T) method.invoke(target, args);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private Class<?>[] getClasses(Object[] args) {
        Class<?>[] classes = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            classes[i] = args[i].getClass();
        }
        return classes;
    }
}