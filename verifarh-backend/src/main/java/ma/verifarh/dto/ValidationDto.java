package ma.verifarh.dto;

import jakarta.validation.constraints.NotNull;
import ma.verifarh.entity.Candidature;

/** Decision manuelle d'un agent RH sur un dossier "a verifier". */
public record ValidationDto(@NotNull Candidature.Statut decision) {}
