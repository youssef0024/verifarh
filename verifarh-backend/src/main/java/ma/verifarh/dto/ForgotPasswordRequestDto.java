package ma.verifarh.dto;

import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequestDto(
        @NotBlank(message = "Le CIN est obligatoire") String cin
) {}
