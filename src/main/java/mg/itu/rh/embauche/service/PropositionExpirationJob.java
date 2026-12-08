package mg.itu.rh.embauche.service;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** 2.6 - Chaque nuit, les propositions ENVOYEE dont la date limite est depassee passent a EXPIREE (M3-RG04). */
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class PropositionExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(PropositionExpirationJob.class);

    private final PropositionEmbaucheService service;

    @Scheduled(cron = "0 5 0 * * *")
    public void expirerPropositionsEnRetard() {
        int nb = service.expirerPropositionsEnRetard();
        if (nb > 0) {
            log.info("{} proposition(s) d'embauche expiree(s)", nb);
        }
    }
}
