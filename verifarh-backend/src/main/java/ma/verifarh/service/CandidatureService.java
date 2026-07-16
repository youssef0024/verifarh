package ma.verifarh.service;

import ma.verifarh.dto.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CandidatureService {

    CandidatureDto creer(String userId, CandidatureCreationDto dto);

    /** Verifie systematiquement l'ownership (candidature.user.id == userId) avant de retourner quoi que ce soit. */
    CandidatureDto getById(String candidatureId, String userId, boolean estAgent);

    List<CandidatureDto> listerMesCandidatures(String userId);

    PageResponseDto<CandidatureDto> listerParStatuts(List<String> statuts, int page, int taille);

    /** Vue d'ensemble back-office, toutes candidatures confondues (paginee). */
    PageResponseDto<CandidatureDto> listerToutes(int page, int taille);

    StatsDto statistiques();

    void uploaderDocument(String candidatureId, String userId, String typeDocument, MultipartFile fichier);

    CandidatureDto valider(String candidatureId, ValidationDto dto);

    /** Verifie l'ownership seul, utilise par la couche securite (@PreAuthorize) et par ChatController. */
    boolean estProprietaire(String candidatureId, String userId);
}
