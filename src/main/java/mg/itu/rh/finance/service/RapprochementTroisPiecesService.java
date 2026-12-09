package mg.itu.rh.finance.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.LigneBonCommande;
import mg.itu.rh.achat.model.LigneBonReception;
import mg.itu.rh.achat.model.StatutReception;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.repository.BonReceptionRepository;
import mg.itu.rh.achat.repository.LigneBonCommandeRepository;
import mg.itu.rh.achat.repository.LigneBonReceptionRepository;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.dto.RapprochementLigneDto;
import mg.itu.rh.finance.model.ExceptionRapprochement;
import mg.itu.rh.finance.model.Facture;
import mg.itu.rh.finance.model.LigneFacture;
import mg.itu.rh.finance.model.ResultatMatch;
import mg.itu.rh.finance.model.StatutFacture;
import mg.itu.rh.finance.repository.ExceptionRapprochementRepository;
import mg.itu.rh.finance.repository.FactureRepository;
import mg.itu.rh.finance.repository.LigneFactureRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.ParametreService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Rapprochement 3 pièces : BC × Réception (quantité conforme) × Facture.
 * Produit les feux tricolores du WOW 4.
 *
 * IMPORTANT : utilise les modèles réels de mg.itu.rh.achat (BC / BR),
 * pas des stubs.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class RapprochementTroisPiecesService {

    @Qualifier("factureFinanceRepository")
    private final FactureRepository factureRepo;
    @Qualifier("financeLigneFactureRepository")
    private final LigneFactureRepository ligneFactureRepo;
    private final ExceptionRapprochementRepository exceptionRepo;
    private final BonCommandeRepository bcRepo;
    private final BonReceptionRepository brRepo;
    private final LigneBonCommandeRepository ligneBcRepo;
    private final LigneBonReceptionRepository ligneBrRepo;
    private final ParametreService parametreService;
    private final JournalService journal;
    private final UtilisateurCourant utilisateurCourant;

    @Transactional(readOnly = true)
    public List<RapprochementLigneDto> comparer(Long idFacture) {
        Facture facture = factureRepo.findById(idFacture)
                .orElseThrow(() -> new RegleMetierException("Facture introuvable : " + idFacture));

        BigDecimal tolPrix = parametreService.getDecimal("TOLERANCE_PRIX_PCT").orElse(new BigDecimal("2"));
        BigDecimal tolQte = parametreService.getDecimal("TOLERANCE_QTE_PCT").orElse(BigDecimal.ZERO);

        // Map ligne BC → données
        Map<Long, LigneBonCommande> mapBc = new HashMap<>();
        if (facture.getBonCommande() != null) {
            ligneBcRepo.findByBonCommandeId(facture.getBonCommande().getId())
                    .forEach(l -> mapBc.put(l.getId(), l));
        }

        // Quantité acceptée (conforme) cumulée par ligne BC, via tous les BR validés
        Map<Long, BigDecimal> qteAccepteeParLigneBc = new HashMap<>();
        if (facture.getBonCommande() != null) {
            List<BonReception> brs = brRepo.findByBonCommandeId(facture.getBonCommande().getId());
            for (BonReception br : brs) {
                if (br.getStatut() != StatutReception.RECEPTION_COMPLETE
                        && br.getStatut() != StatutReception.RECEPTION_PARTIELLE) {
                    continue;
                }
                for (LigneBonReception lbr : ligneBrRepo.findByBonReceptionId(br.getId())) {
                    if (lbr.getLigneBonCommande() == null) continue;
                    Long idLigneBc = lbr.getLigneBonCommande().getId();
                    int conforme = lbr.getQuantiteConforme() != null
                            ? lbr.getQuantiteConforme()
                            : (lbr.getQuantiteRecue() != null ? lbr.getQuantiteRecue() : 0);
                    qteAccepteeParLigneBc.merge(idLigneBc, BigDecimal.valueOf(conforme), BigDecimal::add);
                }
            }
        }

        Set<Long> lignesAvecException = exceptionRepo.findByIdFacture(idFacture).stream()
                .map(ExceptionRapprochement::getIdLigneFacture)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<RapprochementLigneDto> result = new ArrayList<>();

        for (LigneFacture lf : facture.getLignes()) {
            // Tentative de lien : via id stocké en designation ou via ordre — le modèle finance
            // actuel n'a pas id_ligne_bc. On matche par designation si possible.
            LigneBonCommande bcLigne = trouverLigneBc(lf, mapBc);

            BigDecimal qteCommandee = bcLigne != null && bcLigne.getQuantite() != null
                    ? BigDecimal.valueOf(bcLigne.getQuantite()) : BigDecimal.ZERO;
            BigDecimal prixCommande = bcLigne != null && bcLigne.getPrixUnitaire() != null
                    ? bcLigne.getPrixUnitaire() : BigDecimal.ZERO;
            BigDecimal qteAcceptee = bcLigne != null
                    ? qteAccepteeParLigneBc.getOrDefault(bcLigne.getId(), BigDecimal.ZERO)
                    : BigDecimal.ZERO;

            BigDecimal qteFacturee = lf.getQuantite() != null
                    ? BigDecimal.valueOf(lf.getQuantite()) : BigDecimal.ZERO;
            BigDecimal prixFacture = lf.getPrixUnitaireHt() != null
                    ? lf.getPrixUnitaireHt() : BigDecimal.ZERO;

            BigDecimal ecartQte = qteFacturee.subtract(qteAcceptee);
            BigDecimal ecartPrixPct = BigDecimal.ZERO;
            if (prixCommande.signum() > 0) {
                ecartPrixPct = prixFacture.subtract(prixCommande).abs()
                        .multiply(BigDecimal.valueOf(100))
                        .divide(prixCommande, 2, RoundingMode.HALF_UP);
            }

            boolean exception = lignesAvecException.contains(lf.getId());
            ResultatMatch match;
            String feu;
            String message;

            if (exception) {
                match = ResultatMatch.EXCEPTION_AUTORISEE;
                feu = "BLEU";
                message = "Exception autorisée par Finance";
            } else if (qteAcceptee.signum() == 0 && qteFacturee.signum() > 0) {
                match = ResultatMatch.NON_RECU;
                feu = "ROUGE";
                message = "Aucune réception conforme pour cette ligne — facture non payable";
            } else if (ecartQte.signum() > 0) {
                boolean dansTol = tolQte.signum() > 0
                        && qteAcceptee.signum() > 0
                        && ecartQte.multiply(BigDecimal.valueOf(100))
                        .divide(qteAcceptee, 2, RoundingMode.HALF_UP)
                        .compareTo(tolQte) <= 0;
                match = ResultatMatch.ECART_QTE;
                feu = dansTol ? "ORANGE" : "ROUGE";
                message = "Qté facturée (" + qteFacturee + ") > acceptée (" + qteAcceptee + ")";
            } else if (ecartPrixPct.compareTo(tolPrix) > 0) {
                match = ResultatMatch.ECART_PRIX;
                feu = "ROUGE";
                message = "Écart prix " + ecartPrixPct + "% > tolérance " + tolPrix + "%";
            } else if (ecartPrixPct.signum() > 0) {
                match = ResultatMatch.ECART_PRIX;
                feu = "ORANGE";
                message = "Écart prix " + ecartPrixPct + "% dans la tolérance";
            } else {
                match = ResultatMatch.OK;
                feu = "VERT";
                message = "OK";
            }

            result.add(RapprochementLigneDto.builder()
                    .idLigneFacture(lf.getId())
                    .idLigneBc(bcLigne != null ? bcLigne.getId() : null)
                    .designation(lf.getDesignation())
                    .qteCommandee(qteCommandee)
                    .prixCommande(prixCommande)
                    .qteAcceptee(qteAcceptee)
                    .qteFacturee(qteFacturee)
                    .prixFacture(prixFacture)
                    .ecartQte(ecartQte)
                    .ecartPrixPct(ecartPrixPct)
                    .resultat(match)
                    .feu(feu)
                    .message(message)
                    .exceptionAutorisee(exception)
                    .build());
        }
        return result;
    }

    public Facture appliquer(Long idFacture) {
        Facture facture = factureRepo.findById(idFacture)
                .orElseThrow(() -> new RegleMetierException("Facture introuvable"));

        if (facture.getStatut() == StatutFacture.VALIDEE
                || facture.getStatut() == StatutFacture.PAYEE
                || facture.getStatut() == StatutFacture.PARTIELLEMENT_PAYEE) {
            throw new RegleMetierException("Facture déjà validée ou payée — rapprochement impossible");
        }

        List<RapprochementLigneDto> lignes = comparer(idFacture);
        boolean bloque = lignes.stream().anyMatch(l -> "ROUGE".equals(l.getFeu()));

        if (bloque) {
            facture.setStatut(StatutFacture.BLOQUEE);
            facture.setMotifBlocage("Écarts hors tolérance (rapprochement 3 pièces)");
        } else {
            facture.setStatut(StatutFacture.RAPPROCHEE);
            facture.setMotifBlocage(null);
        }
        factureRepo.save(facture);

        journal.enregistrer("FACTURE", idFacture, "RAPPROCHEMENT",
                null, facture.getStatut().name(), facture.getReference());
        return facture;
    }

    public void autoriserException(Long idFacture, Long idLigneFacture, String motif) {
        if (motif == null || motif.isBlank()) {
            throw new RegleMetierException("Le motif de l'exception est obligatoire");
        }
        if (!factureRepo.existsById(idFacture)) {
            throw new RegleMetierException("Facture introuvable");
        }
        Long userId = utilisateurCourant.getId();
        if (userId == null) {
            throw new RegleMetierException("Utilisateur non authentifié");
        }

        ExceptionRapprochement exc = new ExceptionRapprochement();
        exc.setIdFacture(idFacture);
        exc.setIdLigneFacture(idLigneFacture);
        exc.setTypeException("ECART_RAPPROCHEMENT");
        exc.setMotif(motif.trim());
        exc.setIdAutorisePar(userId);
        exc.setDateAutorisation(LocalDateTime.now());
        exceptionRepo.save(exc);

        appliquer(idFacture);
        journal.enregistrer("FACTURE", idFacture, "EXCEPTION", null, motif, "ligne=" + idLigneFacture);
    }

    public Facture valider(Long idFacture) {
        Facture facture = factureRepo.findById(idFacture)
                .orElseThrow(() -> new RegleMetierException("Facture introuvable"));

        if (facture.getStatut() == StatutFacture.VALIDEE
                || facture.getStatut() == StatutFacture.PAYEE) {
            throw new RegleMetierException("Facture déjà validée");
        }

        List<RapprochementLigneDto> lignes = comparer(idFacture);
        if (lignes.stream().anyMatch(l -> "ROUGE".equals(l.getFeu()))) {
            throw new RegleMetierException(
                    "Impossible de valider : des lignes sont encore en rouge. Autorisez une exception ou corrigez.");
        }

        facture.setStatut(StatutFacture.VALIDEE);
        factureRepo.save(facture);
        journal.enregistrer("FACTURE", idFacture, "VALIDATION",
                StatutFacture.RAPPROCHEE.name(), StatutFacture.VALIDEE.name(), facture.getReference());
        return facture;
    }

    private LigneBonCommande trouverLigneBc(LigneFacture lf, Map<Long, LigneBonCommande> mapBc) {
        // Match par désignation (le modèle finance.LigneFacture n'a pas encore id_ligne_bc en Java)
        if (lf.getDesignation() == null) return null;
        return mapBc.values().stream()
                .filter(l -> lf.getDesignation().equalsIgnoreCase(l.getDesignation()))
                .findFirst()
                .orElse(null);
    }
}
