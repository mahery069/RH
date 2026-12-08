package mg.itu.rh.temps.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.AccessGuard;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.temps.dto.PointageMobileRequest;
import mg.itu.rh.temps.dto.PointageResultat;
import mg.itu.rh.temps.model.AnomaliePointage;
import mg.itu.rh.temps.model.PlanningException;
import mg.itu.rh.temps.model.Pointage;
import mg.itu.rh.temps.repository.AnomaliePointageRepository;
import mg.itu.rh.temps.repository.PointageRepository;
import mg.itu.rh.temps.service.JetonQrService;
import mg.itu.rh.temps.service.PointageFlux;
import mg.itu.rh.temps.service.PointageService;
import mg.itu.rh.temps.service.TempsAdministrationService;
import mg.itu.rh.socle.UtilisateurCourant;
import mg.itu.rh.socle.model.Utilisateur;
import mg.itu.rh.socle.repository.UtilisateurRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Map;
import java.util.List;

@Controller
@RequestMapping("/temps")
@RequiredArgsConstructor
public class TempsController {

    private final PointageService service;
    private final JetonQrService jetonQrService;
    private final AccessGuard guard;
    private final PointageRepository pointageRepo;
    private final AnomaliePointageRepository anomalieRepo;
    private final PointageFlux pointageFlux;
    private final TempsAdministrationService administrationService;
    private final UtilisateurCourant utilisateurCourant;
    private final UtilisateurRepository utilisateurRepo;

    @GetMapping("/mon-pointage")
    public String monPointage(Model model) {
        var pointages = service.mesPointages(YearMonth.now());
        model.addAttribute("pointages", pointages);
        model.addAttribute("sortiesAConfirmer", service.sortiesAutomatiquesAConfirmer(pointages));
        model.addAttribute("mois", YearMonth.now());
        return "temps/mon-pointage";
    }

    @PostMapping("/mon-pointage")
    public String enregistrerPointageSimple(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                             @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime heureEntree,
                                             @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime heureSortie,
                                             RedirectAttributes ra) {
        try {
            Long employeId = utilisateurRepo.findById(utilisateurCourant.getId())
                    .map(Utilisateur::getIdEmploye)
                    .orElseThrow(() -> new RegleMetierException("Aucun employé lié à ce compte"));
            
            LocalDateTime horodatageEntree = date.atTime(heureEntree);
            LocalDateTime horodatageSortie = heureSortie != null ? date.atTime(heureSortie) : null;
            
            // Enregistrer l'entrée
            service.pointerManuellement(employeId, horodatageEntree, "Saisie simple employé");
            
            // Enregistrer la sortie si fournie
            if (horodatageSortie != null) {
                service.pointerManuellement(employeId, horodatageSortie, "Saisie simple employé");
            }
            
            ra.addFlashAttribute("succes", "Pointage enregistré avec succès");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/mon-pointage";
    }

    @PostMapping("/mon-pointage/{id}/confirmer-sortie")
    public String confirmerSortieAutomatique(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.confirmerSortieAutomatique(id);
            ra.addFlashAttribute("succes", "Sortie automatique confirmée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/mon-pointage";
    }

    @GetMapping("/pointages")
    public String pointages(@RequestParam(required = false) Integer annee,
                            @RequestParam(required = false) Integer mois, Model model) {
        YearMonth periode = annee == null || mois == null ? YearMonth.now() : YearMonth.of(annee, mois);
        model.addAttribute("pointages", service.tousLesPointages(periode));
        model.addAttribute("periode", periode);
        return "temps/pointages";
    }

    @GetMapping("/anomalies")
    public String anomalies(Model model) {
        model.addAttribute("anomalies", service.anomaliesOuvertes());
        return "temps/anomalies";
    }

    @GetMapping("/recap")
    public String recap(@RequestParam Long employeId, @RequestParam(required = false) Integer annee,
                        @RequestParam(required = false) Integer mois, Model model) {
        YearMonth periode = annee == null || mois == null ? YearMonth.now() : YearMonth.of(annee, mois);
        model.addAttribute("recap", service.recapitulatif(employeId, periode));
        model.addAttribute("variables", service.variablesPaie(employeId, periode));
        return "temps/recap";
    }

    @GetMapping("/regimes")
    public String regimes(Model model) {
        guard.requireRole("RH", "ADMIN");
        var regimes = administrationService.regimes();
        var horaires = regimes.stream()
                .collect(java.util.stream.Collectors.toMap(
                        mg.itu.rh.temps.model.RegimeTravail::getId,
                        regime -> administrationService.horaires(regime.getId())));
        model.addAttribute("regimes", regimes);
        model.addAttribute("horairesParRegime", horaires);
        model.addAttribute("joursParRegime", horaires.entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey,
                        entree -> entree.getValue().stream()
                                .map(mg.itu.rh.temps.model.RegimeJour::getJourSemaine)
                                .collect(java.util.stream.Collectors.toSet()))));
        model.addAttribute("joursNoms", Map.of(
                1, "Lundi", 2, "Mardi", 3, "Mercredi", 4, "Jeudi",
                5, "Vendredi", 6, "Samedi", 7, "Dimanche"));
        model.addAttribute("joursSemaine", List.of(1, 2, 3, 4, 5, 6, 7));
        model.addAttribute("dateAffectation", LocalDate.now());
        model.addAttribute("employes", administrationService.employesActifs());
        model.addAttribute("affectations", administrationService.affectationsRegime());
        model.addAttribute("regimesActifs", administrationService.regimesActifs());
        return "temps/regimes";
    }

