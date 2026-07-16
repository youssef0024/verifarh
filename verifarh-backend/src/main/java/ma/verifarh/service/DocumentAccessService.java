package ma.verifarh.service;

import org.springframework.core.io.Resource;

public interface DocumentAccessService {

    /** Verifie les droits d'acces PUIS streame le fichier - jamais l'un sans l'autre. */
    Resource lireAvecVerification(String documentId, String userId, boolean estAgent);
}
