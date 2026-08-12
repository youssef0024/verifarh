package ma.verifarh.event;

/**
 * Publie quand une candidature vient de recevoir sa decision finale (voir
 * FastApiClientImpl.lancerTraitement). Transporte des donnees deja extraites
 * (pas l'entite JPA elle-meme) : le listener s'execute de maniere asynchrone
 * APRES la fin de la transaction (voir CandidatureNotificationListener), sur
 * un thread distinct - acceder a des associations lazy de l'entite a ce
 * moment-la leverait une LazyInitializationException (session Hibernate deja
 * fermee).
 */
public record CandidatureDecisionEvent(
        String candidatureId,
        String emailDestinataire,
        String prenomDestinataire,
        String posteTitre,
        String decision,
        String justification
) {}
