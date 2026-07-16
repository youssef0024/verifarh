package ma.verifarh.controller;

import jakarta.validation.Valid;
import ma.verifarh.dto.PosteCreationDto;
import ma.verifarh.dto.PosteDto;
import ma.verifarh.entity.Poste;
import ma.verifarh.repository.PosteRepository;
import ma.verifarh.service.PosteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/postes")
public class PosteController {

    private final PosteService posteService;
    private final PosteRepository posteRepository;

    public PosteController(PosteService posteService, PosteRepository posteRepository) {
        this.posteService = posteService;
        this.posteRepository = posteRepository;
    }

    /** Public - vu par tous les candidats potentiels. */
    @GetMapping
    public List<PosteDto> listerOuverts() {
        return posteService.listerOuverts();
    }

    /** Reserve a l'admin - vue complete y compris les postes fermes (gestion). */
    @GetMapping("/tous")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PosteDto> listerTous() {
        return posteRepository.findAll().stream().map(PosteDto::fromEntity).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PosteDto> creer(@Valid @RequestBody PosteCreationDto dto) {
        return ResponseEntity.status(201).body(posteService.creer(dto));
    }

    @PatchMapping("/{id}/fermer")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> fermer(@PathVariable String id) {
        posteService.fermer(id);
        return ResponseEntity.noContent().build();
    }
}
