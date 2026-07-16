package ma.verifarh.exception;

/** Levee quand FastAPI est injoignable ou renvoie une erreur inattendue. */
public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
