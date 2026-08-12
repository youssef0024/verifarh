package ma.verifarh.service.impl;

import ma.verifarh.config.DocumentsProperties;
import ma.verifarh.entity.Document;
import ma.verifarh.exception.ResourceNotFoundException;
import ma.verifarh.service.DocumentStorageService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Implementation disque du stockage. Utilise exclusivement java.nio.Path
 * (jamais de concatenation de String pour les chemins) pour rester
 * portable entre Windows (dev local) et Linux (conteneur Docker) - meme
 * principe de portabilite deja applique cote microservice Python.
 */
@Service
public class DocumentStorageServiceImpl implements DocumentStorageService {

    private final Path racineStockage;

    public DocumentStorageServiceImpl(DocumentsProperties proprietes) {
        this.racineStockage = Path.of(proprietes.storagePath());
    }

    @Override
    public Document sauvegarder(String candidatureId, Document.Type type, MultipartFile fichier) {
        try {
            return sauvegarder(candidatureId, type, fichier.getBytes(), fichier.getOriginalFilename());
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire le fichier envoye", e);
        }
    }

    @Override
    public Document sauvegarder(String candidatureId, Document.Type type, byte[] contenu, String nomFichierOriginal) {
        try {
            Path dossierCandidature = racineStockage.resolve(candidatureId);
            Files.createDirectories(dossierCandidature);

            String nomFichier = type.name().toLowerCase() + extensionDe(nomFichierOriginal);
            Path cheminComplet = dossierCandidature.resolve(nomFichier);

            // Ecrit le fichier ET calcule le checksum EN MEME TEMPS, en lisant
            // le flux une seule fois - evite de lire le fichier deux fois
            // (une fois pour l'ecriture, une fois pour le hash).
            String checksum = ecrireEtHacher(new ByteArrayInputStream(contenu), cheminComplet);

            // Chemin RELATIF stocke en base - jamais le chemin absolu du
            // systeme de fichiers, pour rester portable entre environnements.
            String cheminRelatif = candidatureId + "/" + nomFichier;

            return Document.builder()
                    .type(type)
                    .chemin(cheminRelatif)
                    .checksum(checksum)
                    .build();

        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'ecrire le document sur le volume partage", e);
        }
    }

    @Override
    public Resource lire(Document document) {
        Path chemin = racineStockage.resolve(document.getChemin());
        if (!Files.exists(chemin)) {
            throw new ResourceNotFoundException("Fichier introuvable sur le volume : " + document.getChemin());
        }
        return new FileSystemResource(chemin);
    }

    @Override
    public void supprimer(Document document) {
        try {
            Files.deleteIfExists(racineStockage.resolve(document.getChemin()));
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de supprimer l'ancien document sur le volume partage", e);
        }
    }

    private String extensionDe(String nomOriginal) {
        if (nomOriginal != null && nomOriginal.contains(".")) {
            return nomOriginal.substring(nomOriginal.lastIndexOf('.'));
        }
        return ".png"; // valeur par defaut raisonnable pour des images de documents
    }

    private String ecrireEtHacher(InputStream entree, Path destination) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (var sortie = Files.newOutputStream(destination);
                 var digestStream = new java.security.DigestInputStream(entree, digest)) {
                digestStream.transferTo(sortie);
            }
            return java.util.HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 non disponible sur cette JVM", e);
        }
    }
}
