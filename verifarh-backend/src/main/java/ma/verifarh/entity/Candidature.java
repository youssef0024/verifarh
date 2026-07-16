package ma.verifarh.entity;

import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Type;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Candidature d'un utilisateur à un poste, avec le résultat complet de
 * l'évaluation automatique produite par le microservice FastAPI (ocr-nlp-service).
 *
 * IMPORTANT (contrat REST — section 7.3 de la note de passation) :
 * Cette entité ne stocke JAMAIS le contenu binaire des documents. Les documents
 * associés (voir {@link Document}) référencent uniquement un chemin sur le
 * volume Docker partagé. Spring écrit les fichiers sur ce volume et transmet
 * les CHEMINS à FastAPI — jamais les images elles-mêmes.
 *
 * {@code detailsJson} stocke le résultat brut des 3 axes (identité, conformité,
 * déclaratif) retourné par FastAPI, en JSONB PostgreSQL — pas de MongoDB
 * (décision actée : structure stable, pas de besoin de schéma flexible).
 */
@Entity
@Table(
        name = "candidatures",
        indexes = {
                @Index(name = "idx_candidatures_user", columnList = "user_id"),
                @Index(name = "idx_candidatures_poste", columnList = "poste_id"),
                @Index(name = "idx_candidatures_statut", columnList = "statut")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "poste_id", nullable = false)
    private Poste poste;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private Statut statut = Statut.EN_ATTENTE;

    /**
     * Score global renvoyé par FastAPI (0.0 à 1.0), null tant que le
     * traitement asynchrone n'est pas terminé.
     */
    @Column(name = "score_global")
    private Double scoreGlobal;

    @Column(columnDefinition = "TEXT")
    private String justification;

    @Column(name = "justification_llm", columnDefinition = "TEXT")
    private String justificationLlm;

    /**
     * Résultat brut des 3 axes (axe_identite, axe_conformite, axe_declaratif)
     * tel que retourné par POST /process de FastAPI. Stocké en JSONB pour
     * conserver la structure complète sans dupliquer un schéma relationnel
     * qui devrait suivre chaque évolution du format Python.
     */
    @Type(JsonType.class)
    @Column(name = "details_json", columnDefinition = "jsonb")
    private String detailsJson;

    /**
     * Champs extraits par OCR sur chaque document (cin, diplome, cv), tels
     * que retournes par FastAPI. Necessaire au chatbot pour repondre sur le
     * contenu reel des documents (voir FastApiClientImpl.poserQuestion).
     */
    @Type(JsonType.class)
    @Column(name = "champs_extraits_json", columnDefinition = "jsonb")
    private String champsExtraitsJson;

    @Column(name = "duree_sec")
    private Double dureeSec;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "traite_at")
    private Instant traiteAt;

    @OneToMany(mappedBy = "candidature", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Document> documents = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    /**
     * Statuts du cycle de vie d'une candidature.
     *
     * EN_ATTENTE       : documents déposés, traitement asynchrone pas encore lancé.
     * EN_TRAITEMENT    : appel à FastAPI /process en cours (traitement async obligatoire,
     *                    voir section 7.2 de la note de passation — jamais d'appel bloquant).
     * VALIDE            : décision favorable automatique.
     * A_VERIFIER_MINEUR : écart mineur, validation manuelle recommandée mais pas bloquante.
     * A_VERIFIER_MAJEUR : écart majeur, validation manuelle obligatoire avant toute décision.
     * REJETE            : décision défavorable automatique (niveau, spécialité, ou fraude).
     * ERREUR            : échec technique du traitement (FastAPI indisponible, timeout...).
     */
    public enum Statut {
        EN_ATTENTE,
        EN_TRAITEMENT,
        VALIDE,
        A_VERIFIER_MINEUR,
        A_VERIFIER_MAJEUR,
        REJETE,
        ERREUR
    }
}
