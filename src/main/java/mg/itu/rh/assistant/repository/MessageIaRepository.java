package mg.itu.rh.assistant.repository;

import mg.itu.rh.assistant.model.MessageIa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageIaRepository extends JpaRepository<MessageIa, Long> {
    List<MessageIa> findTop6ByConversationIdOrderByDateHeureDesc(Long conversationId);
    List<MessageIa> findTop100ByConversationIdOrderByDateHeureDesc(Long conversationId);
}
