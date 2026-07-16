package ma.verifarh.exception;

import java.time.Instant;
import java.util.List;

/** Format uniforme de toute reponse d'erreur de l'API - jamais de stack trace exposee au client. */
public record ErrorResponse(Instant horodatage, int statut, String message, List<String> details) {
    public ErrorResponse(int statut, String message) {
        this(Instant.now(), statut, message, List.of());
    }
    public ErrorResponse(int statut, String message, List<String> details) {
        this(Instant.now(), statut, message, details);
    }
}
