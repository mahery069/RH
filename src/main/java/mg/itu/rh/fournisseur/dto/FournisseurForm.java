package mg.itu.rh.fournisseur.dto;

import lombok.Data;
import mg.itu.rh.dossier.model.Fournisseur;

@Data
public class FournisseurForm {
    private String code;
    private String raisonSociale;
    private String adresse;
    private String telephone;
    private String email;
    private String nif;
    private String stat;
    private String numeroTva;
    private String numeroRegistreCommerce;
    private Integer delaiLivraisonMoyenJours;
    private Integer delaiPaiementDefautJ;
    private Integer noteQualite;
    private String commentaire;

    public Fournisseur toEntity() {
        Fournisseur f = new Fournisseur();
        f.setCode(code == null ? null : code.trim());
        f.setRaisonSociale(raisonSociale);
        f.setAdresse(adresse);
        f.setTelephone(telephone);
        f.setEmail(email);
        f.setNif(blankToNull(nif));
        f.setStat(blankToNull(stat));
        f.setNumeroTva(numeroTva);
        f.setNumeroRegistreCommerce(numeroRegistreCommerce);
        f.setDelaiLivraisonMoyenJours(delaiLivraisonMoyenJours);
        f.setDelaiPaiementDefautJ(delaiPaiementDefautJ);
        f.setNoteQualite(noteQualite);
        f.setCommentaire(commentaire);
        return f;
    }

    public static FournisseurForm de(Fournisseur f) {
        FournisseurForm x = new FournisseurForm();
        x.code = f.getCode();
        x.raisonSociale = f.getRaisonSociale();
        x.adresse = f.getAdresse();
        x.telephone = f.getTelephone();
        x.email = f.getEmail();
        x.nif = f.getNif();
        x.stat = f.getStat();
        x.numeroTva = f.getNumeroTva();
        x.numeroRegistreCommerce = f.getNumeroRegistreCommerce();
        x.delaiLivraisonMoyenJours = f.getDelaiLivraisonMoyenJours();
        x.delaiPaiementDefautJ = f.getDelaiPaiementDefautJ();
        x.noteQualite = f.getNoteQualite();
        x.commentaire = f.getCommentaire();
        return x;
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
