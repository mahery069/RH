package mg.itu.rh.achat.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.achat.model.*;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.repository.DemandeAchatRepository;
import mg.itu.rh.achat.repository.LigneBonCommandeRepository;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.fournisseur.model.Proforma;
import mg.itu.rh.fournisseur.model.ProformaLigne;
import mg.itu.rh.fournisseur.model.StatutProforma;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort.DaApprouvee;
import mg.itu.rh.fournisseur.port.DemandeAchatQueryPort.LigneDa;
import mg.itu.rh.fournisseur.model.FournisseurArticle;
import mg.itu.rh.fournisseur.repository.FournisseurArticleRepository;
import mg.itu.rh.fournisseur.repository.ProformaRepository;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.socle.EmailService;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.NotificationService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import mg.itu.rh.socle.UtilisateurCourant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BonCommandeService {

    public record ModifLigne(Long idLigne, Integer quantite, BigDecimal prixUnitaire) {}

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private final BonCommandeRepository bcRepo;
    private final LigneBonCommandeRepository ligneRepository;
    private final DemandeAchatRepository daRepo;
    private final FournisseurRepository fournisseurRepo;
    private final ProformaRepository proformaRepo;
    private final DemandeAchatQueryPort daPort;
    private final EntityManager em;
    private final SequenceNumerotationService numerotation;
    private final JournalService journal;
    private final NotificationService notifications;
    private final UtilisateurCourant user;
    private final BonCommandePdfService pdfService;
    private final EmailService emailService;
    private final FournisseurArticleRepository fournisseurArticleRepo;

    /** Un BC est créé APPROUVE par la décision de la DG. Il ne crée aucun stock. */
    @Transactional
    public BonCommande creerDepuisProforma(Long idProforma) {
        Proforma p = proformaRepo.findById(idProforma)
                .orElseThrow(() -> new RegleMetierException("Pro-forma introuvable."));
        if (p.getStatut() != StatutProforma.RETENUE) {
            throw new RegleMetierException("Seul un pro-forma retenu peut donner un bon de commande.");
        }
        if (bcRepo.existsByIdProforma(idProforma)) {
            throw new RegleMetierException("Un bon de commande existe déjà pour ce pro-forma.");
        }
        Long idDa = p.getConsultation().getIdDa();
        DaApprouvee da = daPort.trouverApprouvee(idDa)
                .orElseThrow(() -> new RegleMetierException("La demande d'achat n'est plus approuvée."));
        DemandeAchat demande = daRepo.findById(idDa)
                .orElseThrow(() -> new RegleMetierException("Demande d'achat " + idDa + " introuvable en base."));
        Map<Long, LigneDa> lignesDa = da.lignes().stream()
                .collect(Collectors.toMap(LigneDa::idLigne, Function.identity()));

        BonCommande bc = new BonCommande();
        bc.setReference(numerotation.genererNumero("BC"));
        bc.setStatut(StatutBonCommande.APPROUVE);
        bc.setDemandeAchat(demande);
        bc.setFournisseur(p.getFournisseur());
        bc.setDateCommande(LocalDate.now());
        bc.setDateLivraisonPrevie(p.getDateLivraisonPrevue());
        bc.setIdProforma(p.getId());
        bc.setDelaiPaiementJ(p.getDelaiPaiementJ());
        bc.setConditions(p.getConditions());
        bc.setVersion(1);
        bc.setVersionCourante(true);

        for (ProformaLigne pl : p.getLignes()) {
            LigneDa ld = lignesDa.get(pl.getIdDaLigne());
            String designation = ld != null ? ld.designation() : "Article " + pl.getIdArticle();
            LigneBonCommande l = new LigneBonCommande(
                    designation.length() > 100 ? designation.substring(0, 100) : designation,
                    quantiteEntiere(pl.getQuantite(), designation), pl.getPrixUnitaire());
            l.setBonCommande(bc);
            l.setIdArticle(pl.getIdArticle());
            l.setIdDaLigne(pl.getIdDaLigne());
            l.setTauxTva(pl.getTauxTva());                          // taux historique recopié
            l.setLigneDemandeAchat(em.find(LigneDemandeAchat.class, pl.getIdDaLigne())); // null si absent
            bc.getLignes().add(l);
        }
        calculerTotaux(bc);
        bc = bcRepo.save(bc);
        mettreAJourHistoriquePrix(bc, p);

        demande.setStatut(StatutDemandeAchat.CONVERTIE_EN_BC);
        journal.enregistrer("BON_COMMANDE", bc.getId(), "CREATION", null, "APPROUVE",
                "Depuis le pro-forma " + p.getId() + ", " + bc.getMontantTtc() + " Ar TTC");
        notifications.notifierRole("ACHETEUR",
                "Le BC " + bc.getReference() + " est approuvé et prêt à être envoyé.",
                "/bons-commande/" + bc.getId());
        return bc;
    }

    /** Historique des prix par article et par fournisseur (Should spec §2). Sans effet tant que idArticle est null (M5). */
    private void mettreAJourHistoriquePrix(BonCommande bc, Proforma p) {
        for (LigneBonCommande l : bc.getLignes()) {
            if (l.getIdArticle() == null) continue;
            FournisseurArticle fa = fournisseurArticleRepo
                    .findByFournisseurIdAndIdArticle(bc.getFournisseur().getId(), l.getIdArticle())
                    .orElseGet(() -> {
                        FournisseurArticle n = new FournisseurArticle();
                        n.setFournisseur(bc.getFournisseur());
                        n.setIdArticle(l.getIdArticle());
                        return n;
                    });
            fa.setDernierPrix(l.getPrixUnitaire());
            fa.setDelaiLivraisonMoyenJ(p.getDelaiLivraisonJ());
            fournisseurArticleRepo.save(fa);
        }
    }

    @Transactional
    public BonCommande marquerEnvoye(Long idBc) {
        RolesAchat.exiger(user, RolesAchat.ACHAT, "Seul le service achat peut envoyer un bon de commande.");
        BonCommande bc = charger(idBc);
        if (bc.getStatut() != StatutBonCommande.APPROUVE) {
            throw new RegleMetierException("Seul un BC approuvé peut être envoyé.");
        }
        bc.setStatut(StatutBonCommande.ENVOYE);
        journal.enregistrer("BON_COMMANDE", idBc, "ENVOI", "APPROUVE", "ENVOYE", null);
        envoyerPdfParEmail(bc);
        return bc;
    }

    /** WOW 2 bis : PDF du BC (QR code) envoyé au fournisseur par email. */
    private void envoyerPdfParEmail(BonCommande bc) {
        String destinataire = bc.getFournisseur() != null ? bc.getFournisseur().getEmail() : null;
        if (destinataire == null || destinataire.isBlank()) {
            log.warn("BC {} : pas d'email fournisseur, PDF non envoyé", bc.getReference());
            return;
        }
        try {
            byte[] pdf = pdfService.genererPdf(bc);
            String html = "<p>Bonjour,</p>"
                    + "<p>Veuillez trouver ci-joint le bon de commande <b>" + bc.getReference()
                    + "</b> (version " + bc.getVersion() + ") émis par IT University.</p>"
                    + "<p>Merci de confirmer la bonne réception de ce document.</p>";
            emailService.envoyerHtmlAvecPiecesJointes(destinataire,
                    "Bon de commande " + bc.getReference(), html,
                    List.of(new EmailService.PieceJointe(bc.getReference() + ".pdf", pdf, "application/pdf")));
        } catch (Exception e) {
            log.error("Échec de la génération/envoi du PDF du BC {} : {}", bc.getReference(), e.getMessage());
        }
    }

    /** Toute modification d'un BC approuvé crée une version n+1 ; l'ancienne reste en lecture seule. */
    @Transactional
    public BonCommande creerAvenant(Long idBc, List<ModifLigne> modifs, String motif) {
        RolesAchat.exiger(user, RolesAchat.ACHAT, "Seul le service achat peut créer un avenant.");
        BonCommande v = charger(idBc);
        if (!v.isVersionCourante()) {
            throw new RegleMetierException("Seule la version courante d'un BC peut être modifiée.");
        }
        if (v.getStatut() != StatutBonCommande.APPROUVE && v.getStatut() != StatutBonCommande.ENVOYE) {
            throw new RegleMetierException("Un avenant n'est possible que sur un BC approuvé ou envoyé, sans réception commencée.");
        }
        if (motif == null || motif.isBlank()) throw new RegleMetierException("Le motif de l'avenant est obligatoire.");
        if (modifs == null || modifs.isEmpty()) throw new RegleMetierException("Aucune modification à appliquer.");

        Long racineId = v.getIdBcOrigine() != null ? v.getIdBcOrigine() : v.getId();
        if (bcRepo.existsByIdBcOrigineAndStatut(racineId, StatutBonCommande.SOUMIS)) {
            throw new RegleMetierException("Un avenant est déjà en attente d'approbation.");
        }
        BonCommande racine = racineId.equals(v.getId()) ? v : charger(racineId);

        Map<Long, ModifLigne> parLigne = modifs.stream()
                .collect(Collectors.toMap(ModifLigne::idLigne, Function.identity()));
        for (Long idLigne : parLigne.keySet()) {
            if (v.getLignes().stream().noneMatch(l -> idLigne.equals(l.getId()))) {
                throw new RegleMetierException("La ligne " + idLigne + " n'appartient pas à ce BC.");
            }
        }

        BonCommande n = new BonCommande();
        int version = v.getVersion() + 1;
        n.setReference(racine.getReference() + "-V" + version);
        n.setReferenceAvenant(n.getReference());
        n.setVersion(version);
        n.setIdBcOrigine(racineId);
        n.setStatut(StatutBonCommande.SOUMIS);
        n.setVersionCourante(false);                 // le devient à l'approbation
        n.setDemandeAchat(v.getDemandeAchat());
        n.setFournisseur(v.getFournisseur());
        n.setDateCommande(LocalDate.now());
        n.setDateLivraisonPrevie(v.getDateLivraisonPrevie());
        n.setIdProforma(v.getIdProforma());
        n.setDelaiPaiementJ(v.getDelaiPaiementJ());
        n.setConditions(v.getConditions());

        for (LigneBonCommande o : v.getLignes()) {
            ModifLigne m = parLigne.get(o.getId());
            Integer q = m != null && m.quantite() != null ? m.quantite() : o.getQuantite();
            BigDecimal prix = m != null && m.prixUnitaire() != null ? m.prixUnitaire() : o.getPrixUnitaire();
            if (q <= 0) throw new RegleMetierException("La quantité de chaque ligne doit rester supérieure à 0.");
            LigneBonCommande l = new LigneBonCommande(o.getDesignation(), q, prix);
            l.setBonCommande(n);
            l.setIdArticle(o.getIdArticle());
            l.setIdDaLigne(o.getIdDaLigne());
            l.setTauxTva(o.getTauxTva());
            l.setLigneDemandeAchat(o.getLigneDemandeAchat());
            n.getLignes().add(l);
        }
        calculerTotaux(n);
        n = bcRepo.save(n);
        journal.enregistrer("BON_COMMANDE", n.getId(), "AVENANT", null, "SOUMIS",
                "Version " + version + " de " + racine.getReference() + " : " + motif);
        notifications.notifierRole("DIRECTION_GENERALE",
                "Avenant " + n.getReference() + " à approuver.", "/bons-commande/" + n.getId());
        return n;
    }

    @Transactional
    public BonCommande approuverAvenant(Long idAvenant) {
        RolesAchat.exiger(user, RolesAchat.DG, "Seule la Direction générale peut approuver un avenant.");
        BonCommande n = charger(idAvenant);
        if (n.getStatut() != StatutBonCommande.SOUMIS || n.getIdBcOrigine() == null) {
            throw new RegleMetierException("Ce BC n'est pas un avenant en attente d'approbation.");
        }
        Long racineId = n.getIdBcOrigine();
        bcRepo.findById(racineId).ifPresent(r -> r.setVersionCourante(false));
        for (BonCommande autre : bcRepo.findByIdBcOrigine(racineId)) {
            if (!autre.getId().equals(n.getId())) autre.setVersionCourante(false);
        }
        n.setStatut(StatutBonCommande.APPROUVE);
        n.setVersionCourante(true);
        journal.enregistrer("BON_COMMANDE", idAvenant, "APPROBATION_AVENANT", "SOUMIS", "APPROUVE", null);
        return n;
    }

    // ---------- méthodes existantes (contrôleur M1 / démo) ----------

    @Transactional
    public BonCommande creerDepuisDemande(Long idDemande, Long idFournisseur) {
        DemandeAchat demande = daRepo.findById(idDemande)
                .orElseThrow(() -> new IllegalArgumentException("Demande non trouvée"));

        if (demande.getStatut() != mg.itu.rh.achat.model.StatutDemandeAchat.VALIDEE_DG) {
            throw new IllegalStateException("Seule une demande validée par la DG peut être convertie en BC");
        }

        Fournisseur fournisseur = fournisseurRepo.findById(idFournisseur)
                .orElseThrow(() -> new IllegalArgumentException("Fournisseur non trouvé"));

        String reference = numerotation.genererNumero("BC");

        BonCommande bc = new BonCommande();
        bc.setReference(reference);
        bc.setDemandeAchat(demande);
        bc.setFournisseur(fournisseur);
        bc.setStatut(StatutBonCommande.BROUILLON);
        bc.setDateCommande(LocalDate.now());
        bc.setVersion(1);
        bc.setVersionCourante(true);

        List<LigneBonCommande> lignesBC = demande.getLignes().stream()
                .map(ligneDA -> {
                    LigneBonCommande ligneBC = new LigneBonCommande();
                    ligneBC.setDesignation(ligneDA.getDesignation());
                    ligneBC.setQuantite(ligneDA.getQuantite());
                    ligneBC.setPrixUnitaire(ligneDA.getPrixUnitaireEstime());
                    ligneBC.setQuantiteLivree(0);
                    ligneBC.setQuantiteFacturee(0);
                    ligneBC.setLigneDemandeAchat(ligneDA);
                    ligneBC.setIdDaLigne(ligneDA.getId());
                    return ligneBC;
                })
                .collect(Collectors.toList());

        BonCommande savedBC = bcRepo.save(bc);

        for (LigneBonCommande ligne : lignesBC) {
            ligne.setBonCommande(savedBC);
            ligneRepository.save(ligne);
            savedBC.addLigne(ligne);
        }

        demande.setStatut(mg.itu.rh.achat.model.StatutDemandeAchat.CONVERTIE_EN_BC);
        daRepo.save(demande);

        return savedBC;
    }

    @Transactional
    public BonCommande envoyer(Long id) {
        BonCommande bc = bcRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));
        if (bc.getStatut() != StatutBonCommande.BROUILLON) {
            throw new IllegalStateException("Le BC doit être en brouillon pour être envoyé");
        }
        bc.setStatut(StatutBonCommande.ENVOYE);
        return bcRepo.save(bc);
    }

    @Transactional
    public BonCommande accepter(Long id) {
        BonCommande bc = bcRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));
        if (bc.getStatut() != StatutBonCommande.ENVOYE) {
            throw new IllegalStateException("Le BC doit être envoyé pour être accepté");
        }
        bc.setStatut(StatutBonCommande.ACCEPTE);
        return bcRepo.save(bc);
    }

    @Transactional
    public BonCommande rejeter(Long id) {
        BonCommande bc = bcRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));
        if (bc.getStatut() != StatutBonCommande.ENVOYE) {
            throw new IllegalStateException("Le BC doit être envoyé pour être rejeté");
        }
        bc.setStatut(StatutBonCommande.REJETE);
        return bcRepo.save(bc);
    }

    @Transactional
    public BonCommande annuler(Long id) {
        BonCommande bc = bcRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));
        if (bc.getStatut() == StatutBonCommande.ANNULE ||
            bc.getStatut() == StatutBonCommande.TOTALEMENT_LIVRE) {
            throw new IllegalStateException("Ce BC ne peut pas être annulé");
        }
        bc.setStatut(StatutBonCommande.ANNULE);
        return bcRepo.save(bc);
    }

    @Transactional
    public BonCommande marquerLivraisonPartielle(Long id) {
        BonCommande bc = bcRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));
        if (bc.getStatut() != StatutBonCommande.ACCEPTE) {
            throw new IllegalStateException("Le BC doit être accepté pour marquer une livraison");
        }
        bc.setStatut(StatutBonCommande.PARTIELLEMENT_LIVRE);
        return bcRepo.save(bc);
    }

    @Transactional
    public BonCommande marquerLivraisonTotale(Long id) {
        BonCommande bc = bcRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));
        if (bc.getStatut() != StatutBonCommande.ACCEPTE &&
            bc.getStatut() != StatutBonCommande.PARTIELLEMENT_LIVRE) {
            throw new IllegalStateException("Le BC doit être accepté pour marquer une livraison totale");
        }
        bc.setStatut(StatutBonCommande.TOTALEMENT_LIVRE);
        return bcRepo.save(bc);
    }

    public BonCommande findById(Long id) {
        return bcRepo.findById(id).orElse(null);
    }

    public List<BonCommande> findAll() {
        return bcRepo.findAll();
    }

    public List<BonCommande> findByStatut(StatutBonCommande statut) {
        return bcRepo.findByStatut(statut);
    }

    public List<BonCommande> findByDemandeAchat(Long idDemande) {
        return bcRepo.findByDemandeAchatId(idDemande);
    }

    // ---------- outils ----------

    private BonCommande charger(Long id) {
        return bcRepo.findById(id).orElseThrow(() -> new RegleMetierException("Bon de commande introuvable."));
    }

    private int quantiteEntiere(BigDecimal q, String designation) {
        try {
            return q.intValueExact();
        } catch (ArithmeticException e) {
            throw new RegleMetierException("Quantité fractionnaire non supportée pour « " + designation
                    + " » (" + q + ") : les lignes de BC sont en nombres entiers.");
        }
    }

    private void calculerTotaux(BonCommande bc) {
        BigDecimal ht = BigDecimal.ZERO;
        BigDecimal tva = BigDecimal.ZERO;
        for (LigneBonCommande l : bc.getLignes()) {
            BigDecimal lht = l.getPrixUnitaire().multiply(BigDecimal.valueOf(l.getQuantite()));
            BigDecimal taux = l.getTauxTva() == null ? BigDecimal.ZERO : l.getTauxTva();
            ht = ht.add(lht);
            tva = tva.add(lht.multiply(taux).divide(CENT, 2, RoundingMode.HALF_UP));
        }
        ht = ht.setScale(2, RoundingMode.HALF_UP);
        bc.setMontantHt(ht);
        bc.setMontantTva(tva);
        bc.setMontantTtc(ht.add(tva));
        bc.setMontantTotal(ht);        // montantTotal existant = HT ; vérifie que le code existant l'attend ainsi
    }
}
