package ma.verifarh.service;

import ma.verifarh.dto.PosteCreationDto;
import ma.verifarh.dto.PosteDto;

import java.util.List;

public interface PosteService {
    List<PosteDto> listerOuverts();

    /** Reserve a un ADMIN - voir @PreAuthorize sur PosteController.creer(). */
    PosteDto creer(PosteCreationDto dto);

    /** Ferme un poste sans le supprimer (conserve l'historique des candidatures liees). */
    void fermer(String posteId);
}
