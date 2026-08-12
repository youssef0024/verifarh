package ma.verifarh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequestDto(
        @NotBlank(message = "Le CIN est obligatoire") String cin,
        @NotBlank(message = "Le code est obligatoire")
        @Pattern(regexp = "\\d{8}", message = "Le code doit contenir exactement 8 chiffres") String code,
        @NotBlank(message = "Le nouveau mot de passe est obligatoire")
        @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caracteres") String nouveauMotDePasse
) {}
