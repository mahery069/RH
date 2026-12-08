package mg.itu.rh.socle.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.model.ParametreSysteme;
import mg.itu.rh.socle.repository.ParametreSystemeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Implementation reelle de ParametreService. Remplace StubParametreService. */
@Service
@RequiredArgsConstructor
@Transactional
public class ParametreServiceImpl implements ParametreService {

    private final ParametreSystemeRepository repo;
    private final JournalService journal;
    private final AccessGuard guard;

    @Override
    @Transactional(readOnly = true)
    public Optional<BigDecimal> getDecimal(String code) {
        return repo.findByCode(code).map(p -> new BigDecimal(p.getValeur().trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public int getInt(String code, int valeurParDefaut) {
        return repo.findByCode(code).map(p -> Integer.parseInt(p.getValeur().trim())).orElse(valeurParDefaut);
    }

    @Transactional(readOnly = true)
    public List<ParametreSysteme> lister() {
        return repo.findAllByOrderByCodeAsc();
    }

    public ParametreSysteme modifier(Long id, String valeur) {
        guard.requireRole("ADMIN");
        ParametreSysteme p = repo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Parametre introuvable : " + id));
        String nouvelle = valeur == null ? "" : valeur.trim();
        valider(p, nouvelle);
        String ancienne = p.getValeur();
        p.setValeur(nouvelle);
        repo.save(p);
        journal.enregistrer("PARAMETRE", id, "MODIFIER", ancienne, nouvelle, p.getCode());
        return p;
    }

    private void valider(ParametreSysteme p, String valeur) {
        if (valeur.isEmpty()) {
            throw new RegleMetierException("La valeur de " + p.getCode() + " est obligatoire");
        }
        try {
            switch (p.getTypeValeur()) {
                case INTEGER -> {
                    if (Integer.parseInt(valeur) < 0) {
                        throw new RegleMetierException(p.getCode() + " doit etre positif ou nul");
                    }
                }
                case DECIMAL -> {
                    if (new BigDecimal(valeur).signum() < 0) {
                        throw new RegleMetierException(p.getCode() + " doit etre positif ou nul");
                    }
                }
                case TEXT -> {
                }
            }
        } catch (NumberFormatException e) {
            throw new RegleMetierException("La valeur de " + p.getCode() + " doit etre de type " + p.getTypeValeur());
        }
    }
}