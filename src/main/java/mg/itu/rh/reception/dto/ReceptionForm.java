package mg.itu.rh.reception.dto;

import mg.itu.rh.reception.service.BonReceptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Form backing object pour la création d'un Bon de Réception. */
public class ReceptionForm {

    @NotNull(message = "Le BC est obligatoire")
    private Long idBc;

    // idBl devient optionnel : on peut créer un nouveau BL via numeroBlFournisseur
    private Long idBl;

    @NotNull(message = "Le dépôt est obligatoire")
    private Long idDepot;

    @NotNull(message = "La date de livraison est obligatoire")
    private LocalDate dateLivraison;

    private String livreurNom;
    private String numeroBlFournisseur;

    @NotEmpty(message = "Au moins une ligne est requise")
    @Valid
    private List<BrLigneForm> lignes = new ArrayList<>();

    // Getters and Setters
    public Long getIdBc() { return idBc; }
    public void setIdBc(Long idBc) { this.idBc = idBc; }

    public Long getIdBl() { return idBl; }
    public void setIdBl(Long idBl) { this.idBl = idBl; }

    public Long getIdDepot() { return idDepot; }
    public void setIdDepot(Long idDepot) { this.idDepot = idDepot; }

    public LocalDate getDateLivraison() { return dateLivraison; }
    public void setDateLivraison(LocalDate dateLivraison) { this.dateLivraison = dateLivraison; }

    public String getLivreurNom() { return livreurNom; }
    public void setLivreurNom(String livreurNom) { this.livreurNom = livreurNom; }

    public String getNumeroBlFournisseur() { return numeroBlFournisseur; }
    public void setNumeroBlFournisseur(String numeroBlFournisseur) { this.numeroBlFournisseur = numeroBlFournisseur; }

    public List<BrLigneForm> getLignes() { return lignes; }
    public void setLignes(List<BrLigneForm> lignes) { this.lignes = lignes; }

    /** Convertit le form en liste de BrLigneInput pour le service. */
    public List<BonReceptionService.BrLigneInput> toBrLigneInputs() {
        List<BonReceptionService.BrLigneInput> result = new ArrayList<>();
        for (BrLigneForm ligne : lignes) {
            result.add(new BonReceptionService.BrLigneInput(
                ligne.getIdBcLigne(),
                ligne.getQteAcceptee(),
                ligne.getQteRefusee(),
                ligne.getQteQuarantaine(),
                ligne.getQteSurplus(),
                ligne.getMotifEcart(),
                ligne.getLot(),
                ligne.getDatePeremption()
            ));
        }
        return result;
    }

    /** Ligne de réception pour le form. */
    public static class BrLigneForm {
        private Long idBcLigne;
        private BigDecimal qteLivree;
        private BigDecimal qteAcceptee;
        private BigDecimal qteRefusee;
        private BigDecimal qteQuarantaine;
        private BigDecimal qteSurplus;
        private String motifEcart;
        private String lot;
        private LocalDate datePeremption;

        public Long getIdBcLigne() { return idBcLigne; }
        public void setIdBcLigne(Long idBcLigne) { this.idBcLigne = idBcLigne; }

        public BigDecimal getQteLivree() { return qteLivree; }
        public void setQteLivree(BigDecimal qteLivree) { this.qteLivree = qteLivree; }

        public BigDecimal getQteAcceptee() { return qteAcceptee; }
        public void setQteAcceptee(BigDecimal qteAcceptee) { this.qteAcceptee = qteAcceptee; }

        public BigDecimal getQteRefusee() { return qteRefusee; }
        public void setQteRefusee(BigDecimal qteRefusee) { this.qteRefusee = qteRefusee; }

        public BigDecimal getQteQuarantaine() { return qteQuarantaine; }
        public void setQteQuarantaine(BigDecimal qteQuarantaine) { this.qteQuarantaine = qteQuarantaine; }

        public BigDecimal getQteSurplus() { return qteSurplus; }
        public void setQteSurplus(BigDecimal qteSurplus) { this.qteSurplus = qteSurplus; }

        public String getMotifEcart() { return motifEcart; }
        public void setMotifEcart(String motifEcart) { this.motifEcart = motifEcart; }

        public String getLot() { return lot; }
        public void setLot(String lot) { this.lot = lot; }

        public LocalDate getDatePeremption() { return datePeremption; }
        public void setDatePeremption(LocalDate datePeremption) { this.datePeremption = datePeremption; }
    }
}