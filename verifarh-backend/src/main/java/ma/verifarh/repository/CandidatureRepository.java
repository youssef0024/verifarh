package ma.verifarh.repository;

import ma.verifarh.entity.Candidature;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidatureRepository extends JpaRepository<Candidature, String> {

    /**
     * Utilisé par le back-office agent (section 8.1 de la note de passation) :
     * liste des candidatures par statut, paginée pour éviter de charger
     * des milliers de lignes en mémoire.
     */
    Page<Candidature> findByStatut(Candidature.Statut statut, Pageable pageable);

    /**
     * Contrôle d'accès zero-trust : un candidat ne doit voir QUE ses propres
     * candidatures. Toujours filtrer par user.id, jamais retourner une
     * candidature sans vérifier ce lien en amont dans le service.
     */
    List<Candidature> findByUserId(String userId);

    long countByStatut(Candidature.Statut statut);
}
