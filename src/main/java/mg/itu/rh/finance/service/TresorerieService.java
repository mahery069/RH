package mg.itu.rh.finance.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.finance.dto.TresoreriePrevisionnelleDto;
import mg.itu.rh.finance.repository.FactureClientRepository;
import mg.itu.rh.finance.repository.FactureRepository;
import mg.itu.rh.socle.ParametreService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TresorerieService {

    private final FactureRepository factureRepo;
    private final FactureClientRepository factureClientRepo;
    private final ParametreService parametreService;

    public List<TresoreriePrevisionnelleDto> calculerPrevision(int horizonJours) {
        int horizon = horizonJours > 0 ? horizonJours : 
                parametreService.getInt("HORIZON_TRESORERIE_J", 60);

        LocalDate debut = LocalDate.now();
        LocalDate fin = debut.plusDays(horizon);

        List<TresoreriePrevisionnelleDto> prevision = new ArrayList<>();
        BigDecimal soldeCumule = BigDecimal.ZERO;

        for (LocalDate date = debut; !date.isAfter(fin); date = date.plusDays(1)) {
            // Décaissements : échéances fournisseurs ce jour
            BigDecimal decaissements = factureRepo
                    .sumResteAPayerParDateEcheance(date);

            // Encaissements : échéances clients ce jour
            BigDecimal encaissements = factureClientRepo
                    .sumResteAPayerParDateEcheance(date);

            soldeCumule = soldeCumule.add(encaissements).subtract(decaissements);

            prevision.add(TresoreriePrevisionnelleDto.builder()
                    .date(date)
                    .decaissements(decaissements)
                    .encaissements(encaissements)
                    .soldePrevisionnel(soldeCumule)
                    .build());
        }

        return prevision;
    }

    public List<TresoreriePrevisionnelleDto> calculerPrevision() {
        return calculerPrevision(0);
    }

    public Optional<BigDecimal> getSoldeActuel() {
        // Solde actuel = total encaissements - total décaissements
        BigDecimal totalEncaisse = factureClientRepo.sumTotalEncaisse();
        BigDecimal totalDecaisse = factureRepo.sumTotalPaye();
        return Optional.of(totalEncaisse.subtract(totalDecaisse));
    }
}
