package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.InboxNotification;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InboxNotificationRepository extends JpaRepository<InboxNotification, Long> {
    List<InboxNotification> findByUser_IdOrderByCreatedAtDesc(Long userId);
    Optional<InboxNotification> findByIdAndUser_Id(Long id, Long userId);
}
