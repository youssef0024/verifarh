package ma.verifarh.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Miroir exact du JSON "details" retourne par POST /process de FastAPI.
 * @JsonProperty force le snake_case en sortie (axe_identite) pour rester
 * identique au contrat Python d'origine tout au long des 3 couches -
 * evite une conversion de casse silencieuse entre backend et frontend.
 */
public record DetailsDecisionDto(
        @JsonProperty("axe_identite") AxeDetailDto axeIdentite,
        @JsonProperty("axe_conformite") AxeDetailDto axeConformite,
        @JsonProperty("axe_declaratif") AxeDetailDto axeDeclaratif
) {}
