package ma.verifarh.service.impl;

import ma.verifarh.entity.Document;
import ma.verifarh.exception.AccessForbiddenException;
import ma.verifarh.exception.ResourceNotFoundException;
import ma.verifarh.repository.DocumentRepository;
import ma.verifarh.service.DocumentAccessService;
import ma.verifarh.service.DocumentStorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Point UNIQUE de consultation d'un fichier document. Aucun autre endroit
 * du code ne doit lire un fichier directement - toujours passer par ici,
 * pour garantir que la verification d'acces est TOUJOURS faite avant la
 * lecture (jamais l'inverse).
 */
@Service
public class DocumentAccessServiceImpl implements DocumentAccessService {

    private final DocumentRepository documentRepository;
    private final DocumentStorageService documentStorageService;

    public DocumentAccessServiceImpl(DocumentRepository documentRepository,
                                      DocumentStorageService documentStorageService) {
        this.documentRepository = documentRepository;
        this.documentStorageService = documentStorageService;
    }

    @Override
    @Transactional(readOnly = true)
    public Resource lireAvecVerification(String documentId, String userId, boolean estAgent) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document introuvable"));

        boolean estProprietaire = document.getCandidature().getUser().getId().equals(userId);
        if (!estAgent && !estProprietaire) {
            throw new AccessForbiddenException("Ce document ne vous appartient pas");
        }

        return documentStorageService.lire(document);
    }
}
