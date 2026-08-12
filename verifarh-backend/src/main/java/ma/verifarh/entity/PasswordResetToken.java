package ma.verifarh.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Code de reinitialisation de mot de passe (OTP a 8 chiffres, 2 minutes de
 * validite, 5 tentatives max). Meme principe que RefreshToken : on ne
 * persiste jamais le code en clair, seulement son hash SHA-256.
 */
@Entity
@Table(
        name = "password_reset_tokens",
        indexes = {
                @Index(name = "idx_password_reset_user", columnList = "user_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, length = 255)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean used = false;

    @Column(name = "attempts_failed", nullable = false)
    @Builder.Default
    private int attemptsFailed = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    private static final int TENTATIVES_MAX = 5;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    /** Vrai si le code est encore utilisable (non consomme, non expire, pas trop de tentatives ratees). */
    public boolean estValide() {
        return !used && attemptsFailed < TENTATIVES_MAX && expiresAt.isAfter(Instant.now());
    }
}
