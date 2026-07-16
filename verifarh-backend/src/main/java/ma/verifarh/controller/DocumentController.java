package ma.verifarh.controller;

import ma.verifarh.security.SecurityUtils;
import ma.verifarh.service.DocumentAccessService;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Sert un fichier en streaming - JAMAIS un chemin brut expose au client.
 * C'est l'unique porte d'entree pour consulter un document, avec
 * verification d'acces systematique avant toute lecture (voir
 * DocumentAccessServiceImpl).
 */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentAccessService documentAccessService;

    public DocumentController(DocumentAccessService documentAccessService) {
        this.documentAccessService = documentAccessService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Resource> getById(@PathVariable String id, Authentication authentication) {
        Resource resource = documentAccessService.lireAvecVerification(
                id, SecurityUtils.userId(authentication), SecurityUtils.estAgent(authentication)
        );
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(resource);
    }
}