    @PostMapping("/regimes")
    public String creerRegime(@RequestParam String code, @RequestParam String libelle,
                              @RequestParam BigDecimal heuresParJour,
                              @RequestParam BigDecimal heuresParSemaine,
                              @RequestParam Integer toleranceRetardMinutes,
                              @RequestParam List<Integer> jours,
                              @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime heureDebut,
                              @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime heureFin,
                              @RequestParam Integer pauseMinutes, RedirectAttributes ra) {
        try {
            administrationService.creerRegime(code, libelle, heuresParJour, heuresParSemaine,
                    toleranceRetardMinutes, jours, heureDebut, heureFin, pauseMinutes);
            ra.addFlashAttribute("succes", "Régime de travail créé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/regimes";
    }

    @PostMapping("/regimes/{id}")
    public String modifierRegime(@PathVariable Long id, @RequestParam String code,
                                 @RequestParam String libelle, @RequestParam BigDecimal heuresParJour,
                                 @RequestParam BigDecimal heuresParSemaine,
                                 @RequestParam Integer toleranceRetardMinutes,
                                 @RequestParam(required = false) List<Integer> jours,
                                 @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime heureDebut,
                                 @RequestParam @DateTimeFormat(pattern = "HH:mm") LocalTime heureFin,
                                 @RequestParam Integer pauseMinutes, RedirectAttributes ra) {
        try {
            administrationService.modifierRegime(id, code, libelle, heuresParJour,
                    heuresParSemaine, toleranceRetardMinutes, jours, heureDebut, heureFin, pauseMinutes);
            ra.addFlashAttribute("succes", "Régime de travail mis à jour");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/regimes";
    }

    @PostMapping("/regimes/{id}/statut")
    public String statutRegime(@PathVariable Long id, @RequestParam boolean actif, RedirectAttributes ra) {
        try {
            administrationService.changerStatutRegime(id, actif);
            ra.addFlashAttribute("succes", "Statut du régime mis à jour");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/regimes";
    }

    @PostMapping("/regimes/affecter")
    public String affecterRegime(@RequestParam Long employeId, @RequestParam Long regimeId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
                                 RedirectAttributes ra) {
        try {
            administrationService.affecterRegime(employeId, regimeId, dateDebut);
            ra.addFlashAttribute("succes", "Régime affecté à l’employé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/regimes";
    }

    @GetMapping("/sites")
    public String sites(Model model) {
        guard.requireRole("RH", "ADMIN");
        model.addAttribute("sites", administrationService.sites());
        model.addAttribute("sitesActifs", administrationService.sitesActifs());
        model.addAttribute("employes", administrationService.employesActifs());
        model.addAttribute("affectations", administrationService.affectationsSite());
        model.addAttribute("dateAffectation", LocalDate.now());
        return "temps/sites";
    }

    @GetMapping("/planning")
    public String planning(Model model) {
        guard.requireRole("RH", "ADMIN");
        model.addAttribute("exceptions", administrationService.exceptionsPlanning());
        model.addAttribute("employes", administrationService.employesActifs());
        model.addAttribute("dateMin", LocalDate.now());
        model.addAttribute("typesException", PlanningException.TypeException.values());
        return "temps/planning";
    }

    @PostMapping("/planning")
    public String creerException(@RequestParam Long employeId,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                 @RequestParam PlanningException.TypeException type,
                                 @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime heureDebut,
                                 @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime heureFin,
                                 @RequestParam(required = false) String motif, RedirectAttributes ra) {
        try {
            administrationService.enregistrerException(null, employeId, date, type, heureDebut, heureFin, motif);
            ra.addFlashAttribute("succes", "Exception de planning enregistrée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/planning";
    }

    @PostMapping("/planning/{id}")
    public String modifierException(@PathVariable Long id, @RequestParam Long employeId,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                    @RequestParam PlanningException.TypeException type,
                                    @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime heureDebut,
                                    @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime heureFin,
                                    @RequestParam(required = false) String motif, RedirectAttributes ra) {
        try {
            administrationService.enregistrerException(id, employeId, date, type, heureDebut, heureFin, motif);
            ra.addFlashAttribute("succes", "Exception de planning mise à jour");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/planning";
    }

    @PostMapping("/planning/{id}/supprimer")
    public String supprimerException(@PathVariable Long id, RedirectAttributes ra) {
        try {
            administrationService.supprimerException(id);
            ra.addFlashAttribute("succes", "Exception de planning supprimée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/planning";
    }

    @GetMapping("/feries")
    public String joursFeries(Model model) {
        guard.requireRole("RH", "ADMIN");
        model.addAttribute("joursFeries", administrationService.joursFeries());
        model.addAttribute("dateMin", LocalDate.now());
        return "temps/feries";
    }

    @PostMapping("/feries")
    public String creerJourFerie(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                 @RequestParam String libelle, RedirectAttributes ra) {
        try {
            administrationService.enregistrerJourFerie(null, date, libelle);
            ra.addFlashAttribute("succes", "Jour férié enregistré");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/feries";
    }

    @PostMapping("/feries/{id}")
    public String modifierJourFerie(@PathVariable Long id,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                    @RequestParam String libelle, RedirectAttributes ra) {
        try {
            administrationService.enregistrerJourFerie(id, date, libelle);
            ra.addFlashAttribute("succes", "Jour férié mis à jour");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/feries";
    }

    @PostMapping("/feries/{id}/supprimer")
    public String supprimerJourFerie(@PathVariable Long id, RedirectAttributes ra) {
        try {
            administrationService.supprimerJourFerie(id);
            ra.addFlashAttribute("succes", "Jour férié supprimé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/feries";
    }

    @PostMapping("/sites")
    public String creerSite(@RequestParam String nom, @RequestParam BigDecimal latitude,
                            @RequestParam BigDecimal longitude, @RequestParam Integer rayonMetres,
                            RedirectAttributes ra) {
        try {
            administrationService.creerSite(nom, latitude, longitude, rayonMetres);
            ra.addFlashAttribute("succes", "Site de travail créé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/sites";
    }

    @PostMapping("/sites/{id}")
    public String modifierSite(@PathVariable Long id, @RequestParam String nom,
                               @RequestParam BigDecimal latitude, @RequestParam BigDecimal longitude,
                               @RequestParam Integer rayonMetres, RedirectAttributes ra) {
        try {
            administrationService.modifierSite(id, nom, latitude, longitude, rayonMetres);
            ra.addFlashAttribute("succes", "Site de travail mis à jour");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/sites";
    }

    @PostMapping("/sites/{id}/statut")
    public String statutSite(@PathVariable Long id, @RequestParam boolean actif, RedirectAttributes ra) {
        try {
            administrationService.changerStatutSite(id, actif);
            ra.addFlashAttribute("succes", "Statut du site mis à jour");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/sites";
    }

    @PostMapping("/sites/affecter")
    public String affecterSite(@RequestParam Long employeId, @RequestParam Long siteId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
                               RedirectAttributes ra) {
        try {
            administrationService.affecterSite(employeId, siteId, dateDebut);
            ra.addFlashAttribute("succes", "Site affecté à l’employé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/sites";
    }

    @GetMapping("/appareils")
    public String appareils(Model model) {
        model.addAttribute("appareils", service.appareilsEnAttente());
        return "temps/appareils";
    }

    @PostMapping("/appareils/{id}/valider")
    public String validerAppareil(@PathVariable Long id, RedirectAttributes ra) {
        try {
            service.validerAppareil(id);
            ra.addFlashAttribute("succes", "Appareil approuvé");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/appareils";
    }

    @GetMapping("/borne")
    public String borne(Model model) {
        guard.requireRole("BORNE", "RH", "ADMIN");
        return "temps/borne";
    }

    @GetMapping(value = "/borne/flux", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ResponseBody
    public SseEmitter fluxBorne() {
        guard.requireRole("BORNE", "RH", "ADMIN");
        return pointageFlux.abonner();
    }

    @GetMapping("/api/jeton")
    @ResponseBody
    public Map<String, String> jeton() {
        guard.requireRole("BORNE", "RH", "ADMIN");
        return Map.of("jeton", jetonQrService.generer());
    }

    @GetMapping(value = "/api/jeton/qr", produces = MediaType.IMAGE_PNG_VALUE)
    @ResponseBody
    public ResponseEntity<byte[]> qrCode() {
        guard.requireRole("BORNE", "RH", "ADMIN");
        String url = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/temps/scan")
                .queryParam("j", jetonQrService.generer())
                .build().toUriString();
        try {
            Map<EncodeHintType, Object> hints = Map.of(EncodeHintType.MARGIN, 2);
            var matrix = new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 320, 320, hints);
            
            // Créer l'image QR code
            BufferedImage qrImage = MatrixToImageWriter.toBufferedImage(matrix);
            
            // Ajouter un logo au centre (cercle blanc + texte)
            Graphics2D g = qrImage.createGraphics();
            int logoSize = 60;
            int logoX = (qrImage.getWidth() - logoSize) / 2;
            int logoY = (qrImage.getHeight() - logoSize) / 2;
            
            // Fond blanc pour le logo
            g.setColor(Color.WHITE);
            g.fillOval(logoX, logoY, logoSize, logoSize);
            
            // Texte "RH" au centre
            g.setColor(Color.BLUE);
            g.setFont(new Font("Arial", Font.BOLD, 24));
            FontMetrics fm = g.getFontMetrics();
            String text = "RH";
            int textX = logoX + (logoSize - fm.stringWidth(text)) / 2;
            int textY = logoY + ((logoSize - fm.getHeight()) / 2) + fm.getAscent();
            g.drawString(text, textX, textY);
            
            g.dispose();
            
            ByteArrayOutputStream image = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(qrImage, "PNG", image);
            
            return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG)
                    .cacheControl(CacheControl.noStore()).body(image.toByteArray());
        } catch (WriterException | java.io.IOException e) {
            throw new IllegalStateException("Impossible de générer le QR de pointage", e);
        }
    }

    @GetMapping("/scan")
    public String scan(@RequestParam("j") String jeton, Model model) {
        model.addAttribute("jeton", jeton);
        return "temps/scan";
    }

    @PostMapping("/api/pointer")
    @ResponseBody
    public ResponseEntity<PointageResultat> pointer(@Valid @RequestBody PointageMobileRequest demande) {
        try {
            PointageResultat resultat = service.pointerMobile(demande);
            return ResponseEntity.status(resultat.accepte() ? HttpStatus.OK : HttpStatus.UNPROCESSABLE_ENTITY)
                    .body(resultat);
        } catch (Exception e) {
            PointageResultat erreur = new PointageResultat(false, "Erreur: " + e.getMessage(), null, false);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(erreur);
        }
    }

    @PostMapping("/pointages/{employeId}/manuel")
    public String pointerManuellement(@PathVariable Long employeId,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime horodatage,
                                      @RequestParam String motif, RedirectAttributes ra) {
        try {
            service.pointerManuellement(employeId, horodatage, motif);
            ra.addFlashAttribute("succes", "Pointage manuel enregistré");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/pointages";
    }

    @PostMapping("/anomalies/{id}")
    public String traiterAnomalie(@PathVariable Long id, @RequestParam boolean corriger,
                                  @RequestParam String commentaire,
                                  @RequestParam(required = false) LocalTime heureSortie,
                                  RedirectAttributes ra) {
        try {
            service.traiterAnomalie(id, corriger, commentaire, heureSortie);
            ra.addFlashAttribute("succes", "Anomalie traitée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/anomalies";
    }

    @PostMapping("/cloture")
    public String cloturer(@RequestParam int annee, @RequestParam int mois, RedirectAttributes ra) {
        try {
            service.cloturerMois(annee, mois);
            ra.addFlashAttribute("succes", "Période clôturée");
        } catch (RegleMetierException e) {
            ra.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/temps/pointages?annee=" + annee + "&mois=" + mois;
    }

    @GetMapping("/cloture/precontrole")
    public String precontroleCloture(@RequestParam int annee, @RequestParam int mois, Model model) {
        model.addAttribute("controle", service.precontrolerCloture(annee, mois));
        return "temps/precontrole-cloture";
    }

    @GetMapping("/api/anomalies")
    @ResponseBody
    public Map<String, Object> anomaliesApi(@RequestParam(required = false) String statut) {
        guard.requireRole("RH", "ADMIN");
        AnomaliePointage.Statut filtre = AnomaliePointage.Statut.OUVERTE;
        if (statut != null && !statut.isBlank()) {
            try {
                filtre = AnomaliePointage.Statut.valueOf(statut);
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Statut d’anomalie invalide");
            }
        }
        var anomalies = anomalieRepo.findByStatut(filtre);
        return Map.of("anomalies", anomalies.stream().map(a -> Map.of(
                "id", a.getId(),
                "employeId", a.getEmploye().getId(),
                "date", a.getDate(),
                "type", a.getType().name(),
                "statut", a.getStatut().name())).toList());
    }
}
