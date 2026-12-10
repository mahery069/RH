package mg.itu.rh.stock.service;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class InventaireLivePublisher {

    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter connecter(Long inventaireId) {
        SseEmitter emitter = new SseEmitter(0L);
        CopyOnWriteArrayList<SseEmitter> abonnements = emitters.computeIfAbsent(
                inventaireId, ignored -> new CopyOnWriteArrayList<>());
        abonnements.add(emitter);
        emitter.onCompletion(() -> retirer(inventaireId, emitter));
        emitter.onTimeout(() -> retirer(inventaireId, emitter));
        emitter.onError(error -> retirer(inventaireId, emitter));
        return emitter;
    }

    public void publier(Long inventaireId, ComptageEvent event) {
        List<SseEmitter> abonnements = emitters.get(inventaireId);
        if (abonnements == null) return;
        for (SseEmitter emitter : abonnements) {
            try {
                emitter.send(SseEmitter.event().name("comptage").data(event));
            } catch (IOException e) {
                emitter.completeWithError(e);
                retirer(inventaireId, emitter);
            }
        }
    }

    private void retirer(Long inventaireId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> abonnements = emitters.get(inventaireId);
        if (abonnements == null) return;
        abonnements.remove(emitter);
        if (abonnements.isEmpty()) emitters.remove(inventaireId, abonnements);
    }

    public record ComptageEvent(Long ligneId, String code, String article, String unite,
                                String comptee, String ecart, String valeurEcart,
                                long lignesComptees, long totalLignes, String valeurTotale) {}
}
