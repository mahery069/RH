package mg.itu.rh.reception.service;

import mg.itu.rh.reception.model.*;
import mg.itu.rh.reception.repository.*;
import mg.itu.rh.reception.port.BonCommandeQueryPort;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.service.DocumentService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.commun.RegleMetierException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service("bonReceptionServiceReception")
@RequiredArgsConstructor
public class BonReceptionService {

    private final BonLivraisonRepository blRepo;
    private final BonLivraisonLigneRepository blLigneRepo;
    private final ReceptionBonReceptionRepository brRepo;
    private final BonReceptionLigneRepository brLigneRepo;
    private final ReceptionBonRetourRepository retourRepo;
    private final BonRetourLigneRepository retourLigneRepo;
    private final ReclamationRepository reclamationRepo;
    private final JournalService journal;
    private final NotificationService notification;
    private final DocumentService documentService;
    private final BonCommandeQueryPort bonCommandeQueryPort;
    private final MouvementStockService mouvementStockService;
    private final EmailService emailService;
    private final SequenceNumerotationService sequenceService;

    @Value("${rh.parametres.accepter-surplus:true}")
    private boolean accepterSurplus;

    @Value("${rh.parametres.surplus-max-pct:50}")
    private int surplusMaxPct;

    @Value("${rh.mobile.token-secret:change-me-in-production}")
    private String tokenSecret;

    @Value("${rh.mobile.token-validity-hours:48}")
    private int tokenValidityHours;

    @Value("${rh.reclamation.qualite-penalite:5}")
    private int qualitePenalite;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    /** 1. Créer un BL fournisseur à l'arrivée */
    @Transactional
    public BonLivraison creerBonLivraison(Long idBc, Long idFournisseur, String numeroBlFournisseur,
                                           LocalDate dateLivraison, String livreurNom,
                                           List<BlLigneInput> lignes, Long idUtilisateur) {
        // Vérifier que le BC existe et est au bon statut (ENVOYE ou PARTIELLEMENT_RECU)
        // TODO: Appeler BonCommandeQueryPort de M2
        // Pour l'instant on assume que c'est valide

        BonLivraison bl = new BonLivraison();
        bl.setIdBc(idBc);
        bl.setIdFournisseur(idFournisseur);
        bl.setNumeroBlFournisseur(numeroBlFournisseur);
        bl.setDateLivraison(dateLivraison);
        bl.setLivreurNom(livreurNom);
        bl.setStatut(StatutBonLivraison.SAISI);
        bl.setCreatedBy(idUtilisateur);
        bl = blRepo.save(bl);

        // Lignes du BL
        for (BlLigneInput input : lignes) {
            BonLivraisonLigne ligne = new BonLivraisonLigne();
            ligne.setIdBl(bl.getId());
            ligne.setIdBcLigne(input.idBcLigne());
            ligne.setQteLivree(input.qteLivree());
            blLigneRepo.save(ligne);
        }

        journal.enregistrer("BON_LIVRAISON", bl.getId(), "CREER", null, "SAISI",
                "BL fournisseur " + numeroBlFournisseur + " pour BC " + idBc);

        return bl;
    }

