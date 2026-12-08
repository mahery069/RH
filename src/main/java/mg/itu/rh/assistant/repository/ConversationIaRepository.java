package mg.itu.rh.assistant.repository;

import mg.itu.rh.assistant.model.ConversationIa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConversationIaRepository extends JpaRepository<ConversationIa, Long> {
    List<ConversationIa> findByUtilisateurIdOrderByDateCreationDesc(Long utilisateurId);
}
