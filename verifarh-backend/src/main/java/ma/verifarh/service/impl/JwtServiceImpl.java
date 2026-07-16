package ma.verifarh.service.impl;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import ma.verifarh.config.JwtProperties;
import ma.verifarh.entity.User;
import ma.verifarh.service.JwtService;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Implementation concrete de JwtService, basee sur la librairie jjwt.
 * C'est la SEULE classe du projet qui importe directement jjwt - si on
 * change un jour de librairie JWT, seul ce fichier est modifie.
 */
@Service
public class JwtServiceImpl implements JwtService {

    private final SecretKey cle;
    private final long expirationMinutes;

    public JwtServiceImpl(JwtProperties proprietes) {
        if (proprietes.secret() == null || proprietes.secret().isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET n'est pas defini - verifiez la variable d'environnement. " +
                    "Ne JAMAIS demarrer l'application avec un secret vide en production."
            );
        }
        // La cle doit faire au moins 256 bits (32 caracteres) pour HS256.
        this.cle = Keys.hmacShaKeyFor(proprietes.secret().getBytes(StandardCharsets.UTF_8));
        this.expirationMinutes = proprietes.accessTokenExpirationMinutes();
    }

    @Override
    public String genererAccessToken(User user) {
        Instant maintenant = Instant.now();
        return Jwts.builder()
                .subject(user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(maintenant))
                .expiration(Date.from(maintenant.plusSeconds(expirationMinutes * 60)))
                .signWith(cle)
                .compact();
    }

    @Override
    public String extraireUserId(String token) {
        return parseClaims(token).getSubject();
    }

    @Override
    public String extraireRole(String token) {
        return parseClaims(token).get("role", String.class);
    }

    @Override
    public boolean estValide(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (Exception e) {
            // Signature invalide, token malforme, ou expire -> jamais valide.
            return false;
        }
    }

    @Override
    public long dureeRestanteSecondes(String token) {
        try {
            Date expiration = parseClaims(token).getExpiration();
            long restant = (expiration.getTime() - System.currentTimeMillis()) / 1000;
            return Math.max(restant, 0);
        } catch (ExpiredJwtException e) {
            return 0;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser().verifyWith(cle).build().parseSignedClaims(token).getPayload();
    }
}
