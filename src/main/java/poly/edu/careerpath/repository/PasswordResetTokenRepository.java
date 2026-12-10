package poly.edu.careerpath.repository;
import org.springframework.data.jpa.repository.JpaRepository; import poly.edu.careerpath.entity.*; import java.util.*;
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken,Long> {
    boolean existsByAccount_Username(String username);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByTokenHashAndUsedFalse(String hash);
}
