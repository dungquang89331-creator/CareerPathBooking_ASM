package poly.edu.careerpath.repository;
import org.springframework.data.jpa.repository.JpaRepository; import poly.edu.careerpath.entity.*; import java.util.*;
public interface NotificationOutboxRepository extends JpaRepository<NotificationOutbox,Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    List<NotificationOutbox> findTop20ByStatusOrderByCreatedAtAsc(String status);
    boolean existsByBooking_IdAndChannelAndEventType(Long bookingId,String channel,String eventType);
}
