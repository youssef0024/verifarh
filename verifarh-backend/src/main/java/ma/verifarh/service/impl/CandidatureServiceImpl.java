package ma.verifarh.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ma.verifarh.dto.*;
import ma.verifarh.entity.Candidature;
import ma.verifarh.entity.Document;
import ma.verifarh.entity.Poste;
import ma.verifarh.entity.User;
import ma.verifarh.exception.AccessForbiddenException;
import ma.verifarh.exception.ResourceNotFoundException;
import ma.verifarh.repository.CandidatureRepository;
import ma.verifarh.repository.DocumentRepository;
import ma.verifarh.repository.PosteRepository;
import ma.verifarh.repository.UserRepository;
import ma.verifarh.service.CandidatureService;
import ma.verifarh.service.DocumentStorageService;
import ma.verifarh.service.FastApiClient;
import ma.verifarh.service.PdfConversionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Coeur metier du parcours candidature. Toute verification d'ownership
 * (le candidat A ne doit jamais voir le dossier du candidat B) est
 * concentree ici - AUCUN controller ne doit faire cette verification
 * lui-meme, pour eviter qu'elle soit oubliee sur un futur endpoint.
 */
@Service
public class CandidatureServiceImpl implements CandidatureService {

    private static final List<Document.Type> TYPES_REQUIS =
            List.of(Document.Type.CIN_RECTO, Document.Type.CIN_VERSO, Document.Type.DIPLOME, Document.Type.CV);

    private final CandidatureRepository candidatureRepository;
    private final DocumentRepository documentRepository;
    private final PosteRepository posteRepository;
    private final UserRepository userRepository;
    private final DocumentStorageService documentStorageService;
    private final PdfConversionService pdfConversionService;
    private final FastApiClient fastApiClient;
    private final ObjectMapper objectMapper;

