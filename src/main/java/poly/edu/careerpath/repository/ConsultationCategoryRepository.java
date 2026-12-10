package poly.edu.careerpath.repository;
import poly.edu.careerpath.entity.*; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ConsultationCategoryRepository extends JpaRepository<ConsultationCategory,String> {
    List<ConsultationCategory> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
}
