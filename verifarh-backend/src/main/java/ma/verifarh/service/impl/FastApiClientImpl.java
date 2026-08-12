package ma.verifarh.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import ma.verifarh.config.DocumentsProperties;
import ma.verifarh.config.FastApiProperties;
import ma.verifarh.entity.Candidature;
import ma.verifarh.entity.Document;
import ma.verifarh.event.CandidatureDecisionEvent;
import ma.verifarh.exception.ExternalServiceException;
import ma.verifarh.repository.CandidatureRepository;
import ma.verifarh.repository.DocumentRepository;
import ma.verifarh.service.FastApiClient;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

/**
 * Client HTTP vers le microservice Python (ocr-nlp-service). C'est la SEULE
 * classe du backend qui sait que FastAPI existe - CandidatureService ne
 * connait que l'interface FastApiClient.
 *
 * CHOIX D'INTEGRATION IMPORTANT : on utilise l'endpoint /process/upload
 * (multipart, fichiers directement dans la requete) plutot qu'un hypothetique
 * /process base sur des chemins de fichiers. Raison : /process/upload est
 * l'endpoint DEJA VALIDE de bout en bout (teste avec succes sur un vrai
 * dossier DOS-1, decision VALIDE obtenue) - on privilegie la fiabilite
 * confirmee plutot qu'un contrat non teste. Spring relit simplement les
 * fichiers depuis le volume partage (qu'il vient d'y ecrire) et les renvoie
 * en multipart - le surcout est negligeable (fichiers de quelques Ko a Mo).
 *
 * A VERIFIER avant mise en production : le contrat exact de POST /chat
 * (champ "dossier") tel que defini dans api/schemas.py du microservice -
 * ce code envoie le JSON de decision reel dans ce champ, coherent avec le
 * comportement observe lors des tests manuels, mais a confirmer contre le
 * schema Pydantic reel.
 */
@Service
public class FastApiClientImpl implements FastApiClient {

    private final RestClient restClient;
    private final Path racineStockage;
    private final CandidatureRepository candidatureRepository;
    private final DocumentRepository documentRepository;
    private final ObjectMapper objectMapper;
    private final CandidatureFailureRecorder candidatureFailureRecorder;
    private final ApplicationEventPublisher eventPublisher;

    public FastApiClientImpl(FastApiProperties fastApiProperties,
                              DocumentsProperties documentsProperties,
                              CandidatureRepository candidatureRepository,
                              DocumentRepository documentRepository,
                              ObjectMapper objectMapper,
                              CandidatureFailureRecorder candidatureFailureRecorder,
                              ApplicationEventPublisher eventPublisher) {
        // HTTP/1.1 force : le client HTTP du JDK tente par defaut un upgrade
        // h2c (HTTP/2 en clair) via les en-tetes "Connection: Upgrade" /
        // "Upgrade: h2c" sur chaque requete. Uvicorn (serveur du microservice
        // Python) ne gere pas cette tentative correctement sur une requete
        // multipart : le corps n'est alors jamais parse (tous les champs
        // remontent "missing" cote FastAPI, meme quand ils sont bien envoyes).
        HttpClient httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        this.restClient = RestClient.builder()
                .baseUrl(fastApiProperties.baseUrl())
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
        this.racineStockage = Path.of(documentsProperties.storagePath());
        this.candidatureRepository = candidatureRepository;
        this.documentRepository = documentRepository;
        this.objectMapper = objectMapper;
        this.candidatureFailureRecorder = candidatureFailureRecorder;
        this.eventPublisher = eventPublisher;
    }

