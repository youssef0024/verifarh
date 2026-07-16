package ma.verifarh.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Référence à un fichier document (CIN recto/verso, diplôme, CV) stocké sur
 * le volume Docker partagé entre Spring et le microservice FastAPI.
 *
 * SECURITE (zero-trust) :
 * - Ce champ {@code chemin} n'est JAMAIS exposé directement au client.
 * - Aucun contrôleur ne doit servir de fichier via un chemin statique
 *   (ex: /uploads/xxx.png). Le flux correct est :
 *     1. Client demande GET /documents/{id}
 *     2. Le service vérifie que candidature.user.id == utilisateur authentifié
 *     3. Spring seul lit le fichier depuis le volume et le retourne en streaming
 * - {@code checksum} (SHA-256) permet de détecter toute altération du fichier
 *   après upload — pertinent pour la détection de fraude documentaire, objet
 *   même du projet VerifaRH.
 */
@Entity
@Table(
        name = "documents",
        indexes = {
                @Index(name = "idx_documents_candidature", columnList = "candidature_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidature_id", nullable = false)
    private Candidature candidature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Type type;

    /**
     * Chemin relatif sur le volume Docker partagé (ex: "documents/{candidatureId}/cin_recto.png").
     * Jamais un chemin absolu système, pour rester portable entre environnements
     * (dev Windows natif / conteneur Linux) — cohérent avec la correction de
     * portabilité déjà appliquée côté microservice Python.
     */
    @NotBlank
    @Column(nullable = false, length = 500)
    private String chemin;

    /**
     * SHA-256 du contenu du fichier au moment de l'upload, pour détecter
     * toute altération ultérieure.
     */
    @Column(length = 64)
    private String checksum;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private Instant uploadedAt;

    @PrePersist
    protected void onCreate() {
        this.uploadedAt = Instant.now();
    }

    public enum Type {
        CIN_RECTO,
        CIN_VERSO,
        DIPLOME,
        CV
    }
}
