package mg.itu.rh.fournisseur.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
public class ProformaForm {
    private Long idFournisseur;
    private String referenceFournisseur;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate dateOffre;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate validiteJusquAu;
    private Integer delaiLivraisonJ;
    private Integer delaiPaiementJ;
    private String conditions;
    private List<Ligne> lignes = new ArrayList<>();

    @Data
    public static class Ligne {
        private Long idDaLigne;
        private Long idArticle;
        private String designation;
        private BigDecimal quantite;
        private BigDecimal prixUnitaire;
        private BigDecimal tauxTva;
        private BigDecimal qualiteNote;
    }

    public ProformaSaisieDto versDto() {
        return new ProformaSaisieDto(referenceFournisseur, dateOffre, validiteJusquAu, delaiLivraisonJ,
                delaiPaiementJ, conditions,
                lignes.stream().map(l -> new ProformaSaisieDto.LigneSaisie(l.getIdDaLigne(), l.getIdArticle(),
                        l.getQuantite(), l.getPrixUnitaire(), l.getTauxTva(), l.getQualiteNote())).toList());
    }
}
