package mg.itu.rh.embauche.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.embauche.dto.KpiEmbauche;
import mg.itu.rh.embauche.model.PropositionEmbauche;
import mg.itu.rh.embauche.model.StatutEmployeEnum;
import mg.itu.rh.embauche.model.StatutPropositionEnum;
import mg.itu.rh.embauche.repository.EmployeRepository;
import mg.itu.rh.embauche.repository.PropositionEmbaucheRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Indicateurs du module 3 (section 5 du cahier des charges). Le module 5 peut les reutiliser. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class KpiEmbaucheService {

    private static final int NB_MOIS = 6;

    private final PropositionEmbaucheRepository propositionRepo;
    private final EmployeRepository employeRepo;

    public KpiEmbauche calculer() {
        long acceptees = propositionRepo.countByStatut(StatutPropositionEnum.ACCEPTEE);
        long refusees = propositionRepo.countByStatut(StatutPropositionEnum.REFUSEE);
        long expirees = propositionRepo.countByStatut(StatutPropositionEnum.EXPIREE);
        long decidees = acceptees + refusees + expirees;
        Double taux = decidees == 0 ? null : arrondi(100.0 * acceptees / decidees);

        return new KpiEmbauche(
                propositionRepo.compterEnvoyees(),
                taux,
                delaiMoyenReponse(),
                expirees,
                embauchesParMois(),
                employeRepo.countByStatut(StatutEmployeEnum.ACTIF));
    }

    /** Entre l'envoi et la reponse du candidat (acceptation ou refus), en jours. */
    private Double delaiMoyenReponse() {
        List<PropositionEmbauche> repondues = propositionRepo.findRepondues(
                EnumSet.of(StatutPropositionEnum.ACCEPTEE, StatutPropositionEnum.REFUSEE));
        if (repondues.isEmpty()) {
            return null;
        }
        double moyenneHeures = repondues.stream()
                .mapToLong(p -> Duration.between(p.getDateEnvoi(), p.getDateReponse()).toMinutes())
                .average().orElse(0) / 60.0;
        return arrondi(moyenneHeures / 24.0);
    }

    /** Acceptations par mois sur les 6 derniers mois, mois sans embauche compris. */
    private Map<String, Long> embauchesParMois() {
        YearMonth courant = YearMonth.now();
        YearMonth debut = courant.minusMonths(NB_MOIS - 1L);
        Map<String, Long> resultat = new LinkedHashMap<>();
        for (int i = 0; i < NB_MOIS; i++) {
            resultat.put(debut.plusMonths(i).toString(), 0L);
        }
        for (LocalDateTime d : propositionRepo.datesReponse(StatutPropositionEnum.ACCEPTEE, debut.atDay(1).atStartOfDay())) {
            resultat.merge(YearMonth.from(d).toString(), 1L, Long::sum);
        }
        return resultat;
    }

    private double arrondi(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
