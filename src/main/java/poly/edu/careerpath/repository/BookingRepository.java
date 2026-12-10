package poly.edu.careerpath.repository;
import poly.edu.careerpath.entity.*; import org.springframework.data.jpa.repository.*; import java.util.*;
public interface BookingRepository extends JpaRepository<Booking,Long> {
    @EntityGraph(attributePaths={"account","details","details.consultationPackage","details.consultant"})
    List<Booking> findByAccount_UsernameOrderByIdDesc(String username);
    @EntityGraph(attributePaths={"account","details","details.consultationPackage","details.consultant"})
    List<Booking> findByStatusOrderByIdDesc(String status);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> lockById(@org.springframework.data.repository.query.Param("id") Long id);

    long countByStatusNot(String status);
    @Override @EntityGraph(attributePaths={"account","details","details.consultationPackage","details.consultant"}) java.util.Optional<Booking> findById(Long id);
    @Override @EntityGraph(attributePaths={"account","details","details.consultationPackage","details.consultant"}) java.util.List<Booking> findAll(org.springframework.data.domain.Sort sort);
    @EntityGraph(attributePaths={"account","details","details.consultationPackage","details.consultant"})
    @Query("select distinct b from Booking b join b.details d where d.consultant.id=:consultantId order by b.id desc")
    List<Booking> findForConsultant(@org.springframework.data.repository.query.Param("consultantId") Integer consultantId);
}
