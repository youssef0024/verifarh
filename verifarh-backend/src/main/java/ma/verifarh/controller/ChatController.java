package ma.verifarh.controller;

import jakarta.validation.Valid;
import ma.verifarh.dto.ChatRequestDto;
import ma.verifarh.dto.ChatResponseDto;
import ma.verifarh.exception.AccessForbiddenException;
import ma.verifarh.security.SecurityUtils;
import ma.verifarh.service.CandidatureService;
import ma.verifarh.service.FastApiClient;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/candidatures/{id}/chat")
public class ChatController {

    private final CandidatureService candidatureService;
    private final FastApiClient fastApiClient;

    public ChatController(CandidatureService candidatureService, FastApiClient fastApiClient) {
        this.candidatureService = candidatureService;
        this.fastApiClient = fastApiClient;
    }

    @PostMapping
    public ChatResponseDto poserQuestion(@PathVariable String id,
                                          @Valid @RequestBody ChatRequestDto dto,
                                          Authentication authentication) {
        // Verification d'ownership explicite ICI, car ce endpoint ne passe
        // pas par CandidatureService.getById (qui la fait deja) - toujours
        // verifier avant de relayer une question vers des donnees privees.
        if (!candidatureService.estProprietaire(id, SecurityUtils.userId(authentication))) {
            throw new AccessForbiddenException("Ce dossier ne vous appartient pas");
        }
        String reponse = fastApiClient.poserQuestion(id, dto.question());
        return new ChatResponseDto(reponse);
    }
}
