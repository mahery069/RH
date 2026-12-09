package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.repository.DemandeAchatV2Repository;
import mg.itu.rh.socle.service.ApprobationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailApprovalV2Service {

    private final JavaMailSender mailSender;
    private final DemandeAchatV2Repository daRepo;
    private final ApprobationService approbationService;
    
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;
    
    @Value("${app.email.from:noreply@rh.local}")
    private String fromEmail;
    
    @Value("${app.email.secret:secret-key-change-in-production}")
    private String secretKey;
    
    @Value("${app.email.token-duration-hours:48}")
    private int tokenDurationHours = 48;
    
    // Stockage temporaire des tokens (en production, utiliser une base de données)
    private final Map<String, TokenInfo> tokens = new HashMap<>();

    @Transactional
    public void envoyerEmailValidation(Long idDA, String emailValidateur) {
        DemandeAchatV2 da = daRepo.findById(idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        // Générer un token sécurisé avec HMAC-SHA256
        String token = genererTokenSigne(idDA, "APPROUVE");
        
        // Stocker les informations du token
        TokenInfo tokenInfo = new TokenInfo(idDA, emailValidateur, LocalDateTime.now().plusHours(tokenDurationHours), "APPROUVE");
        tokens.put(token, tokenInfo);

        // Créer les liens d'action
        String lienApprouver = baseUrl + "/achats/v2/email/approuver?token=" + token;
        String lienRejeter = baseUrl + "/achats/v2/email/rejeter?token=" + genererTokenSigne(idDA, "REJET");

        // Envoyer l'email
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(emailValidateur);
        message.setSubject("Validation demandée : " + da.getReference());
        
        String corpsEmail = String.format(
                """
                Bonjour,
                
                Une demande d'achat nécessite votre validation :
                
                Référence : %s
                Montant estimé : %s Ar
                Nature : %s
                Urgence : %s
                Justification : %s
                
                Pour approuver cette demande, cliquez sur le lien suivant :
                %s
                
                Pour rejeter cette demande, cliquez sur le lien suivant :
                %s
                
                Ce lien est valide pendant %d heures.
                
                Cordialement,
                Équipe RH
                """,
                da.getReference(),
                da.getMontantEstime(),
                da.getNature(),
                da.getUrgence(),
                da.getJustification(),
                lienApprouver,
                lienRejeter,
                tokenDurationHours
        );
        
        message.setText(corpsEmail);
        
        try {
            mailSender.send(message);
            log.info("Email de validation envoyé à {} pour la demande {}", emailValidateur, da.getReference());
        } catch (Exception e) {
            log.error("Erreur lors de l'envoi de l'email", e);
            throw new RuntimeException("Erreur lors de l'envoi de l'email", e);
        }
    }

    @Transactional
    public String traiterApprobation(String token, boolean approuve, String motif) {
        TokenInfo tokenInfo = tokens.get(token);
        
        if (tokenInfo == null) {
            return "Token invalide ou expiré";
        }
        
        if (tokenInfo.expiration.isBefore(LocalDateTime.now())) {
            tokens.remove(token);
            return "Token expiré";
        }
        
        // Vérifier que le token n'a pas déjà été utilisé
        if (tokenInfo.utilise) {
            return "Token déjà utilisé";
        }
        
        // Marquer le token comme utilisé
        tokenInfo.utilise = true;
        
        DemandeAchatV2 da = daRepo.findById(tokenInfo.idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));
        
        try {
            if (approuve) {
                // Approuver via le service d'approbation
                var etapeCourante = approbationService.getEtapeCourante("DA", tokenInfo.idDA);
                if (etapeCourante != null) {
                    approbationService.approuver(etapeCourante.getId(), null, motif);
                    
                    // Vérifier si toutes les étapes sont approuvées
                    if (approbationService.estApprouve("DA", tokenInfo.idDA)) {
                        da.setStatut(DemandeAchatV2.Statut.APPROUVEE);
                        daRepo.save(da);
                    }
                    
                    tokens.remove(token);
                    return "Demande " + da.getReference() + " approuvée avec succès";
                } else {
                    return "Aucune étape d'approbation en attente";
                }
            } else {
                if (motif == null || motif.trim().isEmpty()) {
                    return "Un motif est obligatoire pour un rejet";
                }
                
                var etapeCourante = approbationService.getEtapeCourante("DA", tokenInfo.idDA);
                if (etapeCourante != null) {
                    approbationService.rejeter(etapeCourante.getId(), null, motif);
                    da.setStatut(DemandeAchatV2.Statut.REJETEE);
                    daRepo.save(da);
                    tokens.remove(token);
                    return "Demande " + da.getReference() + " rejetée";
                } else {
                    return "Aucune étape d'approbation en attente";
                }
            }
        } catch (Exception e) {
            log.error("Erreur lors du traitement de l'approbation", e);
            return "Erreur lors du traitement : " + e.getMessage();
        }
    }

    private String genererTokenSigne(Long idDA, String action) {
        try {
            String data = idDA + ":" + action + ":" + System.currentTimeMillis();
            
            Mac hmacSha256 = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            hmacSha256.init(secretKeySpec);
            
            byte[] signature = hmacSha256.doFinal(data.getBytes(StandardCharsets.UTF_8));
            String signatureBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
            
            return data + ":" + signatureBase64;
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("Erreur lors de la génération du token", e);
        }
    }

    private boolean verifierToken(String token) {
        String[] parts = token.split(":");
        if (parts.length < 3) return false;
        
        try {
            String data = parts[0] + ":" + parts[1] + ":" + parts[2];
            String signature = parts[3];
            
            Mac hmacSha256 = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            hmacSha256.init(secretKeySpec);
            
            byte[] computedSignature = hmacSha256.doFinal(data.getBytes(StandardCharsets.UTF_8));
            String computedSignatureBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(computedSignature);
            
            return signature.equals(computedSignatureBase64);
        } catch (Exception e) {
            return false;
        }
    }

    private static class TokenInfo {
        Long idDA;
        String email;
        LocalDateTime expiration;
        String action;
        boolean utilise = false;

        TokenInfo(Long idDA, String email, LocalDateTime expiration, String action) {
            this.idDA = idDA;
            this.email = email;
            this.expiration = expiration;
            this.action = action;
        }
    }
}
