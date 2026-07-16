package ma.verifarh.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.verifarh.service.JwtService;
import ma.verifarh.service.TokenBlacklistService;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * S'execute sur CHAQUE requete entrante. Trois verifications dans l'ordre :
 * 1. Le token est-il present et bien forme ?
 * 2. A-t-il ete revoque (blacklist Redis) ? -> verifie AVANT la validite
 *    cryptographique, pour rejeter vite les tokens explicitement compromis.
 * 3. Est-il cryptographiquement valide (signature + expiration) ?
 * Si les 3 passent, l'utilisateur est place dans le SecurityContext -
 * les controllers peuvent ensuite utiliser @PreAuthorize en toute confiance.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TokenBlacklistService blacklistService;

    public JwtAuthFilter(JwtService jwtService, TokenBlacklistService blacklistService) {
        this.jwtService = jwtService;
        this.blacklistService = blacklistService;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response); // pas de token -> requete anonyme, la config d'autorisation decide
            return;
        }

        String token = authHeader.substring(7);

        if (blacklistService.estBlackliste(token)) {
            filterChain.doFilter(request, response); // token revoque -> traite comme anonyme, jamais authentifie
            return;
        }

        if (jwtService.estValide(token)) {
            String userId = jwtService.extraireUserId(token);
            String role = jwtService.extraireRole(token);
            // "ROLE_" + role permet a hasRole("AGENT_RH") de fonctionner dans
            // les annotations @PreAuthorize des controllers (convention Spring Security).
            var authentication = new UsernamePasswordAuthenticationToken(
                    userId, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}
