package mg.itu.rh.contrat.repository;

import mg.itu.rh.contrat.model.ModeleOnboarding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModeleOnboardingRepository extends JpaRepository<ModeleOnboarding, Long> {

    List<ModeleOnboarding> findByActifTrue();
}
