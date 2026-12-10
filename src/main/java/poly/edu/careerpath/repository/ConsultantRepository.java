package poly.edu.careerpath.repository;
import poly.edu.careerpath.entity.*; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import java.util.*;
public interface ConsultantRepository extends JpaRepository<Consultant,Integer> {
    List<Consultant> findByActiveTrueOrderByFullNameAsc();
    List<Consultant> findBySpecialtyContainingIgnoreCase(String specialty);
    Optional<Consultant> findByEmailIgnoreCase(String email);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Consultant c where c.id=:id")
    Optional<Consultant> lockById(@Param("id") Integer id);
}
