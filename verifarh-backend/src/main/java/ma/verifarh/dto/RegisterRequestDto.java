package ma.verifarh.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Donnees envoyees pour creer un compte candidat. */
public record RegisterRequestDto(
        @NotBlank String cin,
        @NotBlank String nom,
        @NotBlank String prenom,
        @NotBlank @Email String email,
        @NotNull(message = "La date de naissance est obligatoire") LocalDate dateNaissance,
        @NotBlank @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caracteres") String password
) {}
