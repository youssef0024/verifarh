package ma.verifarh.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * Compte utilisateur du système : candidat ou agent RH.
 *
 * SECURITE :
 * - {@code passwordHash} ne doit JAMAIS être sérialisé en JSON (voir DTO dédié).
 * - Le mot de passe en clair ne transite jamais au-delà de la couche service
 *   (hachage BCrypt appliqué avant persistance).
 */
@Entity
@Table(
        name = "users",
        indexes = {
                @Index(name = "idx_users_email", columnList = "email", unique = true)
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = "passwordHash") // ne jamais logger le hash, par précaution défensive
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    /**
     * Numero de CIN utilise comme identifiant de connexion (voir maquettes
     * front office deja validees). Unique, jamais modifiable une fois cree.
     */
    @NotBlank
    @Column(nullable = false, unique = true, length = 20)
    private String cin;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String nom;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String prenom;

    @NotBlank
    @Email
    @Column(nullable = false, unique = true, length = 255)
    private String email;

    /**
     * Declaree par le candidat a l'inscription - comparee par le microservice
     * OCR/NLP a la date extraite du CIN scanne (controle d'identite, voir
     * FastApiClientImpl.lancerTraitement).
     */
    @NotNull
    @Column(name = "date_naissance", nullable = false)
    private LocalDate dateNaissance;

    /**
     * Hash BCrypt du mot de passe. Ne jamais exposer ce champ dans un DTO de sortie.
     */
    @NotBlank
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private Role role = Role.CANDIDAT;

    /**
     * Compte actif ou désactivé (révocation administrative, sans suppression physique).
     * Un compte désactivé ne doit plus pouvoir se ré-authentifier, même avec un
     * refresh token valide — vérifié explicitement dans le service d'authentification.
     */
    @Column(nullable = false)
    @Builder.Default
    private boolean actif = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<Candidature> candidatures = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    /**
     * Rôles applicatifs. CANDIDAT ne peut voir que ses propres candidatures.
     * AGENT_RH peut consulter/traiter les candidatures pour les postes qu'il gère.
     * ADMIN a un accès complet, y compris la gestion des comptes et des postes.
     */
    public enum Role {
        CANDIDAT,
        AGENT_RH,
        ADMIN
    }
}
