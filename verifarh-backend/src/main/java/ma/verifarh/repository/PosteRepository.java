package ma.verifarh.repository;

import ma.verifarh.entity.Poste;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PosteRepository extends JpaRepository<Poste, String> {

    List<Poste> findByActifTrue();
}
