package mg.itu.rh.assistant.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.assistant.api.ContexteUtilisateur;
import mg.itu.rh.assistant.api.LlmClient;
import mg.itu.rh.assistant.api.OutilAssistant;
import mg.itu.rh.assistant.model.AppelIa;
import mg.itu.rh.assistant.model.ConversationIa;
import mg.itu.rh.assistant.model.MessageIa;
import mg.itu.rh.assistant.repository.AppelIaRepository;
import mg.itu.rh.assistant.repository.ConversationIaRepository;
import mg.itu.rh.assistant.repository.MessageIaRepository;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.Collections;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class AssistantService {

    private static final int TAILLE_MAX_MESSAGE = 4000;

    private final LlmClient llmClient;
    private final List<OutilAssistant> outils;
    private final ConversationIaRepository conversationRepo;
    private final MessageIaRepository messageRepo;
    private final AppelIaRepository appelRepo;
    private final UtilisateurCourant utilisateurCourant;
    private final UtilisateurRepository utilisateurRepo;
    public ReponseAssistant envoyer(Long conversationId, String contenu) {
        if (contenu == null || contenu.isBlank() || contenu.length() > TAILLE_MAX_MESSAGE) {
            throw new RegleMetierException("Le message est obligatoire et limité à " + TAILLE_MAX_MESSAGE + " caractères");
        }
        Utilisateur utilisateur = utilisateurConnecte();
        ConversationIa conversation = conversationId == null
                ? nouvelleConversation(utilisateur, contenu)
                : conversationExistante(conversationId, utilisateur);
        enregistrerMessage(conversation, MessageIa.Role.USER, contenu.trim(), null, "OK");

        String role = utilisateur.getRole().getCode();
        ContexteUtilisateur contexte = new ContexteUtilisateur(utilisateur.getId(), role);
        Map<String, OutilAssistant> outilsParNom = outils.stream()
                .collect(Collectors.toMap(OutilAssistant::nom, Function.identity()));
        List<String> nomsAutorises = outils.stream()
                .filter(o -> o.rolesAutorises().contains(role))
                .map(OutilAssistant::nom).sorted().toList();

        long debut = System.nanoTime();
        LlmClient.ResultatChat resultat = llmClient.repondre(contenu.trim(), nomsAutorises);
        AppelIa.Statut statut = AppelIa.Statut.OK;
        String texte = resultat.texte();
        if (resultat.outil() != null) {
            OutilAssistant outil = outilsParNom.get(resultat.outil());
            if (outil == null || !nomsAutorises.contains(resultat.outil())) {
                statut = AppelIa.Statut.REFUSE;
                texte = "L'outil demandé n'est pas disponible pour votre rôle; aucune donnée n'a été consultée.";
            } else {
                Map<String, Object> resultatOutil = outil.executer(
                        resultat.arguments() == null ? Map.of() : resultat.arguments(), contexte);
                enregistrerMessage(conversation, MessageIa.Role.TOOL,
                        String.valueOf(resultatOutil.getOrDefault("url", resultatOutil)), outil.nom(), "OK");
                texte = resultat.texte() + "\n\n" + resultatOutil;
            }
        }
        enregistrerMessage(conversation, MessageIa.Role.ASSISTANT, texte, null,
                statut == AppelIa.Statut.OK ? "OK" : "REFUSE");

        AppelIa appel = new AppelIa();
        appel.setUtilisateur(utilisateur);
        appel.setFonctionnalite("CHAT");
        appel.setDureeMs((System.nanoTime() - debut) / 1_000_000);
        appel.setStatut(statut);
        appel.setDateHeure(LocalDateTime.now());
        appelRepo.save(appel);
        return new ReponseAssistant(conversation.getId(), texte, statut == AppelIa.Statut.OK);
    }

    @Transactional(readOnly = true)
    public EcranAssistant chargerEcran(Long conversationId) {
        Utilisateur utilisateur = utilisateurConnecte();
        List<ConversationIa> conversations = conversationRepo.findByUtilisateurIdOrderByDateCreationDesc(utilisateur.getId());
        List<MessageIa> messages = List.of();
        Long selection = conversationId;
        if (selection == null && !conversations.isEmpty()) {
            selection = conversations.get(0).getId();
        }
        if (selection != null) {
            ConversationIa conversation = conversationExistante(selection, utilisateur);
            messages = new ArrayList<>(
                    messageRepo.findTop100ByConversationIdOrderByDateHeureDesc(conversation.getId()));
            Collections.reverse(messages);
        }
        return new EcranAssistant(conversations, messages, selection, true);
    }

    private ConversationIa nouvelleConversation(Utilisateur utilisateur, String premierMessage) {
        ConversationIa conversation = new ConversationIa();
        conversation.setUtilisateur(utilisateur);
        conversation.setTitre(premierMessage.strip().substring(0, Math.min(premierMessage.strip().length(), 120)));
        conversation.setDateCreation(LocalDateTime.now());
        return conversationRepo.save(conversation);
    }

    private ConversationIa conversationExistante(Long id, Utilisateur utilisateur) {
        ConversationIa conversation = conversationRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Conversation introuvable"));
        if (!conversation.getUtilisateur().getId().equals(utilisateur.getId())) {
            throw new RegleMetierException("Accès non autorisé à cette conversation");
        }
        return conversation;
    }

    private Utilisateur utilisateurConnecte() {
        Long id = utilisateurCourant.getId();
        if (id == null) {
            throw new RegleMetierException("Utilisateur non authentifié");
        }
        return utilisateurRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Utilisateur introuvable"));
    }

    private void enregistrerMessage(ConversationIa conversation, MessageIa.Role role,
                                    String contenu, String outil, String statut) {
        MessageIa message = new MessageIa();
        message.setConversation(conversation);
        message.setRole(role);
        message.setContenu(contenu);
        message.setNomOutil(outil);
        message.setDateHeure(LocalDateTime.now());
        message.setStatut(statut);
        messageRepo.save(message);
    }

    public record ReponseAssistant(Long conversationId, String contenu, boolean disponible) {
    }

    public record EcranAssistant(List<ConversationIa> conversations, List<MessageIa> messages,
                                 Long conversationId, boolean disponible) {
    }
}
