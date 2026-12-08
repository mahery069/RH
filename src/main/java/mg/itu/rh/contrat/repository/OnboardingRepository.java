package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.Onboarding;
import mg.itu.rh.contrat.model.StatutOnboarding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OnboardingRepository extends JpaRepository<Onboarding, Long> {

    List<Onboarding> findByEmployeIdOrderByDateDebutDesc(Long employeId);

    List<Onboarding> findByStatut(StatutOnboarding statut);

    Optional<Onboarding> findByContratId(Long contratId);
}
