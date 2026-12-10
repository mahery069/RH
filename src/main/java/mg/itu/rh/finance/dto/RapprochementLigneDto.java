package mg.itu.rh.finance.dto;

import lombok.Builder;
import lombok.Data;
import mg.itu.rh.finance.model.ResultatMatch;

import java.math.BigDecimal;

@Data
@Builder
public class RapprochementLigneDto {
    private Long idLigneFacture;
    private Long idLigneBc;
    private String designation;

    private BigDecimal qteCommandee;
    private BigDecimal prixCommande;
    private BigDecimal qteAcceptee;   // quantite conforme réception
    private BigDecimal qteFacturee;
    private BigDecimal prixFacture;

    private BigDecimal ecartQte;
    private BigDecimal ecartPrixPct;

    private ResultatMatch resultat;
    private String feu;   // VERT | ORANGE | ROUGE | BLEU
    private String message;
    private boolean exceptionAutorisee;
}
