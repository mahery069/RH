package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByIdDestinataireOrderByLueAscDateCreationDesc(Long idDestinataire, Pageable pageable);

    long countByIdDestinataireAndLueFalse(Long idDestinataire);

    Optional<Notification> findByIdAndIdDestinataire(Long id, Long idDestinataire);

    @Modifying
    @Query("update Notification n set n.lue = true where n.idDestinataire = :id and n.lue = false")
    int marquerToutesLues(@Param("id") Long idDestinataire);
}