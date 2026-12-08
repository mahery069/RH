package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.CategorieTache;
import mg.itu.rh.contrat.model.ModeleOnboarding;
import mg.itu.rh.contrat.model.ModeleTache;
import mg.itu.rh.contrat.repository.ModeleOnboardingRepository;
import mg.itu.rh.socle.JournalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ModeleOnboardingService {

    private final ModeleOnboardingRepository repo;
    private final JournalService journal;
    private final AccessGuard guard;

    public ModeleOnboarding creer(String nom, String description) {
        guard.requireRole("RH", "ADMIN");
        
        if (nom == null || nom.isBlank()) {
            throw new RegleMetierException("Le nom du modèle est obligatoire");
        }
        
        ModeleOnboarding modele = new ModeleOnboarding();
        modele.setNom(nom.trim());
        modele.setDescription(description);
        modele.setActif(true);
        
        modele = repo.save(modele);
        journal.enregistrer("MODELE_ONBOARDING", modele.getId(), "CREER", null, modele.getNom(), modele.getNom());
        return modele;
    }

    public ModeleOnboarding modifier(Long id, String nom, String description, Boolean actif) {
        guard.requireRole("RH", "ADMIN");
        ModeleOnboarding modele = getById(id);
        
        if (nom != null && !nom.isBlank()) {
            modele.setNom(nom.trim());
        }
        modele.setDescription(description);
        if (actif != null) {
            modele.setActif(actif);
        }
        
        modele = repo.save(modele);
        journal.enregistrer("MODELE_ONBOARDING", id, "MODIFIER", null, modele.getNom(), modele.getNom());
        return modele;
    }

    public void supprimer(Long id) {
        guard.requireRole("RH", "ADMIN");
        ModeleOnboarding modele = getById(id);
        
        if (!modele.getTaches().isEmpty()) {
            throw new RegleMetierException("Impossible de supprimer un modèle qui contient des tâches");
        }
        
        repo.delete(modele);
        journal.enregistrer("MODELE_ONBOARDING", id, "SUPPRIMER", null, modele.getNom(), modele.getNom());
    }

    @Transactional(readOnly = true)
    public ModeleOnboarding getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Modèle d'onboarding introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<ModeleOnboarding> listerTous() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public List<ModeleOnboarding> listerActifs() {
        return repo.findByActifTrue();
    }

    public ModeleTache ajouterTache(Long modeleId, String categorie, String libelle, Boolean obligatoire, String responsable) {
        guard.requireRole("RH", "ADMIN");
        ModeleOnboarding modele = getById(modeleId);
        
        if (categorie == null || categorie.isBlank()) {
            throw new RegleMetierException("La catégorie est obligatoire");
        }
        if (libelle == null || libelle.isBlank()) {
            throw new RegleMetierException("Le libellé est obligatoire");
        }
        
        CategorieTache categorieEnum;
        try {
            categorieEnum = CategorieTache.valueOf(categorie.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RegleMetierException("Catégorie invalide : " + categorie);
        }
        
        ModeleTache tache = new ModeleTache();
        tache.setModeleOnboarding(modele);
        tache.setCategorie(categorieEnum);
        tache.setLibelle(libelle.trim());
        tache.setObligatoire(obligatoire != null ? obligatoire : true);
        tache.setResponsable(responsable);
        tache.setOrdre(modele.getTaches().size() + 1);
        
        modele.getTaches().add(tache);
        repo.save(modele);
        
        journal.enregistrer("MODELE_TACHE", tache.getId(), "CREER", null, libelle, modele.getNom());
        return tache;
    }

    public void supprimerTache(Long modeleId, Long tacheId) {
        guard.requireRole("RH", "ADMIN");
        ModeleOnboarding modele = getById(modeleId);
        
        ModeleTache tache = modele.getTaches().stream()
                .filter(t -> t.getId().equals(tacheId))
                .findFirst()
                .orElseThrow(() -> new RegleMetierException("Tâche introuvable"));
        
        modele.getTaches().remove(tache);
        repo.save(modele);
        
        journal.enregistrer("MODELE_TACHE", tacheId, "SUPPRIMER", null, tache.getLibelle(), modele.getNom());
    }
}
