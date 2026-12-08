package mg.itu.rh.besoin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DepartementForm {

    @NotBlank(message = "Le code est obligatoire")
    @Size(max = 30, message = "30 caracteres maximum")
    private String code;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 150, message = "150 caracteres maximum")
    private String nom;

    private Long parentId;

    private Long idResponsable;

    private boolean actif = true;

    // Getters and Setters
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }

    public Long getIdResponsable() { return idResponsable; }
    public void setIdResponsable(Long idResponsable) { this.idResponsable = idResponsable; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
}
