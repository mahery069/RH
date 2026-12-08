package mg.itu.rh.embauche.dto;

import mg.itu.rh.embauche.model.Employe;
import mg.itu.rh.embauche.model.PropositionEmbauche;
import mg.itu.rh.embauche.port.AffectationResume;
import mg.itu.rh.embauche.port.ContratResume;
import mg.itu.rh.socle.model.Document;

import java.util.List;

/** Fiche employe (E06) : le dossier plus ce que fournit le module 4. */
public record EmployeVue(
        Employe employe,
        List<ContratResume> contrats,
        List<AffectationResume> affectations,
        String onboarding,
        List<PropositionEmbauche> propositions,
        List<Document> documents) {
}