package ma.verifarh.dto;

/**
 * Reponse de connexion. Remarque : PAS de refresh token ici - il est pose
 * directement en cookie httpOnly par le controller, jamais visible en
 * JavaScript cote frontend (protection contre le vol de token via XSS).
 */
public record LoginResponseDto(String accessToken, UserDto user) {}