    /** 2. Créer un BR (brouillon) depuis un BL */
    @Transactional
    public BonReception creerBonReception(Long idBl, Long idDepot, Long idReceptionnaire,
                                           List<BrLigneInput> lignes, Long idUtilisateur) {
        BonLivraison bl = blRepo.findById(idBl)
                .orElseThrow(() -> new RegleMetierException("Bon de livraison introuvable : " + idBl));

        if (bl.getStatut() == StatutBonLivraison.BR_CREE) {
            throw new RegleMetierException("Un bon de réception existe déjà pour ce BL");
        }

        BonReception br = new BonReception();
        br.setIdBl(idBl);
        br.setIdBc(bl.getIdBc());
        br.setIdDepot(idDepot);
        br.setDateReception(LocalDate.now());
        br.setIdReceptionnaire(idReceptionnaire);
        br.setStatut(StatutBonReception.BROUILLON);
        br.setCreatedBy(idUtilisateur);
        br.setNumero(sequenceService.genererNumero("BR"));
        br = brRepo.save(br);

        // Lignes du BR - pré-remplies depuis le BL
        List<BonLivraisonLigne> blLignes = blLigneRepo.findByIdBl(idBl);
        for (BrLigneInput input : lignes) {
            BonLivraisonLigne blLigne = blLignes.stream()
                    .filter(l -> l.getIdBcLigne().equals(input.idBcLigne()))
                    .findFirst()
                    .orElseThrow(() -> new RegleMetierException("Ligne BC " + input.idBcLigne() + " absente du BL"));

            BonReceptionLigne brLigne = new BonReceptionLigne();
            brLigne.setIdBr(br.getId());
            brLigne.setIdBcLigne(input.idBcLigne());
            brLigne.setQteLivree(blLigne.getQteLivree());
            brLigne.setQteAcceptee(input.qteAcceptee());
            brLigne.setQteRefusee(input.qteRefusee());
            brLigne.setQteQuarantaine(input.qteQuarantaine());
            brLigne.setQteSurplus(input.qteSurplus());
            brLigne.setMotifEcart(input.motifEcart());
            brLigne.setLot(input.lot());
            brLigne.setDatePeremption(input.datePeremption());

            // Validation cohérence quantités
            BigDecimal somme = BigDecimal.ZERO
                    .add(input.qteAcceptee() == null ? BigDecimal.ZERO : input.qteAcceptee())
                    .add(input.qteRefusee() == null ? BigDecimal.ZERO : input.qteRefusee())
                    .add(input.qteQuarantaine() == null ? BigDecimal.ZERO : input.qteQuarantaine())
                    .add(input.qteSurplus() == null ? BigDecimal.ZERO : input.qteSurplus());

            if (blLigne.getQteLivree().compareTo(somme) != 0) {
                throw new RegleMetierException("Ligne " + input.idBcLigne() +
                        " : somme des quantités (" + somme + ") ≠ quantité livrée (" + blLigne.getQteLivree() + ")");
            }

            // Vérifier surplus max (vs quantité commandée depuis M2)
            if (input.qteSurplus() != null && input.qteSurplus().compareTo(BigDecimal.ZERO) > 0) {
                List<BonCommandeLigneDto> bcLignes = bonCommandeQueryPort.getLignesWithRestantes(bl.getIdBc());
                Optional<BonCommandeLigneDto> bcLigne = bcLignes.stream()
                        .filter(l -> l.idBcLigne().equals(input.idBcLigne()))
                        .findFirst();
                if (bcLigne.isPresent()) {
                    BigDecimal qteCommandee = bcLigne.get().qteCommandee();
                    BigDecimal maxSurplus = qteCommandee.multiply(BigDecimal.valueOf(surplusMaxPct))
                            .divide(BigDecimal.valueOf(100), 3, BigDecimal.ROUND_HALF_UP);
                    if (input.qteSurplus().compareTo(maxSurplus) > 0) {
                        throw new RegleMetierException("Ligne " + input.idBcLigne() +
                                " : surplus (" + input.qteSurplus() + ") > " + surplusMaxPct + "% de la quantité commandée (" + maxSurplus + ")");
                    }
                }
            }

            // Motif obligatoire si écart
            if (input.qteRefusee() != null && input.qteRefusee().compareTo(BigDecimal.ZERO) > 0
                    && (input.motifEcart() == null || input.motifEcart().isBlank())) {
                throw new RegleMetierException("Motif obligatoire pour les quantités refusées");
            }
            if (input.qteQuarantaine() != null && input.qteQuarantaine().compareTo(BigDecimal.ZERO) > 0
                    && (input.motifEcart() == null || input.motifEcart().isBlank())) {
                throw new RegleMetierException("Motif obligatoire pour les quantités en quarantaine");
            }

            brLigneRepo.save(brLigne);
        }

        // Mettre à jour le statut du BL
        bl.setStatut(StatutBonLivraison.BR_CREE);
        bl.setUpdatedBy(idUtilisateur);
        blRepo.save(bl);

        journal.enregistrer("BON_RECEPTION", br.getId(), "CREER", null, "BROUILLON",
                "BR créé depuis BL " + bl.getNumeroBlFournisseur());

        return br;
    }

