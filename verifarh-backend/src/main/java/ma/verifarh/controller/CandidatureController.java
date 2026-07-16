package ma.verifarh.controller;

import jakarta.validation.Valid;
import ma.verifarh.dto.*;
import ma.verifarh.security.SecurityUtils;
import ma.verifarh.service.CandidatureService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/candidatures")
public class CandidatureController {

    private final CandidatureService candidatureService;

    public CandidatureController(CandidatureService candidatureService) {
        this.candidatureService = candidatureService;
    }

    @PostMapping
    @PreAuthorize("hasRole('CANDIDAT')")
    public ResponseEntity<CandidatureDto> creer(@Valid @RequestBody CandidatureCreationDto dto,
                                                  Authentication authentication) {
        CandidatureDto resultat = candidatureService.creer(SecurityUtils.userId(authentication), dto);
        return ResponseEntity.status(201).body(resultat);
    }

    @GetMapping("/mes-candidatures")
    public List<CandidatureDto> mesCandidatures(Authentication authentication) {
        return candidatureService.listerMesCandidatures(SecurityUtils.userId(authentication));
    }

    @GetMapping("/{id}")
    public CandidatureDto getById(@PathVariable String id, Authentication authentication) {
        return candidatureService.getById(id, SecurityUtils.userId(authentication), SecurityUtils.estAgent(authentication));
    }

    /**
     * Chemin dedie au back-office pour eviter toute ambiguite avec /{id} -
     * la regle de securite correspondante (voir SecurityConfig) protege
     * precisement ce prefixe.
     */
    @GetMapping("/statuts/{statuts}")
    @PreAuthorize("hasAnyRole('AGENT_RH', 'ADMIN')")
    public PageResponseDto<CandidatureDto> listerParStatuts(@PathVariable List<String> statuts,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int taille) {
        return candidatureService.listerParStatuts(statuts, page, taille);
    }

    /** Vue d'ensemble du dashboard back-office - toutes candidatures, triees par date. */
    @GetMapping("/toutes")
    @PreAuthorize("hasAnyRole('AGENT_RH', 'ADMIN')")
    public PageResponseDto<CandidatureDto> listerToutes(@RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "20") int taille) {
        return candidatureService.listerToutes(page, taille);
    }

    @GetMapping("/statistiques")
    @PreAuthorize("hasAnyRole('AGENT_RH', 'ADMIN')")
    public StatsDto statistiques() {
        return candidatureService.statistiques();
    }

    @PostMapping("/{id}/documents")
    @PreAuthorize("hasRole('CANDIDAT')")
    public ResponseEntity<Void> uploaderDocument(@PathVariable String id,
                                                   @RequestParam String type,
                                                   @RequestParam("fichier") MultipartFile fichier,
                                                   Authentication authentication) {
        candidatureService.uploaderDocument(id, SecurityUtils.userId(authentication), type, fichier);
        return ResponseEntity.accepted().build(); // 202 : traitement potentiellement declenche en async
    }

    @PatchMapping("/{id}/validation")
    @PreAuthorize("hasAnyRole('AGENT_RH', 'ADMIN')")
    public CandidatureDto valider(@PathVariable String id, @Valid @RequestBody ValidationDto dto) {
        return candidatureService.valider(id, dto);
    }
}
