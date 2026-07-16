package ma.verifarh.dto;

import ma.verifarh.entity.Poste;

import java.time.Instant;
import java.util.List;

public record PosteDto(
        String id, String titre, String niveauRequis,
        List<String> specialitesAcceptees, Instant dateLimite, boolean actif
) {
    public static PosteDto fromEntity(Poste poste) {
        return new PosteDto(
                poste.getId(), poste.getTitre(), poste.getNiveauRequis(),
                poste.getSpecialitesAcceptees(), poste.getDateLimite(), poste.isActif()
        );
    }
}
