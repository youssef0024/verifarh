package ma.verifarh.service;

import ma.verifarh.entity.User;

/**
 * Isole toute la logique cryptographique liee aux JWT. Aucune autre classe
 * du projet ne doit manipuler directement une librairie JWT - tout passe
 * par cette interface, ce qui permet de changer d'algorithme de signature
 * ou de librairie sans toucher au reste du code (Dependency Inversion).
 */
public interface JwtService {

    /** Genere un access token de courte duree (15 min par defaut) signe pour cet utilisateur. */
    String genererAccessToken(User user);

    /** Extrait l'identifiant utilisateur contenu dans un token, sans le valider completement. */
    String extraireUserId(String token);

    /** Extrait le role (CANDIDAT, AGENT_RH, ADMIN) contenu dans le token. */
    String extraireRole(String token);

    /** Verifie la signature ET l'expiration du token. */
    boolean estValide(String token);

    /** Duree de vie restante du token en secondes - utile pour calibrer le TTL de la blacklist Redis. */
    long dureeRestanteSecondes(String token);
}
