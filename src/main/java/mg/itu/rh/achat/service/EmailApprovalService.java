package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.DemandeAchat;
import mg.itu.rh.achat.model.StatutDemandeAchat;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailApprovalService {

    private final JavaMailSender mailSender;
    private final DemandeAchatRepository daRepository;
    
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;
    
    @Value("${app.email.from:noreply@rh.local}")
    private String fromEmail;
    
    // Stockage temporaire des tokens (en production, utiliser une base de données)
    private final Map<String, TokenInfo> tokens = new HashMap<>();

    @Transactional
    public void envoyerEmailValidation(Long idDA, String emailValidateur) {
        DemandeAchat da = daRepository.findById(idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        // Générer un token sécurisé
        String token = genererToken(idDA);
        
        // Stocker les informations du token
        TokenInfo tokenInfo = new TokenInfo(idDA, emailValidateur, LocalDateTime.now().plusHours(24));
        tokens.put(token, tokenInfo);

        // Créer les liens d'action
        String lienApprouver = baseUrl + "/achats/email/approuver?token=" + token;
        String lienRejeter = baseUrl + "/achats/email/rejeter?token=" + token;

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
                Demandeur : %s
                Montant : %s Ar
                Motif : %s
                
                Pour approuver cette demande, cliquez sur le lien suivant :
                %s
                
                Pour rejeter cette demande, cliquez sur le lien suivant :
                %s
                
                Ce lien est valide pendant 24 heures.
                
                Cordialement,
                Équipe RH
                """,
                da.getReference(),
                da.getDemandeur() != null ? da.getDemandeur().getNom() + " " + da.getDemandeur().getPrenom() : "N/A",
                da.getMontantTotal(),
                da.getMotif(),
                lienApprouver,
                lienRejeter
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
        
        DemandeAchat da = daRepository.findById(tokenInfo.idDA)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));
        
        try {
            if (approuve) {
                // Déterminer le prochain statut selon l'état actuel
                StatutDemandeAchat prochainStatut = determinerProchainStatut(da.getStatut());
                if (prochainStatut != null) {
                    da.setStatut(prochainStatut);
                    daRepository.save(da);
                    tokens.remove(token);
                    return "Demande " + da.getReference() + " approuvée avec succès";
                } else {
                    return "Impossible d'approuver : état de la demande non valide";
                }
            } else {
                da.setStatut(StatutDemandeAchat.REJETEE);
                daRepository.save(da);
                tokens.remove(token);
                return "Demande " + da.getReference() + " rejetée";
            }
        } catch (Exception e) {
            log.error("Erreur lors du traitement de l'approbation", e);
            return "Erreur lors du traitement : " + e.getMessage();
        }
    }

    private String genererToken(Long idDA) {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        
        // Ajouter l'ID de la DA pour éviter les collisions
        return token + "_" + idDA + "_" + System.currentTimeMillis();
    }

    private StatutDemandeAchat determinerProchainStatut(StatutDemandeAchat statutActuel) {
        return switch (statutActuel) {
            case SOUMISE -> StatutDemandeAchat.VALIDEE_CHEF;
            case VALIDEE_CHEF -> StatutDemandeAchat.VALIDEE_ACHAT;
            case VALIDEE_ACHAT -> StatutDemandeAchat.VALIDEE_FINANCE;
            case VALIDEE_FINANCE -> StatutDemandeAchat.VALIDEE_DG;
            default -> null;
        };
    }

    private static class TokenInfo {
        Long idDA;
        String email;
        LocalDateTime expiration;

        TokenInfo(Long idDA, String email, LocalDateTime expiration) {
            this.idDA = idDA;
            this.email = email;
            this.expiration = expiration;
        }
    }
}
