package ma.verifarh.exception;

/** Levee quand une ressource demandee (candidature, document, poste...) n'existe pas. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
