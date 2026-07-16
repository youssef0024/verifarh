package ma.verifarh.repository;

import ma.verifarh.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, String> {

    List<Document> findByCandidatureId(String candidatureId);
}
