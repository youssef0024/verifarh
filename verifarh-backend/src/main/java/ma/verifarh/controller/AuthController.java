package ma.verifarh.controller;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import ma.verifarh.dto.ForgotPasswordRequestDto;
import ma.verifarh.dto.LoginRequestDto;
import ma.verifarh.dto.LoginResponseDto;
import ma.verifarh.dto.RegisterRequestDto;
import ma.verifarh.dto.ResetPasswordRequestDto;
import ma.verifarh.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints d'authentification. Le refresh token n'apparait JAMAIS dans le
 * corps JSON des reponses - il est pose en cookie httpOnly, invisible pour
 * le JavaScript du frontend (protection contre le vol de token via une
 * faille XSS eventuelle).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String COOKIE_REFRESH = "refresh_token";
    private static final int REFRESH_MAX_AGE_SECONDES = 7 * 24 * 3600;

    private final AuthService authService;

    @Value("${verifarh.cookie.secure}")
    private boolean cookieSecure;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<LoginResponseDto> register(@Valid @RequestBody RegisterRequestDto dto,
                                                       HttpServletResponse response) {
        var resultat = authService.inscrire(dto);
        poserCookieRefresh(response, resultat.refreshTokenBrut());
        return ResponseEntity.ok(resultat.reponse());
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto dto,
                                                    HttpServletResponse response) {
        var resultat = authService.login(dto);
        poserCookieRefresh(response, resultat.refreshTokenBrut());
        return ResponseEntity.ok(resultat.reponse());
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponseDto> refresh(HttpServletRequest request, HttpServletResponse response) {
        String refreshTokenBrut = lireCookieRefresh(request);
        var resultat = authService.rafraichir(refreshTokenBrut);
        poserCookieRefresh(response, resultat.nouveauRefreshTokenBrut());
        return ResponseEntity.ok(resultat.reponse());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String authHeader,
                                        HttpServletRequest request, HttpServletResponse response) {
        String accessToken = (authHeader != null && authHeader.startsWith("Bearer ")) ? authHeader.substring(7) : null;
        authService.deconnexion(accessToken, lireCookieRefresh(request));
        supprimerCookieRefresh(response);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequestDto dto) {
        // Reponse volontairement identique que le CIN existe ou non - voir
        // AuthServiceImpl.demanderReinitialisationMotDePasse (anti-enumeration).
        authService.demanderReinitialisationMotDePasse(dto);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequestDto dto) {
        authService.reinitialiserMotDePasse(dto);
        return ResponseEntity.noContent().build();
    }

    private void poserCookieRefresh(HttpServletResponse response, String valeur) {
        Cookie cookie = new Cookie(COOKIE_REFRESH, valeur);
        cookie.setHttpOnly(true);        // inaccessible en JavaScript
        cookie.setSecure(cookieSecure);  // HTTPS uniquement quand un TLS termine devant (voir verifarh.cookie.secure)
        cookie.setPath("/api/auth");
        cookie.setMaxAge(REFRESH_MAX_AGE_SECONDES);
        cookie.setAttribute("SameSite", "Strict");
        response.addCookie(cookie);
    }

    private void supprimerCookieRefresh(HttpServletResponse response) {
        Cookie cookie = new Cookie(COOKIE_REFRESH, "");
        cookie.setHttpOnly(true);
        cookie.setPath("/api/auth");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }

    private String lireCookieRefresh(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_REFRESH.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }
}
