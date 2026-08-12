package ma.verifarh.event;

import ma.verifarh.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Ecoute CandidatureDecisionEvent et envoie la notification par email, de
 * maniere totalement decouplee du traitement de la candidature :
 *
 * - @TransactionalEventListener(AFTER_COMMIT) : l'email n'est envoye QUE si
 *   la transaction qui a persiste la decision a reellement commit - un
 *   rollback (ex: exception plus tard dans le meme appel) n'envoie jamais
 *   d'email pour une decision qui n'existe pas vraiment en base.
 * - @Async("emailExecutor") : execute sur le pool dedie aux emails (voir
 *   AsyncConfig), jamais sur traitementExecutor - un SMTP lent ne ralentit
 *   donc jamais le traitement d'une autre candidature.
 * - Toute exception ici (SMTP injoignable, etc.) est deliberement avalee
 *   (juste loggee) : un email de notification qui echoue ne doit jamais
 *   faire remonter d'erreur vers un flux qui, de toute facon, est deja
 *   termine et commit a ce stade.
 */
@Component
public class CandidatureNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(CandidatureNotificationListener.class);

    private final EmailService emailService;

    public CandidatureNotificationListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @Async("emailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void surDecisionCandidature(CandidatureDecisionEvent event) {
        try {
            emailService.envoyerNotificationDecision(
                    event.emailDestinataire(), event.prenomDestinataire(),
                    event.posteTitre(), event.decision(), event.justification());
        } catch (Exception e) {
            log.warn("Echec de l'envoi de la notification de decision pour la candidature {}",
                    event.candidatureId(), e);
        }
    }
}
