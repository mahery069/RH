package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.DemandeAchatV2;
import mg.itu.rh.achat.repository.DemandeAchatV2Repository;
import mg.itu.rh.socle.model.ApprovalStep;
import mg.itu.rh.socle.repository.ApprovalStepRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Suivi en direct d'une DA (WOW 1) par Server-Sent Events : /da/{id}/flux.
 * Chaque transition publie l'etat apres le commit ; tous les ecrans ouverts sur la DA se mettent a jour.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DaFluxService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final DemandeAchatV2Repository daRepo;
    private final ApprovalStepRepository stepRepo;
    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter abonner(Long idDA) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        List<SseEmitter> liste = emitters.computeIfAbsent(idDA, k -> new CopyOnWriteArrayList<>());
        liste.add(emitter);
        Runnable retrait = () -> liste.remove(emitter);
        emitter.onCompletion(retrait);
        emitter.onTimeout(retrait);
        emitter.onError(e -> retrait.run());
        envoyer(emitter, etat(idDA));
        return emitter;
    }

    /** A appeler dans la transaction de la transition : l'envoi part apres le commit. */
    public void publierApresCommit(Long idDA) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publier(idDA);
                }
            });
        } else {
            publier(idDA);
        }
    }

    public void publier(Long idDA) {
        List<SseEmitter> liste = emitters.get(idDA);
        if (liste == null || liste.isEmpty()) return;
        Map<String, Object> etat = etat(idDA);
        for (SseEmitter e : liste) {
            if (!envoyer(e, etat)) liste.remove(e);
        }
    }

    private boolean envoyer(SseEmitter emitter, Map<String, Object> etat) {
        try {
            emitter.send(SseEmitter.event().name("etat").data(etat));
            return true;
        } catch (IOException | IllegalStateException e) {
            return false;
        }
    }

    public Map<String, Object> etat(Long idDA) {
        Map<String, Object> etat = new LinkedHashMap<>();
        DemandeAchatV2 da = daRepo.findById(idDA).orElse(null);
        if (da == null) return etat;
        etat.put("statut", da.getStatut().name());
        List<Map<String, Object>> etapes = new ArrayList<>();
        for (ApprovalStep s : stepRepo.findByDocumentTypeAndDocumentIdOrderByLevel("DA", idDA)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("niveau", s.getLevel());
            m.put("role", s.getRoleRequis());
            m.put("decision", s.getDecision().name());
            m.put("date", s.getDecidedAt() == null ? "" : s.getDecidedAt().format(FMT));
            m.put("commentaire", s.getCommentaire() == null ? "" : s.getCommentaire());
            etapes.add(m);
        }
        etat.put("etapes", etapes);
        return etat;
    }
}
