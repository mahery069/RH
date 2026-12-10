package mg.itu.rh.fournisseur.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.dossier.model.Fournisseur;
import mg.itu.rh.dossier.repository.FournisseurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class FournisseurDonneesInitiales implements CommandLineRunner {

    private final FournisseurRepository repo;

    @Override
    @Transactional
    public void run(String... args) {
        creer("MIN-01", "Minoterie Antsirabe",        "Antsirabe",       "0340000001", 3, 30, 4);
        creer("MIN-02", "Moulins du Vakinankaratra",  "Antsirabe",       "0340000002", 5, 60, 3);
        creer("MIN-03", "Grands Moulins de Tana",     "Antananarivo",    "0340000003", 2, 0,  5);
        creer("INF-01", "Info Center Analakely",      "Antananarivo",    "0340000004", 1, 15, 4);
        creer("INF-02", "Micro Services Madagascar",  "Antananarivo",    "0340000005", 2, 30, 3);
        creer("INF-03", "Digital Supply Mada",        "Antananarivo",    "0340000006", 4, 60, 4);
    }

    private void creer(String code, String nom, String ville, String tel,
                       int delaiLiv, int delaiPaie, int note) {
        if (repo.existsByCode(code)) return;
        Fournisseur f = new Fournisseur(code, nom);
        f.setAdresse(ville);
        f.setTelephone(tel);
        f.setEmail(code.toLowerCase() + "@exemple.mg");
        f.setNif("NIF" + code.replace("-", ""));
        f.setStat("STAT" + code.replace("-", ""));
        f.setDelaiLivraisonMoyenJours(delaiLiv);
        f.setDelaiPaiementDefautJ(delaiPaie);
        f.setNoteQualite(note);
        repo.save(f);
    }
}
