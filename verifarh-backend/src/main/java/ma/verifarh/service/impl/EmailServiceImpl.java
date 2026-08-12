package ma.verifarh.service.impl;

import ma.verifarh.config.MailProperties;
import ma.verifarh.entity.User;
import ma.verifarh.exception.ExternalServiceException;
import ma.verifarh.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final MailProperties mailProperties;

    public EmailServiceImpl(JavaMailSender mailSender, MailProperties mailProperties) {
        this.mailSender = mailSender;
        this.mailProperties = mailProperties;
    }

    @Override
    public void envoyerCodeReinitialisation(User destinataire, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailProperties.mail().from());
        message.setTo(destinataire.getEmail());
        message.setSubject("VerifaRH - Code de reinitialisation de mot de passe");
        message.setText("""
                Bonjour %s,

                Voici votre code de reinitialisation de mot de passe : %s

                Ce code est valable %d minutes et ne peut etre utilise qu'une seule fois.
                Si vous n'etes pas a l'origine de cette demande, ignorez cet email.

                L'equipe VerifaRH
                """.formatted(destinataire.getPrenom(), code, mailProperties.resetPassword().codeValiditeSecondes() / 60));

        envoyer(message, "l'envoi du code de reinitialisation");
    }

    @Override
    public void envoyerNotificationDecision(String emailDestinataire, String prenomDestinataire,
                                             String posteTitre, String decision, String justification) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailProperties.mail().from());
        message.setTo(emailDestinataire);
        message.setSubject("VerifaRH - Decision concernant votre candidature");
        message.setText("""
                Bonjour %s,

                La decision concernant votre candidature au poste "%s" est disponible :

                Decision : %s
                Justification : %s

                Connectez-vous a votre espace candidat pour consulter le detail complet.

                L'equipe VerifaRH
                """.formatted(prenomDestinataire, posteTitre, decision, justification));

        envoyer(message, "l'envoi de la notification de decision");
    }

    private void envoyer(SimpleMailMessage message, String contexte) {
        try {
            mailSender.send(message);
        } catch (MailException e) {
            throw new ExternalServiceException("Echec de " + contexte, e);
        }
    }
}
