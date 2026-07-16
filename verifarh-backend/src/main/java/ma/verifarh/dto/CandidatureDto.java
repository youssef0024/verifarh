package ma.verifarh.dto;

import java.time.Instant;
import java.util.List;

public record CandidatureDto(
        String id, UserDto candidat, PosteDto poste, String statut, Double scoreGlobal,
        String justification, String justificationLlm, DetailsDecisionDto details,
        Double dureeSec, Instant createdAt, Instant traiteAt, List<DocumentDto> documents
) {}
