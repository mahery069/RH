package mg.itu.rh.besoin.event;

/**
 * Publie quand la RH lance le recrutement (demande au statut LANCEE).
 * Le module 2 s'abonne avec @EventListener pour proposer la creation de l'offre.
 */
public record DemandeLanceeEvent(Long idDemande) {
}
