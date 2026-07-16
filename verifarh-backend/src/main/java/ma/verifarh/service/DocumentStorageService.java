package ma.verifarh.service;

import ma.verifarh.entity.Document;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Isole tout l'acces au volume Docker partage. C'est la SEULE classe du
 * projet qui touche au systeme de fichiers - si on migre un jour vers un
 * stockage objet (S3, MinIO), seul le contenu de l'implementation change,
 * aucune autre classe n'est impactee.
 */
public interface DocumentStorageService {

    /**
     * Ecrit le fichier sur le volume partage et calcule son empreinte SHA-256.
     * @return l'entite Document creee (pas encore persistee en base)
     */
    Document sauvegarder(String candidatureId, Document.Type type, MultipartFile fichier);

    /** Lit un document depuis le volume pour le servir en streaming au client autorise. */
    Resource lire(Document document);
}
