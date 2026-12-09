package mg.itu.rh.socle.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.socle.model.SequenceNumerotation;
import mg.itu.rh.socle.repository.SequenceNumerotationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SequenceNumerotationService {

    private final SequenceNumerotationRepository repository;

    @Transactional
    public String genererNumero(String codeType) {
        Integer anneeCourante = Year.now().getValue() % 100; // ex: 2026 -> 26

        Optional<SequenceNumerotation> opt = repository.findByCodeTypeAndPrefixeAnneeForUpdate(codeType, anneeCourante);

        SequenceNumerotation sequence;
        if (opt.isEmpty()) {
            sequence = new SequenceNumerotation();
            sequence.setCodeType(codeType);
            sequence.setPrefixeAnnee(anneeCourante);
            sequence.setCompteur(0L);
            sequence.setActif(true);
        } else {
            sequence = opt.get();
        }

        String numero = sequence.genererNumero();
        repository.save(sequence);
        return numero;
    }

    @Transactional
    public void initialiserSequence(String codeType, Integer annee) {
        if (!repository.existsByCodeTypeAndPrefixeAnnee(codeType, annee)) {
            SequenceNumerotation sequence = new SequenceNumerotation();
            sequence.setCodeType(codeType);
            sequence.setPrefixeAnnee(annee);
            sequence.setCompteur(0L);
            sequence.setActif(true);
            repository.save(sequence);
        }
    }
}
