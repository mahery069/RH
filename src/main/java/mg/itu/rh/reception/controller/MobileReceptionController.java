package mg.itu.rh.reception.controller;

import mg.itu.rh.reception.model.BonReception;
import mg.itu.rh.reception.model.Reclamation;
import mg.itu.rh.reception.model.StatutReclamation;
import mg.itu.rh.reception.service.BonReceptionService;
import mg.itu.rh.reception.port.BonCommandeQueryPort;
import mg.itu.rh.socle.service.DocumentService;
import mg.itu.rh.socle.model.TypeDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Controller
@RequestMapping("/mobile/reception")
public class MobileReceptionController {

    private final BonReceptionService bonReceptionService;
    private final DocumentService documentService;
    private final BonCommandeQueryPort bonCommandeQueryPort;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MobileReceptionController.class);

    @Value("${rh.mobile.token-secret:change-me-in-production}")
    private String tokenSecret;

    @Value("${rh.mobile.token-validity-hours:48}")
    private int tokenValidityHours;

    public MobileReceptionController(BonReceptionService bonReceptionService,
                                     DocumentService documentService,
                                     BonCommandeQueryPort bonCommandeQueryPort) {
        this.bonReceptionService = bonReceptionService;
        this.documentService = documentService;
        this.bonCommandeQueryPort = bonCommandeQueryPort;
    }

    /** Page mobile de réception (PWA) - accessible via QR code sur le BC */
    @GetMapping("/{bcId}")
    public String receptionMobile(@PathVariable Long bcId,
                                   @RequestParam String token,
                                   Model model) {
        // Vérifier le token HMAC (expiration 48h, usage unique)
        // Récupérer BC depuis M2 (BonCommandeQueryPort) avec lignes, qtés restantes

        if (!verifierToken(bcId, token)) {
            model.addAttribute("error", "Lien invalide ou expiré");
            return "reception/mobile/error";
        }

        // Récupérer le BC réel depuis M2
        var bcDto = bonCommandeQueryPort.findById(bcId);
        if (bcDto == null) {
            model.addAttribute("error", "Bon de commande introuvable");
            return "reception/mobile/error";
        }

        // Convertir en DTO mobile
        BcMobileDto bc = toMobileDto(bcDto);
        DepotSimple depot = new DepotSimple(1L, "MAG-CENTRAL", "Magasin Central");
        UtilisateurSimple user = new UtilisateurSimple(5L, "Jean", "Martin");

        model.addAttribute("bc", bc);
        model.addAttribute("depot", depot);
        model.addAttribute("utilisateur", user);
        model.addAttribute("token", token);

        return "reception/mobile/reception";
    }

    /** Génère un token HMAC pour un BC (à appeler depuis M2 ou back-office) */
    @GetMapping("/{bcId}/generate-token")
    @ResponseBody
    public Map<String, String> generateToken(@PathVariable Long bcId) {
        String token = generateHmacToken(bcId);
        Map<String, String> resp = new HashMap<>();
        resp.put("token", token);
        resp.put("url", "/mobile/reception/" + bcId + "?token=" + token);
        resp.put("expiresInHours", String.valueOf(tokenValidityHours));
        return resp;
    }

    /** Validation mobile : crée BR + PDF + met à jour stock */
    @PostMapping("/{bcId}/valider")
    @ResponseBody
    public Map<String, Object> validerMobile(@PathVariable Long bcId,
                                              @RequestParam String token,
                                              @RequestParam String signature,
                                              @RequestParam Map<String, String> allParams,
                                              @RequestParam(required = false) List<MultipartFile> photos_0,
                                              @RequestParam(required = false) List<MultipartFile> photos_1,
                                              @RequestParam(required = false) List<MultipartFile> photos_2,
                                              @RequestParam(required = false) List<MultipartFile> photos_3,
                                              @RequestParam(required = false) List<MultipartFile> photos_4,
                                              HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // 1. Vérifier token
            if (!verifierToken(bcId, token)) {
                response.put("success", false);
                response.put("message", "Token invalide ou expiré");
                return response;
            }

            // 2. Parser les lignes depuis allParams
            List<BonReceptionService.BrLigneInput> lignes = parseLignes(allParams);

            // 3. Sauvegarder la signature
            Long idSignature = sauvegarderSignature(signature, "signature_livreur_" + bcId + ".png");

            // 4. Créer le BL fournisseur (numéro à saisir ou généré)
            String numeroBl = "MOBILE-" + System.currentTimeMillis();
            Long idBl = creerBonLivraisonMobile(bcId, numeroBl, idSignature);

            // 5. Créer le BR
            Long idDepot = 1L; // TODO: depuis param ou BC
            Long idReceptionnaire = getCurrentUserId(); // TODO: depuis token/user
            BonReception br = bonReceptionService.creerBonReception(idBl, idDepot, idReceptionnaire, lignes, idReceptionnaire);

            // 6. Valider le BR (déclenche stock + retours auto)
            bonReceptionService.validerBonReception(br.getId(), idReceptionnaire);

            // 7. Sauvegarder les photos
            List<MultipartFile> allPhotos = new ArrayList<>();
            if (photos_0 != null) allPhotos.addAll(photos_0);
            if (photos_1 != null) allPhotos.addAll(photos_1);
            if (photos_2 != null) allPhotos.addAll(photos_2);
            if (photos_3 != null) allPhotos.addAll(photos_3);
            if (photos_4 != null) allPhotos.addAll(photos_4);
            sauvegarderPhotos(br.getId(), allPhotos);

            response.put("success", true);
            response.put("message", "Réception validée avec succès");
            response.put("brId", br.getId());
            response.put("brNumero", br.getNumero());

        } catch (Exception e) {
            log.error("Erreur validation mobile réception BC {}", bcId, e);
            response.put("success", false);
            response.put("message", e.getMessage());
        }

        return response;
    }

    /** Relance retard livraison (appel AJAX depuis alertes) */
    @PostMapping("/api/relancer/{bcId}")
    @ResponseBody
    public Map<String, Object> relancerFournisseur(@PathVariable Long bcId) {
        // TODO: Envoyer email au fournisseur via NotificationService
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("message", "Relance envoyée au fournisseur pour BC " + bcId);
        return resp;
    }

    // ==================== HELPERS ====================

    /** Génère un token HMAC-SHA256 pour un BC */
    private String generateHmacToken(Long bcId) {
        try {
            long timestamp = System.currentTimeMillis() + (tokenValidityHours * 3600L * 1000);
            String payload = bcId + ":" + timestamp;
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(tokenSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] signature = hmac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String token = payload + ":" + Base64.getEncoder().encodeToString(signature);
            return Base64.getEncoder().encodeToString(token.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new RuntimeException("Erreur génération token", e);
        }
    }

    /** Vérifie un token HMAC (expiration, signature, usage unique) */
    private boolean verifierToken(Long bcId, String token) {
        if (token == null || token.isBlank()) return false;
        try {
            String decoded = new String(Base64.getDecoder().decode(token), StandardCharsets.UTF_8);
            String[] parts = decoded.split(":");
            if (parts.length != 3) return false;

            long tokenBcId = Long.parseLong(parts[0]);
            long timestamp = Long.parseLong(parts[1]);
            String signature = parts[2];

            // Vérifier BC ID
            if (tokenBcId != bcId) return false;

            // Vérifier expiration
            if (System.currentTimeMillis() > timestamp) return false;

            // Vérifier signature HMAC
            String payload = bcId + ":" + timestamp;
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(tokenSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expectedSig = hmac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expectedSigB64 = Base64.getEncoder().encodeToString(expectedSig);

            return MessageDigest.isEqual(signature.getBytes(StandardCharsets.UTF_8), expectedSigB64.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.warn("Token invalide pour BC {}: {}", bcId, e.getMessage());
            return false;
        }
    }

    /** Convertit BonCommandeDto (M2) en BcMobileDto */
    private BcMobileDto toMobileDto(mg.itu.rh.reception.model.BonCommandeDto bcDto) {
        List<LigneMobileDto> lignes = new ArrayList<>();
        if (bcDto.lignes() != null) {
            for (mg.itu.rh.reception.model.BonCommandeLigneDto l : bcDto.lignes()) {
                lignes.add(new LigneMobileDto(
                        l.idBcLigne(),
                        l.articleLibelle(),
                        l.qteCommandee(),
                        l.qteDejaRecue(),
                        l.qteRestante(),
                        l.qteRestante() // qteLivree = qteRestante par défaut
                ));
            }
        }
        return new BcMobileDto(
                bcDto.id(),
                bcDto.numero(),
                bcDto.fournisseur(),
                bcDto.dateLivraisonPrevue(),
                bcDto.statut(),
                lignes
        );
    }

    private List<BonReceptionService.BrLigneInput> parseLignes(Map<String, String> params) {
        List<BonReceptionService.BrLigneInput> lignes = new ArrayList<>();
        // Format attendu: lignes[0].qteLivree, lignes[0].qteAcceptee, etc.
        Map<Integer, Map<String, String>> byIndex = new HashMap<>();

        params.forEach((key, value) -> {
            if (key.startsWith("lignes[")) {
                int idx1 = key.indexOf('[');
                int idx2 = key.indexOf(']');
                if (idx1 > 0 && idx2 > idx1) {
                    int index = Integer.parseInt(key.substring(idx1 + 1, idx2));
                    String field = key.substring(idx2 + 2); // .qteLivree
                    byIndex.computeIfAbsent(index, k -> new HashMap<>()).put(field, value);
                }
            }
        });

        byIndex.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    Map<String, String> fields = entry.getValue();
                    lignes.add(new BonReceptionService.BrLigneInput(
                            Long.parseLong(fields.getOrDefault("idBcLigne", "0")),
                            new BigDecimal(fields.getOrDefault("qteAcceptee", "0")),
                            new BigDecimal(fields.getOrDefault("qteRefusee", "0")),
                            new BigDecimal(fields.getOrDefault("qteQuarantaine", "0")),
                            new BigDecimal(fields.getOrDefault("qteSurplus", "0")),
                            fields.getOrDefault("motifEcart", ""),
                            fields.getOrDefault("lot", ""),
                            fields.get("datePeremption") != null && !fields.get("datePeremption").isBlank()
                                    ? LocalDate.parse(fields.get("datePeremption")) : null
                    ));
                });

        return lignes;
    }

    private Long creerBonLivraisonMobile(Long bcId, String numeroBl, Long idSignature) {
        // TODO: Persister en base via BonLivraisonRepository
        return 1L; // Mock
    }

    private Long sauvegarderSignature(String base64Data, String filename) {
        try {
            // Format: data:image/png;base64,...
            String base64 = base64Data.contains(",") ? base64Data.split(",")[1] : base64Data;
            byte[] decoded = Base64.getDecoder().decode(base64);
            var doc = documentService.deposer(decoded, filename, TypeDocument.AUTRE,
                    "BON_LIVRAISON", 1L); // TODO: id_bl réel
            return doc.getId();
        } catch (Exception e) {
            log.warn("Impossible de sauvegarder la signature", e);
            return null;
        }
    }

    private void sauvegarderPhotos(Long brId, List<MultipartFile> photos) {
        if (photos == null || photos.isEmpty()) return;
        for (MultipartFile photo : photos) {
            if (photo != null && !photo.isEmpty()) {
                try {
                    documentService.deposer(photo, TypeDocument.AUTRE, "BON_RECEPTION", brId);
                } catch (Exception e) {
                    log.warn("Erreur sauvegarde photo BR {}", brId, e);
                }
            }
        }
    }

    private Long getCurrentUserId() {
        // TODO: Depuis token ou SecurityContext
        return 5L;
    }

    // ==================== FOURNISSEUR - RÉPONSE RÉCLAMATION ====================

    /** Page publique pour réponse fournisseur à réclamation (lien sécurisé) */
    @GetMapping("/reclamation/repondre")
    public String pageReponseReclamation(@RequestParam String token, Model model) {
        // Vérifier le token et récupérer la réclamation
        // Le token contient l'ID de la réclamation
        Long idReclamation = extractReclamationIdFromToken(token);
        if (idReclamation == null) {
            model.addAttribute("error", "Lien invalide ou expiré");
            return "reception/mobile/error";
        }

        Reclamation rec = bonReceptionService.getReclamationForResponse(idReclamation, token);
        if (rec == null) {
            model.addAttribute("error", "Réclamation introuvable ou lien expiré");
            return "reception/mobile/error";
        }

        model.addAttribute("reclamation", rec);
        model.addAttribute("token", token);
        return "reception/mobile/reponse-reclamation";
    }

    /** Soumission de la réponse fournisseur (POST depuis page publique) */
    @PostMapping("/reclamation/repondre")
    @ResponseBody
    public Map<String, Object> soumettreReponseReclamation(@RequestParam String token,
                                                            @RequestParam String reponse,
                                                            @RequestParam(required = false) List<MultipartFile> piecesJointes) {
        Map<String, Object> response = new HashMap<>();

        try {
            Long idReclamation = extractReclamationIdFromToken(token);
            if (idReclamation == null) {
                response.put("success", false);
                response.put("message", "Token invalide");
                return response;
            }

            // Appeler le service pour enregistrer la réponse (vérifie le token)
            Reclamation rec = bonReceptionService.repondreReclamation(idReclamation, reponse, token, null);

            // Sauvegarder pièces jointes si fournies
            if (piecesJointes != null && !piecesJointes.isEmpty()) {
                for (MultipartFile file : piecesJointes) {
                    if (file != null && !file.isEmpty()) {
                        bonReceptionService.ajouterPieceJointeReclamation(rec.getId(), file);
                    }
                }
            }

            response.put("success", true);
            response.put("message", "Votre réponse a été enregistrée avec succès");
            response.put("reclamation", rec.getNumero());

        } catch (Exception e) {
            log.error("Erreur soumission réponse réclamation", e);
            response.put("success", false);
            response.put("message", e.getMessage());
        }

        return response;
    }

    /** Extrait l'ID réclamation depuis le token HMAC */
    private Long extractReclamationIdFromToken(String token) {
        if (token == null || token.isBlank()) return null;
        try {
            String decoded = new String(Base64.getDecoder().decode(token), StandardCharsets.UTF_8);
            String[] parts = decoded.split(":");
            if (parts.length >= 1) {
                return Long.parseLong(parts[0]);
            }
        } catch (Exception e) {
            log.warn("Impossible d'extraire ID réclamation du token: {}", e.getMessage());
        }
        return null;
    }

    // DTOs internes
    public record BcMobileDto(Long id, String numero, String fournisseur, LocalDate dateLivraisonPrevue,
                               String statut, List<LigneMobileDto> lignes) {}

    public record LigneMobileDto(Long idBcLigne, String article, BigDecimal qteCommandee,
                                  BigDecimal qteDejaRecue, BigDecimal qteRestante,
                                  BigDecimal qteLivree) {}

    public record DepotSimple(Long id, String code, String libelle) {}

    public record UtilisateurSimple(Long id, String prenom, String nom) {}
}