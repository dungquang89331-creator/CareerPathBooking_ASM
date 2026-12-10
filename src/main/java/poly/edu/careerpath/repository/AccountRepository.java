package poly.edu.careerpath.repository;
import poly.edu.careerpath.entity.*; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface AccountRepository extends JpaRepository<Account,String> {
    Optional<Account> findByEmailIgnoreCase(String email);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from Account a where lower(a.email)=lower(:email)")
    Optional<Account> lockByEmail(@org.springframework.data.repository.query.Param("email") String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByRoleAndActiveTrue(String role);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from Account a where a.username=:username")
    Optional<Account> lockByUsername(@org.springframework.data.repository.query.Param("username") String username);
    List<Account>
    findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(String username,String email);
}
