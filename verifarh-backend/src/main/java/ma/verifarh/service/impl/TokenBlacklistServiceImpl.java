package ma.verifarh.service.impl;

import ma.verifarh.service.TokenBlacklistService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Implementation Redis de la blacklist. Cle = "blacklist:jwt:{token}",
 * valeur arbitraire, avec un TTL EXACTEMENT egal a la duree de vie restante
 * du token - inutile de le garder en blacklist plus longtemps que sa
 * validite naturelle, Redis l'evince automatiquement.
 */
@Service
public class TokenBlacklistServiceImpl implements TokenBlacklistService {

    private static final String PREFIXE_CLE = "blacklist:jwt:";

    private final StringRedisTemplate redisTemplate;

    public TokenBlacklistServiceImpl(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void blacklister(String token, long ttlSecondes) {
        if (ttlSecondes <= 0) {
            return; // Token deja expire naturellement, inutile de le blacklister.
        }
        redisTemplate.opsForValue().set(PREFIXE_CLE + token, "revoque", Duration.ofSeconds(ttlSecondes));
    }

    @Override
    public boolean estBlackliste(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIXE_CLE + token));
    }
}
