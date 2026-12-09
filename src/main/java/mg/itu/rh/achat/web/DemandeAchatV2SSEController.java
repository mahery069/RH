package mg.itu.rh.achat.web;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.repository.DemandeAchatV2Repository;
import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.repository.ApprovalStepRepository;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Controller
@RequiredArgsConstructor
@RequestMapping("/achats/v2")
@Slf4j
public class DemandeAchatV2SSEController {

    private final DemandeAchatV2Repository daRepo;
    private final ApprovalStepRepository approvalStepRepo;
    
    // Stockage des emitters SSE
    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    @GetMapping(value = "/{id}/flux", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter fluxDemandeAchat(@PathVariable Long id) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        emitters.put(id, emitter);

        // Envoyer l'état initial
        envoyerEtat(id);

        emitter.onCompletion(() -> emitters.remove(id));
        emitter.onTimeout(() -> emitters.remove(id));

        return emitter;
    }

    @Scheduled(fixedRate = 1000) // Vérifier chaque seconde
    public void verifierMisesAJour() {
        for (Map.Entry<Long, SseEmitter> entry : emitters.entrySet()) {
            Long idDA = entry.getKey();
            SseEmitter emitter = entry.getValue();
            
            try {
                envoyerEtat(idDA);
            } catch (Exception e) {
                log.error("Erreur lors de l'envoi de l'état pour DA {}", idDA, e);
                emitters.remove(idDA);
            }
        }
    }

    private void envoyerEtat(Long idDA) {
        SseEmitter emitter = emitters.get(idDA);
        if (emitter == null) return;

        try {
            DemandeAchatV2 da = daRepo.findById(idDA).orElse(null);
            if (da == null) return;

            List<ApprovalStep> etapes = approvalStepRepo.findByDocumentTypeAndDocumentIdOrderByLevel("DA", idDA);

            Map<String, Object> etat = Map.of(
                "reference", da.getReference(),
                "statut", da.getStatut().toString(),
                "etapes", etapes.stream().map(e -> Map.of(
                    "niveau", e.getLevel(),
                    "roleRequis", e.getRoleRequis(),
                    "decision", e.getDecision().toString(),
                    "decidedAt", e.getDecidedAt() != null ? e.getDecidedAt().toString() : null
                )).toList(),
                "timestamp", LocalDateTime.now().toString()
            );

            emitter.send(SseEmitter.event().data(etat));
        } catch (IOException e) {
            log.error("Erreur lors de l'envoi SSE pour DA {}", idDA, e);
            emitters.remove(idDA);
        }
    }
}
