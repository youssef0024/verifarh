package ma.verifarh.service;

import ma.verifarh.dto.ForgotPasswordRequestDto;
import ma.verifarh.dto.LoginRequestDto;
import ma.verifarh.dto.LoginResponseDto;
import ma.verifarh.dto.RegisterRequestDto;
import ma.verifarh.dto.ResetPasswordRequestDto;

public interface AuthService {

    /** Authentifie un utilisateur existant et ouvre une session (access + refresh token). */
    record ConnexionResultat(LoginResponseDto reponse, String refreshTokenBrut) {}
    ConnexionResultat login(LoginRequestDto dto);

    /**
     * Cree un compte et retourne directement une session active (evite au
     * candidat de devoir se reconnecter juste apres son inscription).
     * @return le refresh token brut (a poser en cookie httpOnly par le controller)
     *         accompagne de la reponse de connexion.
     */
    record InscriptionResultat(LoginResponseDto reponse, String refreshTokenBrut) {}
    InscriptionResultat inscrire(RegisterRequestDto dto);

    /** Renouvelle un access token a partir d'un refresh token encore valide (rotation incluse). */
    record RafraichissementResultat(LoginResponseDto reponse, String nouveauRefreshTokenBrut) {}
    RafraichissementResultat rafraichir(String refreshTokenBrut);

    /** Revoque la session courante : blackliste l'access token + invalide le refresh token. */
    void deconnexion(String accessToken, String refreshTokenBrut);

    /**
     * Demande l'envoi d'un code de reinitialisation (8 chiffres, 2 minutes de
     * validite). Ne leve JAMAIS d'exception si le CIN est inconnu - la reponse
     * cote controller reste generique dans tous les cas, pour ne jamais
     * reveler si un compte existe (meme principe que login()).
     */
    void demanderReinitialisationMotDePasse(ForgotPasswordRequestDto dto);

    /**
     * Verifie le code fourni et, s'il est valide, remplace le mot de passe.
     * Toutes les sessions actives (refresh tokens) sont revoquees.
     */
    void reinitialiserMotDePasse(ResetPasswordRequestDto dto);
}
