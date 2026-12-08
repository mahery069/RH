package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.dto.ContratForm;
import mg.itu.rh.contrat.dto.EmployeForm;
import mg.itu.rh.contrat.model.Candidat;
import mg.itu.rh.contrat.model.Contrat;
import mg.itu.rh.contrat.model.Employe;
import mg.itu.rh.contrat.model.StatutCandidat;
import mg.itu.rh.contrat.repository.CandidatRepository;
import mg.itu.rh.besoin.model.Poste;
import mg.itu.rh.besoin.repository.PosteRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import mg.itu.rh.socle.service.DocumentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional
public class CandidatService {

    private final CandidatRepository repo;
    private final PosteRepository posteRepo;
    private final EmployeService employeService;
    private final ContratService contratService;
    private final ContratPdfService pdfService;
    private final TypeContratService typeContratService;
    private final JournalService journal;
    private final AccessGuard guard;
    private final DocumentService documentService;
    private final UtilisateurCourant utilisateur;
    private final UtilisateurRepository utilisateurRepo;
    private final ParametreService parametreService;

    public Candidat creer(String nom, String prenom, String email, String telephone, String cv, String lettreMotivation, Long posteId) {
        validerCircuitDesactive();
        guard.requireRole("RH", "ADMIN");

        Poste poste = posteRepo.findById(posteId)
                .orElseThrow(() -> new RegleMetierException("Poste introuvable"));
        
        Candidat candidat = new Candidat();
        candidat.setReference(genererReference());
        candidat.setNom(nom.trim());
        candidat.setPrenom(prenom.trim());
        candidat.setEmail(email);
        candidat.setTelephone(telephone);
        candidat.setCv(cv);
        candidat.setLettreMotivation(lettreMotivation);
        candidat.setPoste(poste);
        candidat.setStatut(StatutCandidat.NOUVEAU);
        candidat.setDateCreation(LocalDateTime.now());
        
        candidat = repo.save(candidat);
        journal.enregistrer("CANDIDAT", candidat.getId(), "CREER", null, candidat.getStatut().name(), candidat.getReference());
        return candidat;
    }

    public Candidat envoyerQuestionnaire(Long id) {
        validerCircuitDesactive();
        guard.requireRole("RH", "ADMIN");
        Candidat candidat = getById(id);
        
        if (candidat.getStatut() != StatutCandidat.NOUVEAU) {
            throw new RegleMetierException("Seul un candidat NOUVEAU peut recevoir un questionnaire");
        }
        
        candidat.setStatut(StatutCandidat.QUESTIONNAIRE_ENVOYE);
        candidat = repo.save(candidat);
        journal.enregistrer("CANDIDAT", id, "ENVOYER_QUESTIONNAIRE", StatutCandidat.NOUVEAU.name(), StatutCandidat.QUESTIONNAIRE_ENVOYE.name(), candidat.getReference());
        
        // TODO: Envoyer email avec lien questionnaire
        return candidat;
    }

    public Candidat repondreQuestionnaire(Long id, boolean accepteContrat) {
        validerCircuitDesactive();
        guard.requireRole("RH", "ADMIN", "CANDIDAT");
        if ("CANDIDAT".equals(utilisateur.getRole())) {
            Long utilisateurId = utilisateur.getId();
            if (utilisateurId == null) {
                throw new RegleMetierException("Compte candidat introuvable");
            }
            Utilisateur compte = utilisateurRepo.findById(utilisateurId)
                    .orElseThrow(() -> new RegleMetierException("Compte candidat introuvable"));
            if (!Objects.equals(compte.getIdCandidat(), id)) {
                throw new RegleMetierException("Vous ne pouvez répondre qu'à votre propre questionnaire");
            }
        }
        Candidat candidat = getById(id);
        
        if (candidat.getStatut() != StatutCandidat.QUESTIONNAIRE_ENVOYE) {
            throw new RegleMetierException("Le questionnaire n'a pas été envoyé");
        }
        
        candidat.setQuestionnaireReponse(accepteContrat ? "OUI" : "NON");
        candidat.setDateQuestionnaire(LocalDate.now());
        candidat.setStatut(accepteContrat ? StatutCandidat.ACCEPTE : StatutCandidat.EN_ATTENTE_VALIDATION_RH);
        candidat = repo.save(candidat);
        journal.enregistrer("CANDIDAT", id, "REPONDRE_QUESTIONNAIRE",
                StatutCandidat.QUESTIONNAIRE_ENVOYE.name(), candidat.getStatut().name(), candidat.getReference());
        
        if (accepteContrat) {
            creerEmployeEtContrat(candidat);
        }
        return candidat;
    }

