package ma.verifarh.exception;

/** CIN inconnu, mot de passe incorrect, ou compte desactive. */
public class AuthenticationFailedException extends RuntimeException {
    public AuthenticationFailedException(String message) {
        super(message);
    }
}
