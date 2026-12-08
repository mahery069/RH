package mg.itu.rh.socle.service;

import mg.itu.rh.socle.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean actif;
    private final String expediteur;

    public EmailServiceImpl(ObjectProvider<JavaMailSender> mailSender,
            @Value("${app.mail.actif:false}") boolean actif,
            @Value("${app.mail.expediteur:${spring.mail.username:}}") String expediteur) {
        this.mailSender = mailSender;
        this.actif = actif;
        this.expediteur = expediteur;
    }

    @Override
    public void envoyer(String destinataire, String sujet, String contenu) {
        if (destinataire == null || destinataire.isBlank()) {
            log.warn("E-mail non envoye (destinataire vide) : {}", sujet);
            return;
        }
        if (!actif) {
            log.info("[MAIL DESACTIVE] a={} sujet={}\n{}", destinataire, sujet, contenu);
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    expedier(destinataire, sujet, contenu);
                }
            });
        } else {
            expedier(destinataire, sujet, contenu);
        }
    }

    private void expedier(String destinataire, String sujet, String contenu) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("Aucun serveur SMTP configure (spring.mail.host) : e-mail a {} non envoye", destinataire);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (!expediteur.isBlank()) {
                message.setFrom(expediteur);
            }
            message.setTo(destinataire.trim());
            message.setSubject(sujet);
            message.setText(contenu);
            sender.send(message);
            log.info("E-mail envoye a {} : {}", destinataire, sujet);
        } catch (MailException e) {
            log.error("Echec de l'envoi de l'e-mail a {} ({}) : {}", destinataire, sujet, e.getMessage());
        }
    }
}