    /** 3. Valider le BR -> entrée en stock (M5) + génération bon de retour si refus */
    @Transactional
    public BonReception validerBonReception(Long idBr, Long idUtilisateur) {
        BonReception br = brRepo.findById(idBr)
                .orElseThrow(() -> new RegleMetierException("Bon de réception introuvable : " + idBr));

        if (br.getStatut() == StatutBonReception.VALIDE) {
            throw new RegleMetierException("Ce bon de réception est déjà validé (double validation interdite)");
        }
        if (br.getStatut() == StatutBonReception.ANNULE) {
            throw new RegleMetierException("Impossible de valider un BR annulé");
        }

        List<BonReceptionLigne> lignes = brLigneRepo.findByIdBr(idBr);
        if (lignes.isEmpty()) {
            throw new RegleMetierException("Aucune ligne dans ce bon de réception");
        }

        // 1. Appeler M5 pour entrer les quantités acceptées en stock (RECEPTION)
        // et les quantités en quarantaine (QUARANTAINE)
        mouvementStockService.traiterReceptionComplete(lignes, br.getIdDepot(), br.getId());

        // 2. Générer bon de retour pour les quantités refusées
        boolean aDesRefus = lignes.stream()
                .anyMatch(l -> l.getQteRefusee() != null && l.getQteRefusee().compareTo(BigDecimal.ZERO) > 0);

        if (aDesRefus) {
            creerBonRetourDepuisBr(br, lignes, idUtilisateur);
        }

        // 3. Gérer le surplus si option active
        boolean aDuSurplus = lignes.stream()
                .anyMatch(l -> l.getQteSurplus() != null && l.getQteSurplus().compareTo(BigDecimal.ZERO) > 0);

        if (aDuSurplus && !accepterSurplus) {
            // Si surplus non accepté -> générer bon de retour automatique
            creerBonRetourSurplus(br, lignes, idUtilisateur);
        }

        // 4. Mettre à jour le statut
        String ancienStatut = br.getStatut().name();
        br.setStatut(StatutBonReception.VALIDE);
        br.setUpdatedBy(idUtilisateur);
        brRepo.save(br);

        journal.enregistrer("BON_RECEPTION", br.getId(), "VALIDER", ancienStatut, "VALIDE",
                "BR validé - stock mis à jour");

        // Notifier l'acheteur et la finance
        notification.notifierRole("ACHETEUR", "BR " + br.getNumero() + " validé pour BC " + br.getIdBc(),
                "/receptions/" + br.getId());
        notification.notifierRole("CHEF_COMPTABLE", "BR " + br.getNumero() + " validé - rapprochement 3 pièces possible",
                "/factures-fournisseur/rapprochement?bc=" + br.getIdBc());

        return br;
    }

    private void creerBonRetourDepuisBr(BonReception br, List<BonReceptionLigne> lignes, Long idUtilisateur) {
        BonRetour retour = new BonRetour();
        retour.setIdBr(br.getId());
        retour.setIdFournisseur(br.getIdBc()); // TODO: récupérer id_fournisseur depuis BC (M2)
        retour.setDateRetour(LocalDate.now());
        retour.setMotif(MotifRetour.MAUVAIS_ETAT); // Défaut, sera affiné par ligne
        retour.setStatut(StatutBonRetour.BROUILLON);
        retour.setAvoirAttendu(true);
        retour.setCreatedBy(idUtilisateur);
        retour = retourRepo.save(retour);

        for (BonReceptionLigne ligne : lignes) {
            if (ligne.getQteRefusee() != null && ligne.getQteRefusee().compareTo(BigDecimal.ZERO) > 0) {
                BonRetourLigne retourLigne = new BonRetourLigne();
                retourLigne.setIdBonRetour(retour.getId());
                retourLigne.setIdBcLigne(ligne.getIdBcLigne());
                retourLigne.setQuantite(ligne.getQteRefusee());
                // Déduire le motif depuis motif_ecart ou défaut
                retourLigne.setMotif(MotifRetour.MAUVAIS_ETAT);
                retourLigneRepo.save(retourLigne);
            }
        }

        journal.enregistrer("BON_RETOUR", retour.getId(), "CREER", null, "BROUILLON",
                "Retour auto depuis BR " + br.getNumero() + " (quantités refusées)");
    }

