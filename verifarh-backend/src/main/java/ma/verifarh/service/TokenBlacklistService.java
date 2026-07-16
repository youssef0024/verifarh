package ma.verifarh.service;

/**
 * Isole l'acces a Redis pour la revocation immediate d'un access token.
 * Complement de RefreshTokenRepository (qui gere la revocation "de fond"
 * des sessions longues) - voir RefreshToken.java pour la justification
 * complete des deux mecanismes.
 */
public interface TokenBlacklistService {

    /** Place un token dans la liste noire pour la duree restante de sa validite. */
    void blacklister(String token, long ttlSecondes);

    /** Verifie si un token a ete revoque avant son expiration naturelle. */
    boolean estBlackliste(String token);
}
