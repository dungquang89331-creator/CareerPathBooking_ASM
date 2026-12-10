package poly.edu.careerpath.repository;
import org.springframework.data.jpa.repository.JpaRepository; import poly.edu.careerpath.entity.*; import java.util.*;
public interface ConsultantPackageRepository extends JpaRepository<ConsultantPackage,Long> {
    List<ConsultantPackage> findByConsultationPackage_Id(Integer id);
    List<ConsultantPackage> findByConsultant_Id(Integer id);
    boolean existsByConsultant_IdAndConsultationPackage_Id(Integer cid,Integer pid);
    void deleteByConsultant_Id(Integer id);
    void deleteByConsultationPackage_Id(Integer id);
}
