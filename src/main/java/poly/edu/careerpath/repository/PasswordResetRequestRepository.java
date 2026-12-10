package poly.edu.careerpath.repository;
import org.springframework.data.jpa.repository.JpaRepository;import poly.edu.careerpath.entity.PasswordResetRequest;
import java.time.LocalDateTime;import java.util.*;
public interface PasswordResetRequestRepository extends JpaRepository<PasswordResetRequest,String> {
    Optional<PasswordResetRequest> findTopByAccount_UsernameOrderByCreatedAtDesc(String username);
    long countByAccount_UsernameAndCreatedAtAfter(String username,LocalDateTime since);
    List<PasswordResetRequest> findByAccount_UsernameAndUsedAtIsNull(String username);
    long deleteByCreatedAtBefore(LocalDateTime cutoff);
}
