package ma.verifarh.service;

/**
 * Isole tout l'appel HTTP vers le microservice Python FastAPI. Spring ne
 * fait jamais d'OCR ni d'appel LLM lui-meme - il delegue entierement via
 * cette interface, qui est aussi le seul point a mocker dans les tests
 * unitaires du reste de l'application.
 */
public interface FastApiClient {

    /**
     * Declenche le traitement complet d'une candidature (OCR + NLP + decision).
     * Appelee de maniere ASYNCHRONE par CandidatureService - ne bloque jamais
     * la requete HTTP du candidat pendant les ~15 secondes de traitement reel.
     */
    void lancerTraitement(String candidatureId);

    /** Relaie une question au chatbot anti-hallucination, avec le dossier reel en contexte. */
    String poserQuestion(String candidatureId, String question);
}
