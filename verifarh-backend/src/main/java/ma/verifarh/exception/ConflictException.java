package ma.verifarh.exception;

/** CIN ou email deja utilise a l'inscription. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
