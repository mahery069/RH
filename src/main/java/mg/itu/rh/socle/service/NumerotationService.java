package mg.itu.rh.socle.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.model.CompteurNumerotation;
import mg.itu.rh.socle.repository.CompteurNumerotationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

@Service
@RequiredArgsConstructor
public class NumerotationService {

    private final CompteurNumerotationRepository repository;

    @Transactional
    public String genererNumero(String prefixe) {
        return genererNumero(prefixe, Year.now().getValue());
    }

    @Transactional
    public String genererNumero(String prefixe, Integer annee) {
        CompteurNumerotation compteur = repository.findByPrefixeAndAnnee(prefixe, annee)
                .orElse(new CompteurNumerotation());

        compteur.setPrefixe(prefixe);
        compteur.setAnnee(annee);

        Integer dernierNumero = compteur.getDernierNumero();
        if (dernierNumero == null) {
            dernierNumero = 0;
        }

        Integer nouveauNumero = dernierNumero + 1;
        compteur.setDernierNumero(nouveauNumero);

        repository.save(compteur);

        return prefixe + "-" + annee + "-" + String.format("%04d", nouveauNumero);
    }

    @Transactional
    public Integer getDernierNumero(String prefixe, Integer annee) {
        return repository.findDernierNumero(prefixe, annee);
    }
}
