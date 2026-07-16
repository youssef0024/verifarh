package ma.verifarh.dto;

/**
 * Un ecart d'identite detecte entre la CIN et un autre document (voir
 * identity_evaluator.py::_ecart du microservice Python - meme structure).
 */
public record EcartDto(String source, String champ, String cin, String valeur, Double score, String gravite) {}
