package mg.itu.rh.achat.service;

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
 * Jeton signe HMAC-SHA256 pour la validation en un clic par e-mail (WOW 1).
 * Contenu : idStep.decision.idApprobateur.expiration.signature
 * Usage unique : l'etape n'est plus EN_ATTENTE apres la premiere decision, donc un jeton rejoue est refuse.
 */
@Service
public class JetonApprobationService {

    public record Jeton(Long idStep, String decision, Long idApprobateur, long expiration) {}

    private final ParametreService parametres;
    private final byte[] secret;

    public JetonApprobationService(ParametreService parametres,
                                   @Value("${app.achat.jeton-secret:${RH_QR_SECRET:change-me-secret-hmac-achats-32-chars}}") String secret) {
        this.parametres = parametres;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String generer(Long idStep, String decision, Long idApprobateur) {
        int heures = parametres.getInt("JETON_EMAIL_DUREE_H", 48);
        long exp = Instant.now().plusSeconds(heures * 3600L).getEpochSecond();
        String data = idStep + "." + decision + "." + idApprobateur + "." + exp;
        return data + "." + signer(data);
    }

    /** @throws IllegalArgumentException si le jeton est falsifie ou expire */
    public Jeton verifier(String jeton) {
        if (jeton == null) throw new IllegalArgumentException("Lien invalide.");
        String[] p = jeton.split("\\.");
        if (p.length != 5) throw new IllegalArgumentException("Lien invalide.");
        String data = p[0] + "." + p[1] + "." + p[2] + "." + p[3];
        if (!MessageDigest.isEqual(signer(data).getBytes(StandardCharsets.UTF_8), p[4].getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("Lien invalide (signature incorrecte).");
        }
        long exp = Long.parseLong(p[3]);
        if (Instant.now().getEpochSecond() > exp) {
            throw new IllegalArgumentException("Lien expiré.");
        }
        return new Jeton(Long.parseLong(p[0]), p[1], Long.parseLong(p[2]), exp);
    }

    private String signer(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Signature du jeton impossible", e);
        }
    }
}
