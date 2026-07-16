package ma.verifarh.dto;

import ma.verifarh.entity.User;

/**
 * Vue publique d'un utilisateur - remarque l'ABSENCE volontaire de
 * passwordHash. C'est tout l'interet du DTO : impossible d'exposer ce champ
 * par erreur puisqu'il n'existe simplement pas dans cette classe.
 */
public record UserDto(String id, String cin, String nom, String prenom, String email, String role) {

    /** Fabrique un UserDto a partir d'une entite - centralise la conversion en un seul endroit. */
    public static UserDto fromEntity(User user) {
        return new UserDto(
                user.getId(), user.getCin(), user.getNom(), user.getPrenom(),
                user.getEmail(), user.getRole().name()
        );
    }
}
