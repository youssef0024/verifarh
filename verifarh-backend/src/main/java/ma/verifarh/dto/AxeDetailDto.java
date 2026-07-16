package ma.verifarh.dto;

import java.util.List;

/** Miroir d'un axe d'evaluation retourne par FastAPI (identite, conformite, declaratif). */
public record AxeDetailDto(Double score, List<EcartDto> ecarts, List<String> raisons, Boolean conforme) {}
