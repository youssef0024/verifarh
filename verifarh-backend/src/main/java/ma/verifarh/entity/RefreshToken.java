package ma.verifarh.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Refresh token revocable, stocke en base (complement de la blacklist Redis
 * qui gere la revocation IMMEDIATE des access tokens).
 *
 * Pourquoi les deux mecanismes cohabitent (decision architecturale) :
 * - Le refresh token (ici) a une longue duree de vie (7 jours) et permet de
 *   savoir a tout moment si une session est encore valide "de fond".
 * - La blacklist Redis (voir TokenBlacklistServiceImpl) gere la revocation
 *   URGENTE d'un access token deja emis (ex: logout explicite, compromission
 *   detectee) sans attendre les 15 minutes d'expiration naturelle.
 *
 * SECURITE : on ne stocke jamais le refresh token en clair, seulement son
 * hash SHA-256 (tokenHash) - meme un acces a la base ne permet pas de voler
 * une session active.
 */
@Entity
@Table(
        name = "refresh_tokens",
        indexes = {
                @Index(name = "idx_refresh_tokens_user", columnList = "user_id"),
                @Index(name = "idx_refresh_tokens_hash", columnList = "token_hash", unique = true)
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 255)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean revoked = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    /** Vrai si le token est encore utilisable (ni revoque, ni expire). */
    public boolean estValide() {
        return !revoked && expiresAt.isAfter(Instant.now());
    }
}
