package ma.verifarh.dto;

import ma.verifarh.entity.Document;

import java.time.Instant;

/**
 * Remarque : PAS de champ "chemin" - le chemin physique sur le volume ne
 * doit jamais atteindre le frontend (principe zero-trust). Pour consulter
 * un document, le frontend appelle GET /api/documents/{id} qui verifie les
 * droits puis streame le fichier - il ne manipule jamais le chemin lui-meme.
 */
public record DocumentDto(String id, String type, Instant uploadedAt) {
    public static DocumentDto fromEntity(Document document) {
        return new DocumentDto(document.getId(), document.getType().name(), document.getUploadedAt());
    }
}