    private void creerBonRetourSurplus(BonReception br, List<BonReceptionLigne> lignes, Long idUtilisateur) {
        BonRetour retour = new BonRetour();
        retour.setIdBr(br.getId());
        retour.setIdFournisseur(br.getIdBc()); // TODO: id_fournisseur depuis BC
        retour.setDateRetour(LocalDate.now());
        retour.setMotif(MotifRetour.SURPLUS);
        retour.setStatut(StatutBonRetour.BROUILLON);
        retour.setAvoirAttendu(true);
        retour.setCreatedBy(idUtilisateur);
        retour = retourRepo.save(retour);

        for (BonReceptionLigne ligne : lignes) {
            if (ligne.getQteSurplus() != null && ligne.getQteSurplus().compareTo(BigDecimal.ZERO) > 0) {
                BonRetourLigne retourLigne = new BonRetourLigne();
                retourLigne.setIdBonRetour(retour.getId());
                retourLigne.setIdBcLigne(ligne.getIdBcLigne());
                retourLigne.setQuantite(ligne.getQteSurplus());
                retourLigne.setMotif(MotifRetour.SURPLUS);
                retourLigneRepo.save(retourLigne);
            }
        }

        journal.enregistrer("BON_RETOUR", retour.getId(), "CREER", null, "BROUILLON",
                "Retour auto surplus depuis BR " + br.getNumero() + " (option surplus désactivée)");
    }

    /** 4. Valider un bon de retour (sortie stock si déjà entré) */
    @Transactional
    public BonRetour validerBonRetour(Long idRetour, Long idUtilisateur) {
        BonRetour retour = retourRepo.findById(idRetour)
                .orElseThrow(() -> new RegleMetierException("Bon de retour introuvable : " + idRetour));

        if (retour.getStatut() == StatutBonRetour.VALIDE) {
            throw new RegleMetierException("Ce bon de retour est déjà validé");
        }

        List<BonRetourLigne> lignes = retourLigneRepo.findByIdBonRetour(idRetour);

        // Récupérer le dépôt depuis le BR associé
        Long idDepot = brRepo.findById(retour.getIdBr())
                .map(BonReception::getIdDepot)
                .orElse(1L); // fallback

        // Si les produits étaient déjà entrés en stock -> appeler M5 pour sortir
        mouvementStockService.traiterRetourComplete(lignes, idDepot, idRetour);

        String ancienStatut = retour.getStatut().name();
        retour.setStatut(StatutBonRetour.VALIDE);
        retour.setUpdatedBy(idUtilisateur);
        retourRepo.save(retour);

        journal.enregistrer("BON_RETOUR", retour.getId(), "VALIDER", ancienStatut, "VALIDE",
                "Retour validé - sortie stock si applicable");

        // Notifier finance pour avoir attendu
        if (retour.getAvoirAttendu()) {
            notification.notifierRole("CHEF_COMPTABLE", "Retour " + retour.getNumero() + " validé - avoir attendu fournisseur",
                    "/avoirs-fournisseur/nouveau?retour=" + retour.getId());
        }

        return retour;
    }

