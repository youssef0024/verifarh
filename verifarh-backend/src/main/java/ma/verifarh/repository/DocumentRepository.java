package ma.verifarh.repository;

import ma.verifarh.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, String> {

    List<Document> findByCandidatureId(String candidatureId);

    /** Utilise pour detecter/remplacer un document existant du meme type lors d'un redepot. */
    List<Document> findByCandidatureIdAndType(String candidatureId, Document.Type type);
}
