package ma.verifarh.service;

import ma.verifarh.dto.LoginRequestDto;
import ma.verifarh.dto.LoginResponseDto;
import ma.verifarh.dto.RegisterRequestDto;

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
}
