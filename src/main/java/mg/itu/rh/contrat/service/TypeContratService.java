package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.TypeContrat;
import mg.itu.rh.contrat.repository.TypeContratRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TypeContratService {

    private final TypeContratRepository repo;

    public TypeContrat creer(String code, String libelle, Boolean aDateFin) {
        if (repo.existsByCode(code)) {
            throw new RegleMetierException("Ce code de type de contrat existe déjà : " + code);
        }
        
        TypeContrat type = new TypeContrat();
        type.setCode(code);
        type.setLibelle(libelle);
        type.setADateFin(aDateFin != null ? aDateFin : false);
        
        return repo.save(type);
    }

    @Transactional(readOnly = true)
    public TypeContrat getById(Long id) {
        return repo.findById(id).orElseThrow(() -> new RegleMetierException("Type de contrat introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<TypeContrat> listerTous() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public TypeContrat trouverParCode(String code) {
        return repo.findByCode(code)
                .orElseThrow(() -> new RegleMetierException("Type de contrat introuvable avec code : " + code));
    }
}
