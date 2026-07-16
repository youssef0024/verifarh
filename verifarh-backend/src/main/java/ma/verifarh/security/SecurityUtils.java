package ma.verifarh.security;

import org.springframework.security.core.Authentication;

/** Petits helpers pour lire l'utilisateur courant depuis le contexte de securite, sans repeter cette logique dans chaque controller. */
public final class SecurityUtils {

    private SecurityUtils() {}

    public static String userId(Authentication authentication) {
        return authentication.getName();
    }

    public static boolean estAgent(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_AGENT_RH") || a.getAuthority().equals("ROLE_ADMIN"));
    }
}