    /** 5. Créer une réclamation (après usage) */
    @Transactional
    public Reclamation creerReclamation(Long idBc, Long idBcLigne, TypeReclamation type,
                                         String description, BigDecimal quantiteConcernee,
                                         List<MultipartFile> photos, Long idUtilisateur) {
        // Vérifier que la ligne a été reçue (qte_acceptee > 0)
        BigDecimal qteAcceptee = brRepo.quantiteAccepteeCumulee(idBcLigne);
        if (qteAcceptee.compareTo(BigDecimal.ZERO) == 0) {
            throw new RegleMetierException("Impossible de réclamer : cette ligne n'a pas encore été reçue");
        }
        if (quantiteConcernee.compareTo(qteAcceptee) > 0) {
            throw new RegleMetierException("Quantité réclamée (" + quantiteConcernee +
                    ") > quantité acceptée (" + qteAcceptee + ")");
        }

        Reclamation rec = new Reclamation();
        rec.setIdBc(idBc);
        rec.setIdBcLigne(idBcLigne);
        rec.setType(type);
        rec.setDescription(description);
        rec.setQuantiteConcernee(quantiteConcernee);
        rec.setDateReclamation(LocalDate.now());
        rec.setStatut(StatutReclamation.OUVERTE);
        rec.setIdReclamationPar(idUtilisateur);
        rec = reclamationRepo.save(rec);

        // Sauvegarder les photos si fournies
        if (photos != null && !photos.isEmpty()) {
            for (MultipartFile photo : photos) {
                if (!photo.isEmpty()) {
                    Document doc = documentService.deposer(photo, TypeDocument.AUTRE,
                            "RECLAMATION", rec.getId());
                    rec.setIdPhotos(doc.getId());
                    // Si plusieurs photos, on garde la dernière (ou on crée une table de liaison)
                }
            }
            rec = reclamationRepo.save(rec);
        }

        journal.enregistrer("RECLAMATION", rec.getId(), "CREER", null, "OUVERTE",
                "Réclamation " + type + " pour BC " + idBc + " ligne " + idBcLigne);

        return rec;
    }

    /** 6. Envoyer la réclamation au fournisseur par email avec lien de réponse sécurisé */
    @Transactional
    public Reclamation envoyerReclamation(Long idReclamation, Long idUtilisateur) {
        Reclamation rec = reclamationRepo.findById(idReclamation)
                .orElseThrow(() -> new RegleMetierException("Réclamation introuvable : " + idReclamation));

        if (rec.getStatut() != StatutReclamation.OUVERTE) {
            throw new RegleMetierException("Seule une réclamation OUVERTE peut être envoyée");
        }

        // Générer token HMAC pour lien de réponse sécurisé
        String token = generateReponseToken(rec.getId());
        LocalDateTime expire = LocalDateTime.now().plusHours(tokenValidityHours);

        rec.setReponseToken(token);
        rec.setReponseTokenExpire(expire);
        rec.setStatut(StatutReclamation.ENVOYEE);
        rec.setUpdatedAt(LocalDateTime.now());
        reclamationRepo.save(rec);

        // Construire lien de réponse
        String lienReponse = baseUrl + "/reclamations/repondre?token=" + token;

        // TODO: Récupérer email fournisseur depuis M2 (BonCommandeQueryPort ou FournisseurService)
        // Pour l'instant, on log et on notifie en interne
        String emailFournisseur = getFournisseurEmail(rec.getIdBc()); // TODO: implémenter
        String sujet = "Réclamation " + rec.getNumero() + " - " + rec.getType().getLibelle();
        String contenu = construireEmailReclamation(rec, lienReponse);

        if (emailFournisseur != null && !emailFournisseur.isBlank()) {
            emailService.envoyer(emailFournisseur, sujet, contenu);
            journal.enregistrer("RECLAMATION", rec.getId(), "EMAIL_ENVOYE", null, emailFournisseur,
                    "Email réclamation envoyé à " + emailFournisseur);
        } else {
            journal.enregistrer("RECLAMATION", rec.getId(), "EMAIL_SKIP", null, "PAS_EMAIL",
                    "Email fournisseur non disponible - notification interne seulement");
        }

        // Notification interne
        notification.notifierRole("ACHETEUR", "Réclamation " + rec.getNumero() + " envoyée au fournisseur",
                "/reclamations/" + rec.getId());
        notification.notifierRole("CHEF_COMPTABLE", "Réclamation " + rec.getNumero() + " envoyée au fournisseur",
                "/reclamations/" + rec.getId());

        journal.enregistrer("RECLAMATION", rec.getId(), "ENVOYER", "OUVERTE", "ENVOYEE",
                "Réclamation envoyée au fournisseur avec lien sécurisé");

        return rec;
    }

