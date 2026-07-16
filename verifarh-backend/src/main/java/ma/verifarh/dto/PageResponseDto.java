package ma.verifarh.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Enveloppe generique de pagination. On evite de serialiser directement un
 * Spring Data Page<T> (qui expose des details internes non voulus dans le
 * contrat public de l'API) - cette classe generique ne garde que ce dont le
 * frontend a reellement besoin.
 */
public record PageResponseDto<T>(List<T> contenu, int page, int totalPages, long totalElements) {

    public static <T> PageResponseDto<T> fromPage(Page<T> page) {
        return new PageResponseDto<>(
                page.getContent(), page.getNumber(), page.getTotalPages(), page.getTotalElements()
        );
    }
}