    @Override
    // Pool dedie "traitementExecutor" (voir AsyncConfig) - jamais partage avec
    // emailExecutor, pour qu'un SMTP lent ne puisse jamais retarder le
    // traitement des candidatures (et inversement).
    @Async("traitementExecutor")
    @Retryable(retryFor = Exception.class, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
    @Transactional
    public void lancerTraitement(String candidatureId) {
        Candidature candidature = candidatureRepository.findById(candidatureId)
                .orElseThrow(() -> new IllegalStateException("Candidature disparue avant traitement : " + candidatureId));
        List<Document> documents = documentRepository.findByCandidatureId(candidatureId);

        MultiValueMap<String, Object> corps = new LinkedMultiValueMap<>();
        corps.add("candidature_id", candidature.getId());
        corps.add("nom", candidature.getUser().getNom());
        corps.add("prenom", candidature.getUser().getPrenom());
        corps.add("cin", candidature.getUser().getCin());
        corps.add("date_naissance", candidature.getUser().getDateNaissance().toString());
        corps.add("poste_titre", candidature.getPoste().getTitre());
        corps.add("niveau_requis", candidature.getPoste().getNiveauRequis());
        corps.add("specialites", String.join(",", candidature.getPoste().getSpecialitesAcceptees()));

        for (Document doc : documents) {
            Path chemin = racineStockage.resolve(doc.getChemin());
            try {
                byte[] contenu = Files.readAllBytes(chemin);
                ByteArrayResource ressource = new ByteArrayResource(contenu) {
                    @Override
                    public String getFilename() {
                        return chemin.getFileName().toString();
                    }
                };
                corps.add(nomChampPour(doc.getType()), ressource);
            } catch (Exception e) {
                throw new ExternalServiceException("Impossible de lire le document " + doc.getType(), e);
            }
        }

        try {
            long debut = System.currentTimeMillis();
            // Content-Type volontairement NON fixe ici : pour un corps
            // MultiValueMap, Spring choisit lui-meme FormHttpMessageConverter
            // et genere l'en-tete "multipart/form-data; boundary=..." adapte.
            // Fixer MULTIPART_FORM_DATA explicitement ecraserait ce boundary,
            // empechant FastAPI de decouper la moindre partie du corps (tous
            // les champs remontaient alors "missing", meme candidature_id).
            String reponseJson = restClient.post()
                    .uri("/process/upload")
                    .body(corps)
                    .retrieve()
                    .body(String.class);

            appliquerDecision(candidature, reponseJson);
            candidature.setDureeSec((System.currentTimeMillis() - debut) / 1000.0);
            candidature.setTraiteAt(Instant.now());
            candidatureRepository.save(candidature);

            // Publie ICI (encore dans la transaction), mais le listener ne
            // s'execute qu'APRES son commit (@TransactionalEventListener,
            // AFTER_COMMIT) et sur un pool de threads separe (emailExecutor) -
            // voir CandidatureNotificationListener. L'envoi de l'email ne
            // peut donc jamais retarder ni faire echouer ce traitement.
            eventPublisher.publishEvent(new CandidatureDecisionEvent(
                    candidature.getId(),
                    candidature.getUser().getEmail(),
                    candidature.getUser().getPrenom(),
                    candidature.getPoste().getTitre(),
                    candidature.getStatut().name(),
                    candidature.getJustification()));

        } catch (Exception e) {
            // Transaction separee (REQUIRES_NEW) : la methode rethrow juste
            // apres, ce qui ferait autrement annuler ce changement de statut
            // par le rollback de CETTE transaction (@Transactional ci-dessus).
            candidatureFailureRecorder.marquerEchec(candidature.getId());
            throw new ExternalServiceException("Echec du traitement par le microservice OCR/NLP", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public String poserQuestion(String candidatureId, String question) {
        Candidature candidature = candidatureRepository.findById(candidatureId)
                .orElseThrow(() -> new IllegalStateException("Candidature introuvable : " + candidatureId));

        // Le contexte factuel transmis est le VRAI resultat stocke en base,
        // jamais une donnee saisie librement par le candidat - c'est ce qui
        // garantit que le chatbot ne peut pas halluciner (voir Phase 4).
        // "dossier" doit etre un objet JSON (Dict[str, Any] cote Pydantic,
        // voir schemas.py::ChatRequest) et non une chaine - construit ici a
        // partir des memes champs que ContextBuilder.construire() attend.
        record ChatRequestBody(String question, JsonNode dossier) {}
        ChatRequestBody corps = new ChatRequestBody(question, construireDossier(candidature));

        try {
            JsonNode reponse = restClient.post()
                    .uri("/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(corps)
                    .retrieve()
                    .body(JsonNode.class);
            return reponse != null && reponse.has("reponse") ? reponse.get("reponse").asText() : "";
        } catch (Exception e) {
            throw new ExternalServiceException("Le chatbot est temporairement indisponible", e);
        }
    }

    /**
     * Reconstitue le "dossier" attendu par ContextBuilder.construire() cote
     * Python (id, poste, decision, score_global, justification, details,
     * champs_extraits) a partir des champs persistes en base - jamais depuis
     * une saisie utilisateur (voir javadoc de poserQuestion).
     */
    private JsonNode construireDossier(Candidature candidature) {
        ObjectNode racine = objectMapper.createObjectNode();
        racine.put("id", candidature.getId());

        ObjectNode poste = racine.putObject("poste");
        poste.put("titre", candidature.getPoste().getTitre());
        poste.put("niveau_requis", candidature.getPoste().getNiveauRequis());
        ArrayNode specialites = poste.putArray("specialites_acceptees");
        candidature.getPoste().getSpecialitesAcceptees().forEach(specialites::add);

        racine.put("decision", candidature.getStatut().name());
        if (candidature.getScoreGlobal() != null) {
            racine.put("score_global", candidature.getScoreGlobal());
        }
        racine.put("justification", candidature.getJustification());
        racine.set("details", parserOuNull(candidature.getDetailsJson()));
        racine.set("champs_extraits", parserOuNull(candidature.getChampsExtraitsJson()));
        return racine;
    }

    private JsonNode parserOuNull(String json) {
        if (json == null || json.isBlank() || json.equals("null")) {
            return objectMapper.nullNode();
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            return objectMapper.nullNode();
        }
    }

    private String nomChampPour(Document.Type type) {
        return switch (type) {
            case CIN_RECTO -> "cin_recto";
            case CIN_VERSO -> "cin_verso";
            case DIPLOME -> "diplome";
            case CV -> "cv";
        };
    }

    /** Parse la reponse JSON de FastAPI et met a jour l'entite Candidature en consequence. */
    private void appliquerDecision(Candidature candidature, String reponseJson) throws Exception {
        JsonNode racine = objectMapper.readTree(reponseJson);

        String decision = racine.path("decision").asText("ERREUR");
        candidature.setStatut(mapperStatut(decision));
        candidature.setScoreGlobal(racine.path("score_global").asDouble(0));
        candidature.setJustification(racine.path("justification").asText(null));
        candidature.setJustificationLlm(racine.path("justification_llm").asText(null));
        // Le JSON complet des 3 axes est stocke tel quel en JSONB - pas de
        // parsing detaille necessaire ici, uniquement a la lecture (voir
        // CandidatureServiceImpl.versDto).
        candidature.setDetailsJson(racine.path("details").toString());
        candidature.setChampsExtraitsJson(racine.path("champs_extraits").toString());
    }

    private Candidature.Statut mapperStatut(String decisionFastApi) {
        return switch (decisionFastApi) {
            case "VALIDE" -> Candidature.Statut.VALIDE;
            case "A_VERIFIER_MINEUR" -> Candidature.Statut.A_VERIFIER_MINEUR;
            case "A_VERIFIER_MAJEUR" -> Candidature.Statut.A_VERIFIER_MAJEUR;
            case "REJETE_NIVEAU", "REJETE_SPECIALITE", "REJETE_FRAUDE", "REJETE" -> Candidature.Statut.REJETE;
            default -> Candidature.Statut.ERREUR;
        };
    }
}
