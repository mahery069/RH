package mg.itu.rh.besoin.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.besoin.dto.ValidationAttenteVue;
import mg.itu.rh.besoin.model.RoleValidation;
import mg.itu.rh.besoin.model.StatutDemande;
import mg.itu.rh.besoin.model.Validation;
import mg.itu.rh.besoin.repository.ValidationRepository;
import mg.itu.rh.socle.ParametreService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ValidationQueryService {

    private final ValidationRepository validationRepo;
    private final ParametreService parametres;

    /** Etapes qui attendent une decision du role donne (seuls RH, FINANCE et DIRECTION valident). */
    public List<ValidationAttenteVue> getEnAttentePourRole(String role) {
        RoleValidation roleValidation;
        try {
            roleValidation = RoleValidation.valueOf(role);
        } catch (IllegalArgumentException e) {
            return List.of();
        }
        int delaiRelance = parametres.getInt("DELAI_RELANCE_VALIDATION_JOURS", 3);
        LocalDate aujourdhui = LocalDate.now();
        List<Validation> attentes = validationRepo.findEnAttente(roleValidation,
                List.of(StatutDemande.SOUMISE, StatutDemande.VALIDEE_RH, StatutDemande.VALIDEE_FINANCE));
        return attentes.stream().map(v -> {
            long jours = ChronoUnit.DAYS.between(v.getDateCreation().toLocalDate(), aujourdhui);
            return new ValidationAttenteVue(v, jours, jours > delaiRelance);
        }).toList();
    }

    /** Toutes les lignes de validation d'une demande, dans l'ordre chronologique. */
    public List<Validation> historique(Long idDemande) {
        return validationRepo.findByDemandeIdOrderByIdAsc(idDemande);
    }
}
