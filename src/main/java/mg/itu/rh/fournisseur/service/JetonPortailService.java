package mg.itu.rh.fournisseur.service;

import mg.itu.rh.socle.ParametreService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

/**
 * Jeton signe HMAC-SHA256 pour le portail fournisseur (WOW 2 bis).
 * Contenu : idConsultation.idFournisseur.expiration.signature
 */
@Service
public class JetonPortailService {

    public record Jeton(Long idConsultation, Long idFournisseur, long expiration) {}

    private final ParametreService parametres;
    private final byte[] secret;

    public JetonPortailService(ParametreService parametres,
                               @Value("${app.fournisseur.jeton-secret:${app.achat.jeton-secret:${RH_QR_SECRET:change-me-secret-hmac-achats-32-chars}}}") String secret) {
        this.parametres = parametres;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String generer(Long idConsultation, Long idFournisseur) {
        int heures = parametres.getInt("JETON_EMAIL_DUREE_H", 48);
        long exp = Instant.now().plusSeconds(heures * 3600L).getEpochSecond();
        String data = idConsultation + "." + idFournisseur + "." + exp;
        return data + "." + signer(data);
    }

    /** @throws IllegalArgumentException si le jeton est falsifie ou expire */
    public Jeton verifier(String jeton) {
        if (jeton == null) throw new IllegalArgumentException("Lien invalide.");
        String[] p = jeton.split("\\.");
        if (p.length != 4) throw new IllegalArgumentException("Lien invalide.");
        String data = p[0] + "." + p[1] + "." + p[2];
        if (!MessageDigest.isEqual(signer(data).getBytes(StandardCharsets.UTF_8), p[3].getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("Lien invalide (signature incorrecte).");
        }
        long exp = Long.parseLong(p[2]);
        if (Instant.now().getEpochSecond() > exp) {
            throw new IllegalArgumentException("Lien expiré.");
        }
        return new Jeton(Long.parseLong(p[0]), Long.parseLong(p[1]), exp);
    }

    private String signer(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de signer le jeton", e);
        }
    }
}
