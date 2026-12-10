package mg.itu.rh.fournisseur.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import mg.itu.rh.fournisseur.repository.FournisseurSpecs;
import mg.itu.rh.socle.JournalService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FournisseurService {

    private final FournisseurRepository repo;
    private final JournalService journal;

    @Transactional(readOnly = true)
    public Page<Fournisseur> rechercher(String motCle, Boolean actif, Pageable pageable) {
        return repo.findAll(FournisseurSpecs.filtre(motCle, actif), pageable);
    }

    @Transactional
    public Fournisseur creer(Fournisseur f) {
        verifier(f);
        if (repo.existsByCode(f.getCode())) {
            throw new RegleMetierException("Le code fournisseur " + f.getCode() + " existe déjà.");
        }
        if (notBlank(f.getNif()) && repo.existsByNif(f.getNif())) {
            throw new RegleMetierException("Ce NIF est déjà utilisé par un autre fournisseur.");
        }
        Fournisseur saved = repo.save(f);
        journal.enregistrer("FOURNISSEUR", saved.getId(), "CREATION", null, "ACTIF", saved.getRaisonSociale());
        return saved;
    }

    @Transactional
    public Fournisseur modifier(Long id, Fournisseur d) {
        Fournisseur f = repo.findById(id).orElseThrow(() -> new RegleMetierException("Fournisseur introuvable."));
        verifier(d);
        if (notBlank(d.getNif()) && repo.existsByNifAndIdNot(d.getNif(), id)) {
            throw new RegleMetierException("Ce NIF est déjà utilisé par un autre fournisseur.");
        }
        f.setRaisonSociale(d.getRaisonSociale());
        f.setAdresse(d.getAdresse());
        f.setTelephone(d.getTelephone());
        f.setEmail(d.getEmail());
        f.setNif(d.getNif());
        f.setStat(d.getStat());
        f.setNumeroTva(d.getNumeroTva());
        f.setNumeroRegistreCommerce(d.getNumeroRegistreCommerce());
        f.setDelaiLivraisonMoyenJours(d.getDelaiLivraisonMoyenJours());
        f.setDelaiPaiementDefautJ(d.getDelaiPaiementDefautJ());
        f.setNoteQualite(d.getNoteQualite());
        f.setCommentaire(d.getCommentaire());
        journal.enregistrer("FOURNISSEUR", id, "MODIFICATION", null, null, f.getRaisonSociale());
        return f;
    }

    /** Pas de suppression : un fournisseur utilisé reste dans l'historique. */
    @Transactional
    public void desactiver(Long id, String motif) {
        if (!notBlank(motif)) throw new RegleMetierException("Un motif est obligatoire pour désactiver un fournisseur.");
        Fournisseur f = repo.findById(id).orElseThrow(() -> new RegleMetierException("Fournisseur introuvable."));
        f.setEstActif(false);
        journal.enregistrer("FOURNISSEUR", id, "DESACTIVATION", "ACTIF", "INACTIF", motif);
    }

    private void verifier(Fournisseur f) {
        if (!notBlank(f.getCode())) throw new RegleMetierException("Le code fournisseur est obligatoire.");
        if (!notBlank(f.getRaisonSociale())) throw new RegleMetierException("La raison sociale est obligatoire.");
        if (notBlank(f.getEmail()) && !f.getEmail().contains("@")) {
            throw new RegleMetierException("L'adresse email du fournisseur est invalide.");
        }
        if (f.getDelaiPaiementDefautJ() != null && f.getDelaiPaiementDefautJ() < 0) {
            throw new RegleMetierException("Le délai de paiement ne peut pas être négatif.");
        }
    }

    private boolean notBlank(String s) { return s != null && !s.isBlank(); }
}
