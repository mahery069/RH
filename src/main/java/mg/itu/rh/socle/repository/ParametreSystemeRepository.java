package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.ParametreSysteme;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParametreSystemeRepository extends JpaRepository<ParametreSysteme, Long> {

    Optional<ParametreSysteme> findByCode(String code);

    List<ParametreSysteme> findAllByOrderByCodeAsc();
}