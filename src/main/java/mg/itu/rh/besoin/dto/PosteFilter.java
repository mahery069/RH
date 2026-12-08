package mg.itu.rh.besoin.dto;

import mg.itu.rh.besoin.model.StatutPoste;

public class PosteFilter {
    private String code;
    private String intitule;
    private Long departementId;
    private StatutPoste statut;
    /** true = au moins une place vacante, false = aucune place vacante, null = tous. */
    private Boolean vacant;

    // Getters and Setters
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getIntitule() { return intitule; }
    public void setIntitule(String intitule) { this.intitule = intitule; }

    public Long getDepartementId() { return departementId; }
    public void setDepartementId(Long departementId) { this.departementId = departementId; }

    public StatutPoste getStatut() { return statut; }
    public void setStatut(StatutPoste statut) { this.statut = statut; }

    public Boolean getVacant() { return vacant; }
    public void setVacant(Boolean vacant) { this.vacant = vacant; }
}
