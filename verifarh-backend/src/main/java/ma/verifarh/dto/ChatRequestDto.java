package ma.verifarh.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatRequestDto(@NotBlank String question) {}