    /** Génère un token HMAC-SHA256 pour la réponse fournisseur */
    private String generateReponseToken(Long idReclamation) {
        try {
            long timestamp = System.currentTimeMillis() + (tokenValidityHours * 3600L * 1000);
            String payload = idReclamation + ":" + timestamp;
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(tokenSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signature = hmac.doFinal(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String token = payload + ":" + Base64.getEncoder().encodeToString(signature);
            return Base64.getEncoder().encodeToString(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException("Erreur génération token réponse", e);
        }
    }

    /** Vérifie un token de réponse fournisseur */
    private boolean verifierReponseToken(Long idReclamation, String token) {
        if (token == null || token.isBlank()) return false;
        try {
            String decoded = new String(Base64.getDecoder().decode(token), java.nio.charset.StandardCharsets.UTF_8);
            String[] parts = decoded.split(":");
            if (parts.length != 3) return false;

            long tokenRecId = Long.parseLong(parts[0]);
            long timestamp = Long.parseLong(parts[1]);
            String signature = parts[2];

            if (tokenRecId != idReclamation) return false;
            if (System.currentTimeMillis() > timestamp) return false;

            String payload = idReclamation + ":" + timestamp;
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(tokenSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expectedSig = hmac.doFinal(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            String expectedSigB64 = Base64.getEncoder().encodeToString(expectedSig);

            return java.security.MessageDigest.isEqual(signature.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    expectedSigB64.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }

    /** Récupère l'email du fournisseur pour un BC (TODO: appeler M2) */
    private String getFournisseurEmail(Long idBc) {
        // TODO: Appeler M2 pour récupérer l'email du fournisseur
        return "fournisseur@example.com"; // Mock
    }

    /** Construit le corps de l'email de réclamation */
    private String construireEmailReclamation(Reclamation rec, String lienReponse) {
        return String.format("""
            Bonjour,

            Vous recevez cette réclamation concernant votre livraison.

            Réclamation n°: %s
            Type: %s
            Description: %s
            Quantité concernée: %s
            Date: %s

            Merci de répondre via le lien sécurisé ci-dessous (valide %d heures) :
            %s

            Cordialement,
            Service Achats
            """, rec.getNumero(), rec.getType().getLibelle(), rec.getDescription(),
                rec.getQuantiteConcernee(), rec.getDateReclamation(), tokenValidityHours, lienReponse);
    }

    /** 7. Enregistrer la réponse du fournisseur (via lien sécurisé avec token) */
    @Transactional
    public Reclamation repondreReclamation(Long idReclamation, String reponseFournisseur, String token, Long idUtilisateur) {
        Reclamation rec = reclamationRepo.findById(idReclamation)
                .orElseThrow(() -> new RegleMetierException("Réclamation introuvable : " + idReclamation));

        if (rec.getStatut() != StatutReclamation.ENVOYEE) {
            throw new RegleMetierException("Réclamation non en attente de réponse");
        }

        // Vérifier le token HMAC
        if (!verifierReponseToken(idReclamation, token)) {
            throw new RegleMetierException("Lien de réponse invalide ou expiré");
        }

        // Vérifier expiration
        if (rec.getReponseTokenExpire() != null && LocalDateTime.now().isAfter(rec.getReponseTokenExpire())) {
            throw new RegleMetierException("Lien de réponse expiré");
        }

        // Marquer token comme utilisé (invalider pour usage unique)
        rec.setReponseToken(null);
        rec.setReponseTokenExpire(null);

        rec.setReponseFournisseur(reponseFournisseur);
        rec.setStatut(StatutReclamation.REPONDUE);
        rec.setUpdatedAt(LocalDateTime.now());
        reclamationRepo.save(rec);

        // Mettre à jour la note qualité du fournisseur (M2) - pénaliser
        // TODO: Appeler M2 pour baisser la note qualité
        // Pour l'instant, on stocke la note actuelle pour historique
        BigDecimal scoreActuel = getFournisseurQualiteScore(rec.getIdBc()); // TODO: implémenter
        if (scoreActuel != null) {
            rec.setQualiteScoreFournisseur(scoreActuel.subtract(BigDecimal.valueOf(qualitePenalite)));
            reclamationRepo.save(rec);
            journal.enregistrer("RECLAMATION", rec.getId(), "QUALITE_MAJ", scoreActuel.toString(),
                    rec.getQualiteScoreFournisseur().toString(),
                    "Note qualité fournisseur mise à jour: " + scoreActuel + " -> " + rec.getQualiteScoreFournisseur() +
                    " (pénalité: " + qualitePenalite + ")");
        }

        journal.enregistrer("RECLAMATION", rec.getId(), "REPONDRE", "ENVOYEE", "REPONDUE",
                "Réponse fournisseur reçue via lien sécurisé");

        // Notifier acheteur et finance
        notification.notifierRole("ACHETEUR", "Réponse fournisseur pour réclamation " + rec.getNumero(),
                "/reclamations/" + rec.getId());
        notification.notifierRole("CHEF_COMPTABLE", "Réponse fournisseur pour réclamation " + rec.getNumero(),
                "/reclamations/" + rec.getId());

        return rec;
    }

    /** Récupère le score qualité actuel du fournisseur (TODO: appeler M2) */
    private BigDecimal getFournisseurQualiteScore(Long idBc) {
        // TODO: Appeler M2 pour récupérer la note qualité du fournisseur
        return new BigDecimal("80.00"); // Mock: note sur 100
    }

    /** 8. Clôturer la réclamation (après avoir/remplacement/refus) */
    @Transactional
    public Reclamation cloturerReclamation(Long idReclamation, Long idUtilisateur) {
        Reclamation rec = reclamationRepo.findById(idReclamation)
                .orElseThrow(() -> new RegleMetierException("Réclamation introuvable : " + idReclamation));

        if (rec.getStatut() != StatutReclamation.REPONDUE) {
            throw new RegleMetierException("Seule une réclamation RÉPONDUE peut être clôturée");
        }

        String ancienStatut = rec.getStatut().name();
        rec.setStatut(StatutReclamation.CLOTUREE);
        rec.setUpdatedAt(LocalDateTime.now());
        reclamationRepo.save(rec);

        journal.enregistrer("RECLAMATION", rec.getId(), "CLOTURER", ancienStatut, "CLOTUREE",
                "Réclamation clôturée");

        return rec;
    }

    /** Récupère une réclamation pour réponse fournisseur (vérifie token) */
    public Reclamation getReclamationForResponse(Long idReclamation, String token) {
        Reclamation rec = reclamationRepo.findById(idReclamation).orElse(null);
        if (rec == null) return null;

        // Vérifier que le token correspond et n'est pas expiré
        if (!verifierReponseToken(idReclamation, token)) return null;
        if (rec.getReponseTokenExpire() != null && LocalDateTime.now().isAfter(rec.getReponseTokenExpire())) return null;
        if (rec.getStatut() != StatutReclamation.ENVOYEE) return null;

        return rec;
    }

    /** Ajoute une pièce jointe à une réclamation */
    public void ajouterPieceJointeReclamation(Long idReclamation, MultipartFile fichier) {
        Reclamation rec = reclamationRepo.findById(idReclamation)
                .orElseThrow(() -> new RegleMetierException("Réclamation introuvable : " + idReclamation));

        Document doc = documentService.deposer(fichier, TypeDocument.AUTRE, "RECLAMATION", idReclamation);
        // Si plusieurs pièces, on pourrait créer une table de liaison
        // Pour l'instant, on met à jour l'ID de la dernière pièce
        rec.setIdPhotos(doc.getId());
        reclamationRepo.save(rec);

        journal.enregistrer("RECLAMATION", idReclamation, "PIECE_JOINTE", null, doc.getNomFichier(),
                "Pièce jointe ajoutée par fournisseur");
    }

    /** DTOs pour les entrées */
    public record BlLigneInput(Long idBcLigne, BigDecimal qteLivree) {}
    public record BrLigneInput(Long idBcLigne,
                                BigDecimal qteAcceptee,
                                BigDecimal qteRefusee,
                                BigDecimal qteQuarantaine,
                                BigDecimal qteSurplus,
                                String motifEcart,
                                String lot,
                                LocalDate datePeremption) {}
}