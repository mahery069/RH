package mg.itu.rh.contrat.dto;

import lombok.Data;
import mg.itu.rh.contrat.model.Contrat;

import java.time.LocalDate;

@Data
public class ContratVue {
    private Long id;
    private String numero;
    private String employeMatricule;
    private String employeNom;
    private String employePrenom;
    private String typeContratLibelle;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private String statut;
    private LocalDate dateSignature;
    private String motifFin;

    public ContratVue(Contrat c) {
        this.id = c.getId();
        this.numero = c.getNumero();
        if (c.getEmploye() != null) {
            this.employeMatricule = c.getEmploye().getMatricule();
            this.employeNom = c.getEmploye().getNom();
            this.employePrenom = c.getEmploye().getPrenom();
        }
        if (c.getTypeContrat() != null) {
            this.typeContratLibelle = c.getTypeContrat().getLibelle();
        }
        this.dateDebut = c.getDateDebut();
        this.dateFin = c.getDateFin();
        this.statut = c.getStatut() != null ? c.getStatut().name() : null;
        this.dateSignature = c.getDateSignature();
        this.motifFin = c.getMotifFin();
    }
}
