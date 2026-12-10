package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*; import java.time.LocalDate;
@Entity @Table(name="BookingDetails") @Getter @Setter @NoArgsConstructor
public class BookingDetail {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="Id") private Long id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="BookingId",nullable=false) private Booking booking;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="PackageId",nullable=false) private ConsultationPackage consultationPackage;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="ConsultantId",nullable=false) private Consultant consultant;
    @Column(name="Price",nullable=false) private Double price;
    @Column(name="PreferredDate",nullable=false) private LocalDate preferredDate;
    @Column(name="PreferredTime",nullable=false,length=20) private String preferredTime;
    @Column(name="BookedDuration") private Integer bookedDuration;
    public int getDurationMinutes() {
        return bookedDuration != null ? bookedDuration : consultationPackage.getDuration();
    }

    @Column(name="Paid",nullable=false) private Boolean paid=false;
}
