package mg.itu.rh.finance.service;

import lombok.extern.slf4j.Slf4j;
import mg.itu.rh.finance.dto.FactureExtraitPdf;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

/**
 * Service d'extraction de données depuis une facture PDF par OCR.
 * 
 * NOTE : Cette implémentation est un stub qui retourne des données vides.
 * L'intégration avec un service Python FastAPI + Tesseract/pdfplumber sera faite ultérieurement.
 * 
 * Repli sans IA : saisie manuelle, le flux n'est jamais bloqué.
 */
@Slf4j
@Service
public class OcrFactureService {

    /**
     * Extrait les données d'une facture PDF.
     * 
     * @param fichierPdf Le fichier PDF de la facture
     * @return Données extraites (vides dans cette implémentation stub)
     */
    public FactureExtraitPdf extraireDonnees(MultipartFile fichierPdf) {
        log.info("Extraction OCR demandée pour le fichier : {}", fichierPdf.getOriginalFilename());
        
        // TODO: Intégrer avec le service Python FastAPI
        // L'appel REST au service Python ressemblera à :
        // ResponseEntity<FactureExtraitPdf> response = restTemplate.postForEntity(
        //     "http://localhost:8000/ocr/facture",
        //     fichierPdf,
        //     FactureExtraitPdf.class
        // );
        
        // Pour l'instant, retourner des données vides (repli sans IA)
        return FactureExtraitPdf.builder()
                .extractionReussie(false)
                .messageErreur("Service OCR non configuré. Veuillez saisir les données manuellement.")
                .build();
    }

    /**
     * Vérifie si le service OCR est disponible.
     * 
     * @return true si le service Python est disponible, false sinon
     */
    public boolean estDisponible() {
        // TODO: Vérifier la disponibilité du service Python
        // return restTemplate.getForObject("http://localhost:8000/health", Boolean.class);
        return false;
    }
}
