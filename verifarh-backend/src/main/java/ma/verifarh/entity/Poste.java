package ma.verifarh.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Offre de poste publiée pour la fonction publique.
 *
 * Le champ {@code niveauRequis} et {@code specialitesAcceptees} sont transmis
 * tels quels au microservice Python (ocr-nlp-service) pour l'évaluation de
 * l'axe "conformité au poste" — les valeurs doivent rester cohérentes avec
 * le référentiel NIVEAUX / SPECIALITES du service Python (voir config/settings.py).
 */
@Entity
@Table(name = "postes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Poste {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @NotBlank
    @Column(nullable = false, length = 255)
    private String titre;

    /**
     * Doit correspondre à une clé connue du référentiel NIVEAUX côté Python
     * (ex: "BAC+3", "BAC+5", "BAC+5_ING").
     */
    @NotBlank
    @Column(name = "niveau_requis", nullable = false, length = 30)
    private String niveauRequis;

    /**
     * Liste des clés de spécialités acceptées (ex: "informatique", "marketing").
     * Stockée en colonne relationnelle dédiée plutôt qu'en tableau JSON brut,
     * pour permettre des requêtes de filtrage simples ("postes acceptant X").
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "poste_specialites",
            joinColumns = @JoinColumn(name = "poste_id")
    )
    @Column(name = "specialite", length = 100)
    @Builder.Default
    private List<String> specialitesAcceptees = new ArrayList<>();

    @Column(name = "date_limite")
    private Instant dateLimite;

    @Column(nullable = false)
    @Builder.Default
    private boolean actif = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "poste", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Candidature> candidatures = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }
}
