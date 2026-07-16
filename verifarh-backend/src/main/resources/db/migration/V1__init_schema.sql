-- =============================================================================
-- V1__init_schema.sql - Schema initial VerifaRH
--
-- Flyway execute ce fichier UNE SEULE FOIS, dans l'ordre de son numero de
-- version (V1, V2, V3...). Pour modifier le schema plus tard, ne JAMAIS
-- editer ce fichier - creer un nouveau V2__description.sql a la place.
-- C'est ce qui garantit que tous les environnements (dev, staging, prod)
-- appliquent exactement les memes changements, dans le meme ordre.
-- =============================================================================

CREATE TABLE users (
    id             VARCHAR(36) PRIMARY KEY,
    cin            VARCHAR(20) NOT NULL UNIQUE,
    nom            VARCHAR(100) NOT NULL,
    prenom         VARCHAR(100) NOT NULL,
    email          VARCHAR(255) NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    role           VARCHAR(30) NOT NULL DEFAULT 'CANDIDAT',
    actif          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_cin ON users(cin);

CREATE TABLE postes (
    id             VARCHAR(36) PRIMARY KEY,
    titre          VARCHAR(255) NOT NULL,
    niveau_requis  VARCHAR(30) NOT NULL,
    date_limite    TIMESTAMP,
    actif          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP NOT NULL DEFAULT now()
);

-- Table de collection @ElementCollection (Poste.specialitesAcceptees)
CREATE TABLE poste_specialites (
    poste_id   VARCHAR(36) NOT NULL REFERENCES postes(id) ON DELETE CASCADE,
    specialite VARCHAR(100) NOT NULL
);
CREATE INDEX idx_poste_specialites_poste ON poste_specialites(poste_id);

CREATE TABLE candidatures (
    id                 VARCHAR(36) PRIMARY KEY,
    user_id            VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    poste_id           VARCHAR(36) NOT NULL REFERENCES postes(id) ON DELETE CASCADE,
    statut             VARCHAR(30) NOT NULL DEFAULT 'EN_ATTENTE',
    score_global       DOUBLE PRECISION,
    justification      TEXT,
    justification_llm  TEXT,
    -- JSONB : stocke le resultat brut des 3 axes retourne par FastAPI.
    -- Choix acte : pas de MongoDB, JSONB suffit pour une structure stable.
    details_json       JSONB,
    duree_sec          DOUBLE PRECISION,
    created_at         TIMESTAMP NOT NULL DEFAULT now(),
    traite_at          TIMESTAMP
);
CREATE INDEX idx_candidatures_user ON candidatures(user_id);
CREATE INDEX idx_candidatures_poste ON candidatures(poste_id);
CREATE INDEX idx_candidatures_statut ON candidatures(statut);

CREATE TABLE documents (
    id              VARCHAR(36) PRIMARY KEY,
    candidature_id  VARCHAR(36) NOT NULL REFERENCES candidatures(id) ON DELETE CASCADE,
    type            VARCHAR(30) NOT NULL,
    -- Chemin RELATIF sur le volume Docker partage - jamais un chemin absolu
    -- systeme, et JAMAIS le contenu binaire du fichier lui-meme.
    chemin          VARCHAR(500) NOT NULL,
    checksum        VARCHAR(64),
    uploaded_at     TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX idx_documents_candidature ON documents(candidature_id);

-- Table de revocation des refresh tokens (complement a la blacklist Redis
-- des access tokens - voir JwtService.java pour la logique complete).
CREATE TABLE refresh_tokens (
    id           VARCHAR(36) PRIMARY KEY,
    user_id      VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash   VARCHAR(255) NOT NULL UNIQUE,
    expires_at   TIMESTAMP NOT NULL,
    revoked      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP NOT NULL DEFAULT now()
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_hash ON refresh_tokens(token_hash);
