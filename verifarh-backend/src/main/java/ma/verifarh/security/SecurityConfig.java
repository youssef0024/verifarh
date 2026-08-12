package ma.verifarh.security;

import jakarta.servlet.http.HttpServletResponse;
import ma.verifarh.config.JwtProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Chaine de securite principale. Principes zero-trust appliques :
 * - CSRF desactive : legitime seulement parce que l'API est stateless
 *   (aucune session serveur, JWT uniquement) - jamais desactiver CSRF sur
 *   une API qui utiliserait des cookies de session classiques.
 * - Aucune session HTTP creee (STATELESS) - chaque requete s'authentifie
 *   seule via son token, le serveur ne "retient" jamais qui est connecte.
 * - Toute route est refusee par defaut (.anyRequest().authenticated()) sauf
 *   celles explicitement whitelistees - jamais l'inverse.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // active @PreAuthorize sur les methodes des controllers/services
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Value("${verifarh.cors.allowed-origins}")
    private String corsAllowedOrigins;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt : fonction de hachage lente par conception (facteur de cout
        // reglable), specifiquement concue pour les mots de passe - jamais
        // utiliser MD5/SHA seuls pour un mot de passe (trop rapides, donc
        // vulnerables au brute-force).
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Par defaut, Spring Security renvoie 403 (Http403ForbiddenEntryPoint)
                // pour une requete non authentifiee, ce qui empeche le frontend de
                // distinguer "token absent/expire" (401, doit declencher un refresh)
                // de "authentifie mais role insuffisant" (403, reste tel quel via
                // le AccessDeniedHandler par defaut, non modifie ici).
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) ->
                                response.sendError(HttpServletResponse.SC_UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        // Routes publiques - whitelist explicite, tout le reste est ferme par defaut.
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/refresh",
                                "/api/auth/forgot-password", "/api/auth/reset-password").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/postes").permitAll()
                        .requestMatchers("/actuator/health").permitAll()
                        // Back-office : reserve aux agents RH et administrateurs.
                        .requestMatchers("/api/candidatures/statuts/**").hasAnyRole("AGENT_RH", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/candidatures/*/validation").hasAnyRole("AGENT_RH", "ADMIN")
                        // Tout le reste necessite une authentification valide.
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // Liste blanche explicite d'origines - jamais de wildcard "*" en
        // production, cela permettrait a n'importe quel site web de faire
        // des requetes authentifiees vers cette API au nom de l'utilisateur.
        configuration.setAllowedOrigins(List.of(corsAllowedOrigins.split(",")));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true); // necessaire pour que le cookie refresh token soit envoye
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
