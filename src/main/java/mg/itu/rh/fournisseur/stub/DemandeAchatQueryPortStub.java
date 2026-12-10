package mg.itu.rh.fournisseur.stub;

import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Données statiques tant que M1 n'est pas branché. Désactiver avec m2.stubs.enabled=false. */
@Component
@ConditionalOnProperty(name = "m2.stubs.enabled", havingValue = "true")
public class DemandeAchatQueryPortStub implements DemandeAchatQueryPort {

    private static final Map<Long, DaApprouvee> DAS = Map.of(
        1L, new DaApprouvee(1L, "DA-2026-0001", 1L, List.of(
                new LigneDa(101L, 4L, "Souris USB", BigDecimal.valueOf(3)),
                new LigneDa(102L, 5L, "Clé USB 32 Go", BigDecimal.valueOf(10)))),
        2L, new DaApprouvee(2L, "DA-2026-0002", 2L, List.of(
                new LigneDa(201L, 1L, "Farine T55", BigDecimal.valueOf(500)))),
        3L, new DaApprouvee(3L, "DA-2026-0003", 2L, List.of(
                new LigneDa(301L, 2L, "Sucre blanc", BigDecimal.valueOf(200)))));

    @Override
    public Optional<DaApprouvee> trouverApprouvee(Long idDa) {
        return Optional.ofNullable(DAS.get(idDa));
    }

    @Override
    public List<DaApprouvee> listerApprouvees() {
        return List.copyOf(DAS.values());
    }
}
