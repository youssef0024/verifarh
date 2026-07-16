package ma.verifarh.service.impl;

import ma.verifarh.entity.Candidature;
import ma.verifarh.repository.CandidatureRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persiste le statut ERREUR dans SA PROPRE transaction (REQUIRES_NEW),
 * independamment de la transaction appelante. Necessaire car
 * FastApiClientImpl.lancerTraitement() est @Transactional et rethrow
 * systematiquement en cas d'echec : sans cette transaction separee, le
 * rollback de la methode appelante annulerait AUSSI le passage a ERREUR,
 * laissant la candidature bloquee indefiniment en EN_TRAITEMENT.
 */
@Service
public class CandidatureFailureRecorder {

    private final CandidatureRepository candidatureRepository;

    public CandidatureFailureRecorder(CandidatureRepository candidatureRepository) {
        this.candidatureRepository = candidatureRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void marquerEchec(String candidatureId) {
        candidatureRepository.findById(candidatureId).ifPresent(c -> {
            c.setStatut(Candidature.Statut.ERREUR);
            candidatureRepository.save(c);
        });
    }
}
