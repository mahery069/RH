package mg.itu.rh.temps.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.temps.repository.JetonQrUtiliseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JetonQrService {

    private final JetonQrUtiliseRepository jetonRepo;

    @Value("${RH_QR_SECRET:}")
    private String secret;

    @Value("${JETON_QR_DUREE_SECONDES:45}")
    private long dureeSecondes;

    public String generer() {
        verifierSecret();
        String charge = Instant.now().getEpochSecond() + ":" + UUID.randomUUID();
        return encoder(charge) + "." + encoder(hmac(charge));
    }

    @Scheduled(fixedDelayString = "${rh.temps.qr.purge-ms:60000}")
    @Transactional
    public void purgerJetonsExpires() {
        jetonRepo.deleteByDateUtilisationBefore(java.time.LocalDateTime.now().minusMinutes(5));
    }

    public String verifierEtExtraireNonce(String token) {
        verifierSecret();
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 2) {
                throw new IllegalArgumentException();
            }
            String charge = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String signature = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            if (!MessageDigest.isEqual(hmac(charge).getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8))) {
                throw new IllegalArgumentException();
            }
            String[] values = charge.split(":", 2);
            long emission = Long.parseLong(values[0]);
            long age = Duration.between(Instant.ofEpochSecond(emission), Instant.now()).getSeconds();
            if (values.length != 2 || age < 0 || age > dureeSecondes) {
                throw new IllegalArgumentException();
            }
            return values[1];
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Jeton QR invalide ou expiré");
        }
    }

    private String hmac(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de signer le jeton QR", e);
        }
    }

    private String encoder(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private void verifierSecret() {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("RH_QR_SECRET doit contenir au moins 32 caractères");
        }
    }
}
