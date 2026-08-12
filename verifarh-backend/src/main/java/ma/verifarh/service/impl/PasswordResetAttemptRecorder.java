package ma.verifarh.service.impl;

import ma.verifarh.repository.PasswordResetTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persiste l'incrementation d'une tentative echouee dans SA PROPRE
 * transaction (REQUIRES_NEW), independamment de la transaction appelante.
 *
 * Necessaire car AuthServiceImpl.reinitialiserMotDePasse() est @Transactional
 * et leve systematiquement AuthenticationFailedException en cas de code
 * incorrect : Spring effectue un ROLLBACK complet de la transaction sur
 * toute RuntimeException non interceptee, ce qui annulerait AUSSI
 * l'incrementation du compteur de tentatives - le rendant inefficace (meme
 * bug de fond que CandidatureFailureRecorder, meme remede).
 */
@Service
public class PasswordResetAttemptRecorder {

    private final PasswordResetTokenRepository passwordResetTokenRepository;

    public PasswordResetAttemptRecorder(PasswordResetTokenRepository passwordResetTokenRepository) {
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enregistrerTentativeEchouee(String tokenId) {
        passwordResetTokenRepository.findById(tokenId).ifPresent(token -> {
            token.setAttemptsFailed(token.getAttemptsFailed() + 1);
            passwordResetTokenRepository.save(token);
        });
    }
}
