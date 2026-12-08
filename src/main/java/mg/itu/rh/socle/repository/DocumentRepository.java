package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByEntiteTypeAndEntiteIdOrderByDateDepotDesc(String entiteType, Long entiteId);
}