package mg.itu.rh.embauche.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ConditionForm {

    @NotBlank(message = "Le code est obligatoire")
    @Size(max = 40)
    private String code;

    @NotBlank(message = "Le libelle est obligatoire")
    @Size(max = 255)
    private String libelle;

    private boolean obligatoire = true;

    private int ordre;

    // Getters and Setters
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public boolean isObligatoire() { return obligatoire; }
    public void setObligatoire(boolean obligatoire) { this.obligatoire = obligatoire; }

    public int getOrdre() { return ordre; }
    public void setOrdre(int ordre) { this.ordre = ordre; }
}