package poly.edu.careerpath.repository;
import org.springframework.data.jpa.repository.JpaRepository; import poly.edu.careerpath.entity.*; import java.util.*;
public interface ConsultantAccountRepository extends JpaRepository<ConsultantAccount,String> {
    boolean existsByConsultant_Id(Integer id);
    Optional<ConsultantAccount> findByConsultant_Id(Integer id);
}
