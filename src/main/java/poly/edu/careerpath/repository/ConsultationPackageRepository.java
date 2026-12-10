package poly.edu.careerpath.repository;
import poly.edu.careerpath.entity.*; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import org.springframework.data.domain.*; import java.util.*;
public interface ConsultationPackageRepository extends JpaRepository<ConsultationPackage,Integer> {
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_READ)
    @Query("select p from ConsultationPackage p where p.id = :id")
    java.util.Optional<ConsultationPackage> lockById(@Param("id") Integer id);

    List<ConsultationPackage> findByCategory_Id(String categoryId);
    List<ConsultationPackage> findByActiveTrue();
    @Query("select distinct p from ConsultantPackage cp join cp.consultationPackage p join cp.consultant c where p.active=true and c.active=true order by p.id desc")
    List<ConsultationPackage> offerEligible();
    List<ConsultationPackage> findByPriceBetween(Double min,Double max);
    List<ConsultationPackage> findByNameContainingIgnoreCase(String keyword);
    List<ConsultationPackage> findByCategory_IdAndActiveTrueAndIdNot(String categoryId,Integer id);
    List<ConsultationPackage> findTop6ByActiveTrueOrderByIdDesc();
    long countByActiveTrue();
    @Query("select p from ConsultationPackage p where p.active = true and " +
           "(:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%'))) and " +
           "(:category is null or p.category.id = :category) and " +
           "(:min is null or p.price >= :min) and (:max is null or p.price <= :max)")
    Page<ConsultationPackage> search(@Param("keyword") String keyword,@Param("category") String category,
      @Param("min") Double min,@Param("max") Double max,Pageable page);
    @Query("select d.consultationPackage from BookingDetail d where d.booking.status <> 'CANCELLED' group by d.consultationPackage order by count(d.id) desc")
    List<ConsultationPackage> popular(Pageable pageable);
}
