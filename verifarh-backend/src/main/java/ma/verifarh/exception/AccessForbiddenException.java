package ma.verifarh.exception;

/**
 * Levee quand un utilisateur authentifie tente d'acceder a une ressource
 * qui ne lui appartient pas (ex: candidat A qui demande le dossier du
 * candidat B). C'est le coeur du controle zero-trust cote applicatif.
 */
public class AccessForbiddenException extends RuntimeException {
    public AccessForbiddenException(String message) {
        super(message);
    }
}
