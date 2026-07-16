package ma.verifarh.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Donnees envoyees par le candidat pour se connecter.
 * "record" Java : classe immuable generee automatiquement (equals, hashCode,
 * toString, getters) - ideal pour un DTO qui ne fait que transporter des
 * donnees, sans logique.
 */
public record LoginRequestDto(
        @NotBlank(message = "Le CIN est obligatoire") String cin,
        @NotBlank(message = "Le mot de passe est obligatoire") String password
) {}
