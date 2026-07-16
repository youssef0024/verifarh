package ma.verifarh.service.impl;

import ma.verifarh.dto.PosteCreationDto;
import ma.verifarh.dto.PosteDto;
import ma.verifarh.entity.Poste;
import ma.verifarh.exception.ResourceNotFoundException;
import ma.verifarh.repository.PosteRepository;
import ma.verifarh.service.PosteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PosteServiceImpl implements PosteService {

    private final PosteRepository posteRepository;

    public PosteServiceImpl(PosteRepository posteRepository) {
        this.posteRepository = posteRepository;
    }

    @Override
    public List<PosteDto> listerOuverts() {
        return posteRepository.findByActifTrue().stream().map(PosteDto::fromEntity).toList();
    }

    @Override
    @Transactional
    public PosteDto creer(PosteCreationDto dto) {
        Poste poste = Poste.builder()
                .titre(dto.titre())
                .niveauRequis(dto.niveauRequis())
                .specialitesAcceptees(dto.specialitesAcceptees())
                .dateLimite(dto.dateLimite())
                .actif(true)
                .build();
        return PosteDto.fromEntity(posteRepository.save(poste));
    }

    @Override
    @Transactional
    public void fermer(String posteId) {
        Poste poste = posteRepository.findById(posteId)
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable : " + posteId));
        poste.setActif(false);
        posteRepository.save(poste);
    }
}
