package mg.itu.rh.assistant.repository;

import mg.itu.rh.assistant.model.DocumentGenere;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocumentGenereRepository extends JpaRepository<DocumentGenere, Long> {
    java.util.List<DocumentGenere> findAllByOrderByDateCreationDesc();
}