    public Candidat validerRH(Long id, boolean accepte) {
        validerCircuitDesactive();
        guard.requireRole("RH", "ADMIN");
        Candidat candidat = getById(id);
        
        if (candidat.getStatut() != StatutCandidat.EN_ATTENTE_VALIDATION_RH
                && candidat.getStatut() != StatutCandidat.QUESTIONNAIRE_REPONDU) {
            throw new RegleMetierException("Seul un candidat en attente de validation RH peut être traité");
        }
        StatutCandidat ancienStatut = candidat.getStatut();
        
        if (accepte) {
            candidat.setStatut(StatutCandidat.ACCEPTE);
            candidat.setDateValidationRh(LocalDate.now());
            candidat = repo.save(candidat);
            journal.enregistrer("CANDIDAT", id, "VALIDER_RH",
                    ancienStatut.name(), StatutCandidat.ACCEPTE.name(), candidat.getReference());
            
            creerEmployeEtContrat(candidat);
        } else {
            candidat.setStatut(StatutCandidat.REFUSE);
            candidat.setDateValidationRh(LocalDate.now());
            candidat = repo.save(candidat);
            journal.enregistrer("CANDIDAT", id, "REFUSER_RH",
                    ancienStatut.name(), StatutCandidat.REFUSE.name(), candidat.getReference());
        }
        
        return candidat;
    }

    private void creerEmployeEtContrat(Candidat candidat) {
        // Créer l'employé
        EmployeForm employeForm = new EmployeForm();
        employeForm.setNom(candidat.getNom());
        employeForm.setPrenom(candidat.getPrenom());
        employeForm.setEmail(candidat.getEmail());
        employeForm.setTelephone(candidat.getTelephone());
        employeForm.setDateEmbauche(LocalDate.now());
        
        Employe employe = employeService.creerDepuisRecrutement(employeForm);
        candidat.setIdEmployeCree(employe.getId());
        
        // Créer un contrat d'essai avec la durée paramétrée, à valider et signer ensuite par RH.
        ContratForm contratForm = new ContratForm();
        contratForm.setEmployeId(employe.getId());
        contratForm.setTypeContratId(typeContratService.trouverParCode("CE").getId());
        contratForm.setDateDebut(LocalDate.now());
        contratForm.setDateFin(LocalDate.now().plusMonths(parametreService.getIntObligatoire("DUREE_MAX_CE_MOIS")));
        
        Contrat contrat = contratService.creerDepuisRecrutement(contratForm);
        candidat.setIdContratCree(contrat.getId());
        try {
            byte[] pdf = pdfService.genererPdf(contrat);
            documentService.deposer(pdf, "contrat-" + contrat.getNumero() + ".pdf",
                    TypeDocument.CONTRAT, "EMPLOYE", employe.getId());
        } catch (IOException e) {
            throw new RegleMetierException("Impossible de générer le PDF du contrat");
        }
        repo.save(candidat);
    }

    private void validerCircuitDesactive() {
        throw new RegleMetierException("Le circuit candidat est désactivé. Utilisez le workflow officiel M1 → M2 → M3 → M4.");
    }

    @Transactional(readOnly = true)
    public Candidat getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Candidat introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Candidat> listerParStatut(StatutCandidat statut) {
        return repo.findByStatut(statut);
    }

    @Transactional(readOnly = true)
    public List<Candidat> listerTous() {
        return repo.findAll();
    }

    private String genererReference() {
        int annee = Year.now().getValue();
        long sequence = repo.count() + 1;
        return String.format("CAND-%d-%04d", annee, sequence);
    }
}
