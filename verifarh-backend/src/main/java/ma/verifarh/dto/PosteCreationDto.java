package ma.verifarh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.time.Instant;
import java.util.List;

/** Donnees necessaires a un ADMIN pour ouvrir un nouveau poste au recrutement. */
public record PosteCreationDto(
        @NotBlank String titre,
        @NotBlank String niveauRequis,
        @NotEmpty List<String> specialitesAcceptees,
        Instant dateLimite
) {}
