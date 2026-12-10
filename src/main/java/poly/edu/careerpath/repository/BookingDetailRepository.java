package poly.edu.careerpath.repository;
import poly.edu.careerpath.entity.*; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;
import java.time.LocalDate; import java.util.*;
public interface BookingDetailRepository extends JpaRepository<BookingDetail,Long> {
    @EntityGraph(attributePaths={"consultationPackage", "consultant"})
    List<BookingDetail> findByBooking_Id(Long bookingId);
    List<BookingDetail> findByConsultant_Id(Integer consultantId);
    @EntityGraph(attributePaths={"booking", "booking.account", "consultationPackage", "consultant"})
    List<BookingDetail> findByConsultant_IdOrderByPreferredDateAscPreferredTimeAsc(Integer consultantId);
    @EntityGraph(attributePaths={"booking", "booking.account", "consultationPackage", "consultant"})
    List<BookingDetail> findAllByOrderByPreferredDateAscPreferredTimeAsc();
    List<BookingDetail> findByConsultationPackage_Id(Integer packageId);
    @Query("select distinct d.consultationPackage.id from BookingDetail d where d.booking.account.username=:username and d.booking.status in ('NEW','CONFIRMED')")
    List<Integer> activePackageIds(@Param("username") String username);
    @EntityGraph(attributePaths={"booking","booking.account","consultationPackage","consultant"})
    List<BookingDetail> findByBooking_Account_Username(String username);
    List<BookingDetail> findByPaid(Boolean paid);
    List<BookingDetail> findByPreferredDate(LocalDate date);
    @Query("select d from BookingDetail d join d.booking b where d.consultant.id=:cid and d.preferredDate=:day and b.status <> 'CANCELLED'")
    List<BookingDetail> occupied(@Param("cid") Integer consultantId,@Param("day") LocalDate day);
    @Query("select d from BookingDetail d join d.booking b where b.account.username=:username and d.preferredDate=:day and b.status <> 'CANCELLED'")
    List<BookingDetail> studentOccupied(@Param("username") String username,@Param("day") LocalDate day);
    @Query("select d from BookingDetail d join d.booking b where d.preferredDate=:day and b.status in ('NEW','CONFIRMED')")
    List<BookingDetail> comingOn(@Param("day") LocalDate day);
    @Query("select d.consultationPackage.category.name, coalesce(sum(case when b.status = 'DONE' and d.paid = true then d.price else 0.0 end),0.0), " +
           "count(d.id), max(d.price), min(d.price), avg(d.price) from BookingDetail d join d.booking b " +
           "where b.status <> 'CANCELLED' group by d.consultationPackage.category.name order by count(d.id) desc")
    List<Object[]> categoryReport();
    @Query("select b.account.username, b.account.fullname, count(distinct b.id), " +
           "coalesce(sum(case when b.status = 'DONE' and d.paid = true then d.price else 0.0 end),0.0), " +
           "min(b.bookingDate), max(b.bookingDate) from BookingDetail d join d.booking b " +
           "where b.status <> 'CANCELLED' group by b.account.username,b.account.fullname order by count(distinct b.id) desc")
    List<Object[]> topCustomers(Pageable pageable);
    @Query("select d.consultant.id,d.consultant.fullName,d.consultant.specialty,count(d.id), " +
           "coalesce(sum(case when b.status = 'DONE' and d.paid = true then d.price else 0.0 end),0.0) " +
           "from BookingDetail d join d.booking b where b.status <> 'CANCELLED' " +
           "group by d.consultant.id,d.consultant.fullName,d.consultant.specialty order by count(d.id) desc")
    List<Object[]> consultantReport(Pageable pageable);
    @Query(value="SELECT COUNT(*) FROM BookingDetails WHERE Paid=1",nativeQuery=true)
    long paidDetailCountNative();
}
