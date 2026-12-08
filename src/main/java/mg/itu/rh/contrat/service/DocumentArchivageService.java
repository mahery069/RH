package mg.itu.rh.contrat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.contrat.model.DocumentEmploye;
import mg.itu.rh.contrat.model.DocumentEmploye.StatutDocumentEmploye;
import mg.itu.rh.contrat.repository.DocumentEmployeRepository;
import mg.itu.rh.socle.JournalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentArchivageService {

    private final DocumentEmployeRepository documentRepo;
    private final JournalService journal;

    @Transactional
    public void archiverAncienDocument(Long employeId, Long typeDocumentId, Long nouveauDocumentId) {
        // Trouver les documents existants du même type pour cet employé
        List<DocumentEmploye> documentsExistants = documentRepo.findByEmployeId(employeId);

        for (DocumentEmploye doc : documentsExistants) {
            // Si c'est le même type et que ce n'est pas le nouveau document
            if (doc.getTypeDocument().getId().equals(typeDocumentId)
                    && (nouveauDocumentId == null || !doc.getId().equals(nouveauDocumentId))
                    && doc.getStatut() == StatutDocumentEmploye.VALIDE) {

                // Archiver l'ancien document
                doc.setStatut(StatutDocumentEmploye.ARCHIVE);
                documentRepo.save(doc);

                journal.enregistrer("DOCUMENT_EMPLOYE", doc.getId(), "ARCHIVER",
                        StatutDocumentEmploye.VALIDE.name(), StatutDocumentEmploye.ARCHIVE.name(),
                        doc.getEmploye().getMatricule());
            }
        }
    }
}
