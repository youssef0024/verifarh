package ma.verifarh.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Cree une candidature "vide" (statut EN_ATTENTE). Les documents sont
 * uploades ensuite un par un via POST /api/candidatures/{id}/documents -
 * ce decoupage en 2 etapes permet d'afficher une progression cote frontend
 * (voir maquette front-office : slots de documents qui se remplissent un
 * par un) plutot que d'exiger les 4 fichiers en un seul appel monolithique.
 */
public record CandidatureCreationDto(@NotBlank String posteId) {}
