package mg.itu.rh.fournisseur.dto;

import mg.itu.rh.fournisseur.model.Consultation;
import mg.itu.rh.fournisseur.model.StatutProforma;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort.LigneDa;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ConsultationDetailVue(Consultation consultation, String referenceDa,
                                    List<InviteVue> invites, List<ProformaVue> proformas,
                                    List<LigneDa> lignesDa) {

    public record InviteVue(Long idFournisseur, String fournisseur, boolean aRepondu) {}

    public record ProformaVue(Long id, Long idFournisseur, String fournisseur,
                              BigDecimal montantHt, BigDecimal montantTtc,
                              Integer delaiLivraisonJ, Integer delaiPaiementJ,
                              LocalDate validiteJusquAu, boolean expire, StatutProforma statut) {}
}
