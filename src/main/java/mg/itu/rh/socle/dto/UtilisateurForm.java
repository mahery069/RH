package mg.itu.rh.socle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UtilisateurForm {

    @NotBlank(message = "Le login est obligatoire")
    @Size(max = 60, message = "60 caracteres maximum")
    private String login;

    /** Obligatoire a la creation, optionnel a la modification (vide = inchange). */
    private String motDePasse;

    @NotNull(message = "Le role est obligatoire")
    private Long roleId;

    private boolean actif = true;

    private Long idEmploye;

    private Long idCandidat;

    // Getters and Setters
    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }

    public Long getIdEmploye() { return idEmploye; }
    public void setIdEmploye(Long idEmploye) { this.idEmploye = idEmploye; }

    public Long getIdCandidat() { return idCandidat; }
    public void setIdCandidat(Long idCandidat) { this.idCandidat = idCandidat; }
}