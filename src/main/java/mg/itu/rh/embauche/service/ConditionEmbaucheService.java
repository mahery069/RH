package mg.itu.rh.embauche.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.embauche.dto.ConditionForm;
import mg.itu.rh.embauche.model.ConditionEmbauche;
import mg.itu.rh.embauche.repository.ConditionEmbaucheRepository;
import mg.itu.rh.socle.JournalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * F2 / E04 - Catalogue des conditions. Une modification ne touche pas les propositions existantes :
 * leurs reponses gardent le libelle et le caractere obligatoire copies a la creation.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ConditionEmbaucheService {

    private final ConditionEmbaucheRepository repo;
    private final JournalService journal;
    private final AccessGuard guard;

    @Transactional(readOnly = true)
    public List<ConditionEmbauche> listerToutes() {
        return repo.findAllByOrderByActifDescOrdreAscIdAsc();
    }

    @Transactional(readOnly = true)
    public ConditionEmbauche getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Condition introuvable : " + id));
    }

    public ConditionEmbauche create(ConditionForm f) {
        guard.requireRole("RH");
        String code = f.getCode().trim().toUpperCase();
        if (repo.existsByCodeIgnoreCase(code)) {
            throw new RegleMetierException("Le code " + code + " existe deja");
        }
        ConditionEmbauche c = new ConditionEmbauche();
        c.setCode(code);
        appliquer(c, f);
        c.setActif(true);
        repo.save(c);
        journal.enregistrer("CONDITION_EMBAUCHE", c.getId(), "CREER", null, "ACTIF", c.getLibelle());
        return c;
    }

    public ConditionEmbauche update(Long id, ConditionForm f) {
        guard.requireRole("RH");
        ConditionEmbauche c = getById(id);
        String avant = c.getLibelle() + (c.isObligatoire() ? " (obligatoire)" : "");
        appliquer(c, f);
        journal.enregistrer("CONDITION_EMBAUCHE", c.getId(), "MODIFIER", null, null,
                avant + " -> " + c.getLibelle() + (c.isObligatoire() ? " (obligatoire)" : ""));
        return repo.save(c);
    }

    /** On desactive au lieu de supprimer : les propositions existantes gardent leurs reponses. */
    public ConditionEmbauche desactiver(Long id) {
        return changerActif(id, false);
    }

    public ConditionEmbauche activer(Long id) {
        return changerActif(id, true);
    }

    /** Conditions associees a chaque nouvelle proposition. */
    @Transactional(readOnly = true)
    public List<ConditionEmbauche> getActives() {
        return repo.findByActifTrueOrderByOrdreAscIdAsc();
    }

    private ConditionEmbauche changerActif(Long id, boolean actif) {
        guard.requireRole("RH");
        ConditionEmbauche c = getById(id);
        if (c.isActif() == actif) {
            return c;
        }
        c.setActif(actif);
        journal.enregistrer("CONDITION_EMBAUCHE", c.getId(), c.isActif() ? "ACTIVER" : "DESACTIVER",
                c.isActif() ? "INACTIF" : "ACTIF", c.isActif() ? "ACTIF" : "INACTIF", null);
        return repo.save(c);
    }

    private void appliquer(ConditionEmbauche c, ConditionForm f) {
        c.setLibelle(f.getLibelle().trim());
        c.setObligatoire(f.isObligatoire());
        c.setOrdre(f.getOrdre());
    }
}
