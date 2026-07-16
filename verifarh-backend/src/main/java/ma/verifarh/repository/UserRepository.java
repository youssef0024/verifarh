package ma.verifarh.repository;

import ma.verifarh.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Utilise pour la connexion : le CIN est l'identifiant presente par le candidat. */
    Optional<User> findByCin(String cin);

    boolean existsByCin(String cin);
}
