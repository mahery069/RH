package mg.itu.rh.temps.service;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class PointageFlux {
    private final CopyOnWriteArrayList<SseEmitter> abonnements = new CopyOnWriteArrayList<>();

    public SseEmitter abonner() {
        SseEmitter emitter = new SseEmitter(0L);
        abonnements.add(emitter);
        emitter.onCompletion(() -> abonnements.remove(emitter));
        emitter.onTimeout(() -> abonnements.remove(emitter));
        emitter.onError(error -> abonnements.remove(emitter));
        return emitter;
    }

    public void publier(EvenementPointage evenement) {
        for (SseEmitter emitter : abonnements) {
            try {
                emitter.send(SseEmitter.event().name("pointage").data(evenement));
            } catch (IOException e) {
                abonnements.remove(emitter);
                emitter.completeWithError(e);
            }
        }
    }

    public record EvenementPointage(String matricule, String resultat) {
    }
}
