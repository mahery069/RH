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

    @Override
    public void envoyerHtml(String destinataire, String sujet, String html) {
        if (destinataire == null || destinataire.isBlank()) {
            log.warn("E-mail non envoye (destinataire vide) : {}", sujet);
            return;
        }
        if (!actif) {
            log.info("[MAIL DESACTIVE] a={} sujet={}\n{}", destinataire, sujet, html);
            return;
        }
        Runnable envoi = () -> expedierHtml(destinataire, sujet, html);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envoi.run();
                }
            });
        } else {
            envoi.run();
        }
    }

    @Override
    public void envoyerHtmlAvecPiecesJointes(String destinataire, String sujet, String html,
                                             java.util.List<PieceJointe> pieces) {
        if (destinataire == null || destinataire.isBlank()) {
            log.warn("E-mail non envoye (destinataire vide) : {}", sujet);
            return;
        }
        if (!actif) {
            log.info("[MAIL DESACTIVE] a={} sujet={} ({} PJ)\n{}", destinataire, sujet,
                    pieces == null ? 0 : pieces.size(), html);
            return;
        }
        Runnable envoi = () -> expedierHtmlAvecPiecesJointes(destinataire, sujet, html, pieces);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envoi.run();
                }
            });
        } else {
            envoi.run();
        }
    }

    private void expedierHtmlAvecPiecesJointes(String destinataire, String sujet, String html,
                                               java.util.List<PieceJointe> pieces) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("Aucun serveur SMTP configure (spring.mail.host) : e-mail a {} non envoye", destinataire);
            return;
        }
        try {
            jakarta.mail.internet.MimeMessage mime = sender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper helper =
                    new org.springframework.mail.javamail.MimeMessageHelper(mime, true, "UTF-8");
            if (!expediteur.isBlank()) {
                helper.setFrom(expediteur);
            }
            helper.setTo(destinataire.trim());
            helper.setSubject(sujet);
            helper.setText(html, true);
            if (pieces != null) {
                for (PieceJointe p : pieces) {
                    helper.addAttachment(p.nomFichier(),
                            new org.springframework.core.io.ByteArrayResource(p.contenu()), p.typeMime());
                }
            }
            sender.send(mime);
            log.info("E-mail HTML avec PJ envoye a {} : {}", destinataire, sujet);
        } catch (Exception e) {
            log.error("Echec de l'envoi de l'e-mail a {} ({}) : {}", destinataire, sujet, e.getMessage());
        }
    }

    private void expedierHtml(String destinataire, String sujet, String html) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("Aucun serveur SMTP configure (spring.mail.host) : e-mail a {} non envoye", destinataire);
            return;
        }
        try {
            jakarta.mail.internet.MimeMessage mime = sender.createMimeMessage();
            org.springframework.mail.javamail.MimeMessageHelper helper =
                    new org.springframework.mail.javamail.MimeMessageHelper(mime, false, "UTF-8");
            if (!expediteur.isBlank()) {
                helper.setFrom(expediteur);
            }
            helper.setTo(destinataire.trim());
            helper.setSubject(sujet);
            helper.setText(html, true);
            sender.send(mime);
            log.info("E-mail HTML envoye a {} : {}", destinataire, sujet);
        } catch (Exception e) {
            log.error("Echec de l'envoi de l'e-mail HTML a {} ({}) : {}", destinataire, sujet, e.getMessage());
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