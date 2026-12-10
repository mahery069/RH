package mg.itu.rh.finance.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class TresoreriePrevisionnelleDto {
    private LocalDate date;
    private BigDecimal decaissements;  // échéances fournisseurs
    private BigDecimal encaissements;  // factures clients
    private BigDecimal soldePrevisionnel;
}
