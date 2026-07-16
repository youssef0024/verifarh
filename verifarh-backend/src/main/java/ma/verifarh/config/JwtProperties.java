package ma.verifarh.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Lie automatiquement les proprietes "verifarh.jwt.*" de application.properties
 * a cette classe typee - evite de parsemer le code de @Value("${...}") epars
 * et centralise toute la configuration JWT en un seul endroit modifiable.
 */
@ConfigurationProperties(prefix = "verifarh.jwt")
public record JwtProperties(
        String secret,
        long accessTokenExpirationMinutes,
        long refreshTokenExpirationDays
) {}
