package ma.verifarh.service;

import ma.verifarh.entity.User;

public interface EmailService {

    /** Envoie le code de reinitialisation de mot de passe (8 chiffres) par email. */
    void envoyerCodeReinitialisation(User destinataire, String code);

    /**
     * Envoie une notification de decision de candidature (VALIDE/REJETE/...)
     * par email. Prend des champs deja extraits (pas l'entite User) car
     * l'appelant typique (CandidatureNotificationListener) recoit ces
     * donnees via un evenement, hors de toute session Hibernate active.
     */
    void envoyerNotificationDecision(String emailDestinataire, String prenomDestinataire,
                                      String posteTitre, String decision, String justification);
}
