package ma.verifarh.dto;

/** Compteurs agreges pour le dashboard back-office (vue d'ensemble). */
public record StatsDto(
        long total, long enAttente, long enTraitement,
        long valide, long aVerifierMineur, long aVerifierMajeur, long rejete
) {}