    public CandidatureServiceImpl(CandidatureRepository candidatureRepository,
                                   DocumentRepository documentRepository,
                                   PosteRepository posteRepository,
                                   UserRepository userRepository,
                                   DocumentStorageService documentStorageService,
                                   PdfConversionService pdfConversionService,
                                   FastApiClient fastApiClient,
                                   ObjectMapper objectMapper) {
        this.candidatureRepository = candidatureRepository;
        this.documentRepository = documentRepository;
        this.posteRepository = posteRepository;
        this.userRepository = userRepository;
        this.documentStorageService = documentStorageService;
        this.pdfConversionService = pdfConversionService;
        this.fastApiClient = fastApiClient;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public CandidatureDto creer(String userId, CandidatureCreationDto dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        Poste poste = posteRepository.findById(dto.posteId())
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable"));

        Candidature candidature = Candidature.builder()
                .user(user)
                .poste(poste)
                .statut(Candidature.Statut.EN_ATTENTE)
                .build();
        candidature = candidatureRepository.save(candidature);

        return versDto(candidature);
    }

    @Override
    @Transactional(readOnly = true)
    public CandidatureDto getById(String candidatureId, String userId, boolean estAgent) {
        Candidature candidature = trouverOuLever(candidatureId);
        verifierAcces(candidature, userId, estAgent);
        return versDto(candidature);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidatureDto> listerMesCandidatures(String userId) {
        return candidatureRepository.findByUserId(userId).stream().map(this::versDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<CandidatureDto> listerParStatuts(List<String> statuts, int page, int taille) {
        // Simplification : une seule requete par statut est faite ici pour
        // rester lisible ; pour un vrai filtre multi-statuts en une requete,
        // ajouter une methode @Query dediee dans CandidatureRepository.
        Candidature.Statut premierStatut = Candidature.Statut.valueOf(statuts.get(0));
        Page<Candidature> resultat = candidatureRepository.findByStatut(premierStatut, PageRequest.of(page, taille));
        return PageResponseDto.fromPage(resultat.map(this::versDto));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDto<CandidatureDto> listerToutes(int page, int taille) {
        Page<Candidature> resultat = candidatureRepository.findAll(
                PageRequest.of(page, taille, org.springframework.data.domain.Sort.by("createdAt").descending())
        );
        return PageResponseDto.fromPage(resultat.map(this::versDto));
    }

    @Override
    public StatsDto statistiques() {
        return new StatsDto(
                candidatureRepository.count(),
                candidatureRepository.countByStatut(Candidature.Statut.EN_ATTENTE),
                candidatureRepository.countByStatut(Candidature.Statut.EN_TRAITEMENT),
                candidatureRepository.countByStatut(Candidature.Statut.VALIDE),
                candidatureRepository.countByStatut(Candidature.Statut.A_VERIFIER_MINEUR),
                candidatureRepository.countByStatut(Candidature.Statut.A_VERIFIER_MAJEUR),
                candidatureRepository.countByStatut(Candidature.Statut.REJETE)
        );
    }

    @Override
    @Transactional
    public void uploaderDocument(String candidatureId, String userId, String typeDocument, MultipartFile fichier) {
        Candidature candidature = trouverOuLever(candidatureId);
        verifierAcces(candidature, userId, false);

        Document.Type type = Document.Type.valueOf(typeDocument);

        if (MediaType.APPLICATION_PDF_VALUE.equals(fichier.getContentType())) {
            traiterUploadPdf(candidature, type, fichier);
        } else {
            remplacerDocument(candidature, type, documentStorageService.sauvegarder(candidatureId, type, fichier));
        }

        declencherTraitementSiComplet(candidature);
    }

    /**
     * Un candidat peut deposer sa CIN en 2 pages (recto-verso, ordre non
     * garanti selon comment il scanne) ou en 1 seule page combinant les deux
     * faces. La robustesse a l'ORDRE des pages est geree cote microservice
     * Python (extraction par reconnaissance de libelle, jamais par position -
     * voir extractors/cin_extractor.py) : ici, on se contente d'affecter les
     * pages aux slots de stockage sans tenter de deviner laquelle est
     * "vraiment" le recto.
     */
    private void traiterUploadPdf(Candidature candidature, Document.Type typeSlot, MultipartFile fichierPdf) {
        List<byte[]> pages = pdfConversionService.convertirEnImages(fichierPdf);
        String candidatureId = candidature.getId();

        if (typeSlot != Document.Type.CIN_RECTO) {
            // DIPLOME, CV : seule la premiere page est exploitee.
            Document document = documentStorageService.sauvegarder(candidatureId, typeSlot, pages.get(0), "page.png");
            remplacerDocument(candidature, typeSlot, document);
            return;
        }

        if (pages.size() >= 2) {
            Document recto = documentStorageService.sauvegarder(candidatureId, Document.Type.CIN_RECTO, pages.get(0), "page1.png");
            Document verso = documentStorageService.sauvegarder(candidatureId, Document.Type.CIN_VERSO, pages.get(1), "page2.png");
            remplacerDocument(candidature, Document.Type.CIN_RECTO, recto);
            remplacerDocument(candidature, Document.Type.CIN_VERSO, verso);
        } else {
            // PDF a une seule page combinant les deux faces : la meme image
            // est enregistree comme recto ET comme verso (2 entites Document
            // distinctes, contenu identique) - le microservice fusionne de
            // toute facon le texte OCR des deux avant d'en extraire les champs.
            byte[] pageUnique = pages.get(0);
            Document recto = documentStorageService.sauvegarder(candidatureId, Document.Type.CIN_RECTO, pageUnique, "page1.png");
            Document verso = documentStorageService.sauvegarder(candidatureId, Document.Type.CIN_VERSO, pageUnique, "page1.png");
            remplacerDocument(candidature, Document.Type.CIN_RECTO, recto);
            remplacerDocument(candidature, Document.Type.CIN_VERSO, verso);
        }
    }

    /** Enregistre un document, en supprimant d'abord un eventuel document existant du meme type (redepot). */
    private void remplacerDocument(Candidature candidature, Document.Type type, Document nouveauDocument) {
        documentRepository.findByCandidatureIdAndType(candidature.getId(), type).forEach(existant -> {
            documentStorageService.supprimer(existant);
            documentRepository.delete(existant);
        });
        nouveauDocument.setCandidature(candidature);
        documentRepository.save(nouveauDocument);
    }

    /** Bascule en EN_TRAITEMENT et declenche le pipeline OCR/LLM des que les 4 documents requis sont presents. */
    private void declencherTraitementSiComplet(Candidature candidature) {
        List<Document> documentsExistants = documentRepository.findByCandidatureId(candidature.getId());
        boolean complet = TYPES_REQUIS.stream()
                .allMatch(t -> documentsExistants.stream().anyMatch(d -> d.getType() == t));

        if (complet && candidature.getStatut() == Candidature.Statut.EN_ATTENTE) {
            candidature.setStatut(Candidature.Statut.EN_TRAITEMENT);
            candidatureRepository.save(candidature);
            // Appel ASYNCHRONE - la methode retourne immediatement, le
            // traitement reel (~15s) se passe sur un thread separe.
            fastApiClient.lancerTraitement(candidature.getId());
        }
    }

    @Override
    @Transactional
    public CandidatureDto valider(String candidatureId, ValidationDto dto) {
        Candidature candidature = trouverOuLever(candidatureId);
        candidature.setStatut(dto.decision());
        candidature = candidatureRepository.save(candidature);
        return versDto(candidature);
    }

    @Override
    public boolean estProprietaire(String candidatureId, String userId) {
        return candidatureRepository.findById(candidatureId)
                .map(c -> c.getUser().getId().equals(userId))
                .orElse(false);
    }

    private Candidature trouverOuLever(String id) {
        return candidatureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
    }

    /** Un candidat ne voit que SES dossiers ; un agent RH voit tout. Coeur du controle zero-trust. */
    private void verifierAcces(Candidature candidature, String userId, boolean estAgent) {
        if (!estAgent && !candidature.getUser().getId().equals(userId)) {
            throw new AccessForbiddenException("Ce dossier ne vous appartient pas");
        }
    }

    private CandidatureDto versDto(Candidature c) {
        List<DocumentDto> documents = documentRepository.findByCandidatureId(c.getId())
                .stream().map(DocumentDto::fromEntity).toList();

        DetailsDecisionDto details = parserDetails(c.getDetailsJson());

        return new CandidatureDto(
                c.getId(), UserDto.fromEntity(c.getUser()), PosteDto.fromEntity(c.getPoste()), c.getStatut().name(),
                c.getScoreGlobal(), c.getJustification(), c.getJustificationLlm(),
                details, c.getDureeSec(), c.getCreatedAt(), c.getTraiteAt(), documents
        );
    }

    private DetailsDecisionDto parserDetails(String detailsJson) {
        if (detailsJson == null || detailsJson.isBlank()) {
            return null;
        }
        try {
            JsonNode racine = objectMapper.readTree(detailsJson);
            return new DetailsDecisionDto(
                    parserAxe(racine.path("axe_identite")),
                    parserAxe(racine.path("axe_conformite")),
                    parserAxe(racine.path("axe_declaratif"))
            );
        } catch (Exception e) {
            return null; // JSON malforme : on n'expose pas d'erreur, juste pas de detail.
        }
    }

    private AxeDetailDto parserAxe(JsonNode noeud) {
        // convertValue(..., List.class) sans generique perd le type des
        // elements : pour "ecarts" (liste d'OBJETS {source, champ, cin,
        // valeur, score, gravite} - voir identity_evaluator.py::_ecart cote
        // Python), le resultat contenait des LinkedHashMap incompatibles
        // avec le List<String> declare, provoquant un ClassCastException a
        // la serialisation JSON (uniquement quand un ecart reel existait).
        List<EcartDto> ecarts = objectMapper.convertValue(noeud.path("ecarts"), new TypeReference<List<EcartDto>>() {});
        List<String> raisons = objectMapper.convertValue(noeud.path("raisons"), new TypeReference<List<String>>() {});
        Boolean conforme = noeud.has("conforme") ? noeud.get("conforme").asBoolean() : null;
        return new AxeDetailDto(noeud.path("score").asDouble(0), ecarts, raisons, conforme);
    }
}
