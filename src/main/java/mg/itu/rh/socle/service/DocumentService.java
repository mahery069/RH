package mg.itu.rh.socle.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.DocumentEmploye;
import mg.itu.rh.contrat.repository.DocumentEmployeRepository;
import mg.itu.rh.dossier.model.HabilitationDossier;
import mg.itu.rh.dossier.port.DossierAccessPort;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Document;
import mg.itu.rh.socle.model.TypeDocument;
import mg.itu.rh.socle.repository.DocumentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentService {

    private static final Set<String> EXTENSIONS_AUTORISEES = Set.of("pdf", "png", "jpg", "jpeg");
    private static final Set<String> ROLES_ACCES_TOTAL = Set.of("RH", "DIRECTION", "ADMIN");

    private final DocumentRepository repo;
    private final DocumentEmployeRepository documentEmployeRepo;
    private final DossierAccessPort dossierAccess;
    private final UtilisateurCourant utilisateur;
    private final JournalService journal;

    @Value("${rh.documents.dossier:./uploads}")
    private String dossier;

    @Value("${rh.documents.taille-max-mo:5}")
    private long tailleMaxMo;

    /** Depose un fichier : metadonnees en base, contenu sur disque sous un nom genere (jamais le nom d'origine). */
    public Document deposer(MultipartFile fichier, TypeDocument type, String entiteType, Long entiteId) {
        if (fichier == null || fichier.isEmpty()) {
            throw new RegleMetierException("Aucun fichier selectionne");
        }
        if (fichier.getSize() > tailleMaxMo * 1024 * 1024) {
            throw new RegleMetierException("Fichier trop volumineux (maximum " + tailleMaxMo + " Mo)");
        }
        String nomOrigine = StringUtils.cleanPath(Objects.requireNonNullElse(fichier.getOriginalFilename(), "fichier"));
        String extension = extension(nomOrigine);
        if (!EXTENSIONS_AUTORISEES.contains(extension)) {
            throw new RegleMetierException("Type de fichier refuse : seuls PDF, PNG et JPG sont acceptes");
        }

        String nomStockage = UUID.randomUUID() + "." + extension;
        Path cible = dossierStockage().resolve(nomStockage);
        try (InputStream in = fichier.getInputStream()) {
            Files.createDirectories(cible.getParent());
            Files.copy(in, cible, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RegleMetierException("Impossible d'enregistrer le fichier");
        }

        Document d = new Document();
        d.setNomFichier(nomOrigine);
        d.setNomStockage(nomStockage);
        d.setTypeDocument(type);
        d.setTaille(fichier.getSize());
        d.setEntiteType(entiteType);
        d.setEntiteId(entiteId);
        d.setIdTeleversePar(utilisateur.getId());
        d.setDateDepot(LocalDateTime.now());
        d = repo.save(d);
        journal.enregistrer("DOCUMENT", d.getId(), "DEPOSER", null, type.name(), nomOrigine);
        return d;
    }

    public Document deposer(byte[] contenu, String nomFichier, TypeDocument type, String entiteType, Long entiteId) {
        if (contenu == null || contenu.length == 0) {
            throw new RegleMetierException("Aucun contenu a enregistrer");
        }
        if (contenu.length > tailleMaxMo * 1024 * 1024) {
            throw new RegleMetierException("Fichier trop volumineux (maximum " + tailleMaxMo + " Mo)");
        }

        String nomOrigine = StringUtils.cleanPath(Objects.requireNonNullElse(nomFichier, "fichier"));
        String extension = extension(nomOrigine);
        if (!EXTENSIONS_AUTORISEES.contains(extension)) {
            throw new RegleMetierException("Type de fichier refuse : seuls PDF, PNG et JPG sont acceptes");
        }

        String nomStockage = UUID.randomUUID() + "." + extension;
        Path cible = dossierStockage().resolve(nomStockage);
        try (InputStream in = new ByteArrayInputStream(contenu)) {
            Files.createDirectories(cible.getParent());
            Files.copy(in, cible, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RegleMetierException("Impossible d'enregistrer le fichier");
        }

        Document d = new Document();
        d.setNomFichier(nomOrigine);
        d.setNomStockage(nomStockage);
        d.setTypeDocument(type);
        d.setTaille(contenu.length);
        d.setEntiteType(entiteType);
        d.setEntiteId(entiteId);
        d.setIdTeleversePar(utilisateur.getId());
        d.setDateDepot(LocalDateTime.now());
        d = repo.save(d);
        journal.enregistrer("DOCUMENT", d.getId(), "DEPOSER", null, type.name(), nomOrigine);
        return d;
    }

    @Transactional(readOnly = true)
    public List<Document> lister(String entiteType, Long entiteId) {
        return repo.findByEntiteTypeAndEntiteIdOrderByDateDepotDesc(entiteType, entiteId);
    }

    /** RH, Direction et Admin lisent tout ; les autres uniquement les documents qu'ils ont deposes. */
    @Transactional(readOnly = true)
    public Document getAutorise(Long id) {
        Document d = repo.findById(id).orElseThrow(() -> new RegleMetierException("Document introuvable : " + id));
        DocumentEmploye documentEmploye = documentEmployeRepo.findFirstByDocumentId(id).orElse(null);
        if (documentEmploye != null) {
            HabilitationDossier.Rubrique rubrique = Boolean.TRUE.equals(
                    documentEmploye.getTypeDocument().getConfidentiel())
                    ? HabilitationDossier.Rubrique.DOCUMENTS_CONFIDENTIELS
                    : HabilitationDossier.Rubrique.DOCUMENTS;
            if (!dossierAccess.peutVoir(documentEmploye.getEmploye().getId(), rubrique)) {
                throw new RegleMetierException("Vous n'avez pas acces a ce document du dossier");
            }
            return d;
        }
        boolean accesTotal = ROLES_ACCES_TOTAL.contains(utilisateur.getRole());
        boolean proprietaire = d.getIdTeleversePar() != null && d.getIdTeleversePar().equals(utilisateur.getId());
        if (!accesTotal && !proprietaire) {
            throw new RegleMetierException("Vous n'avez pas acces a ce document");
        }
        return d;
    }

    public Resource ressource(Document d) {
        try {
            Resource r = new UrlResource(dossierStockage().resolve(d.getNomStockage()).toUri());
            if (!r.exists()) {
                throw new RegleMetierException("Le fichier est introuvable sur le disque");
            }
            return r;
        } catch (MalformedURLException e) {
            throw new RegleMetierException("Chemin de fichier invalide");
        }
    }

    private Path dossierStockage() {
        return Paths.get(dossier).toAbsolutePath().normalize();
    }

    private String extension(String nom) {
        int point = nom.lastIndexOf('.');
        return point < 0 ? "" : nom.substring(point + 1).toLowerCase(Locale.ROOT);
    }
}