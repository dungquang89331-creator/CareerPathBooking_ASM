package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*; import java.time.LocalDate; import java.util.*;
@Entity @Table(name="Bookings") @Getter @Setter @NoArgsConstructor
public class Booking {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="Id") private Long id;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="Username",nullable=false) private Account account;
    @Column(name="BookingDate",nullable=false) private LocalDate bookingDate;
    @Column(name="Status",nullable=false,length=30) private String status="NEW";
    @Column(name="Note",length=255) private String note;
    @Column(name="PaymentMethod",length=16) private String paymentMethod="DESK";
    public String getPaymentLabel() {
        return switch (paymentMethod == null ? "" : paymentMethod) {
            case "QR" -> "Chuyển khoản VietQR";
            case "CARD" -> "Thẻ tại quầy";
            case "FREE" -> "Miễn phí";
            case "DESK" -> "Tiền mặt tại quầy";
            default -> "Chưa ghi nhận";
        };
    }
    @OneToMany(mappedBy="booking",cascade=CascadeType.ALL,orphanRemoval=true) private List<BookingDetail> details=new ArrayList<>();
    public void addDetail(BookingDetail detail) {details.add(detail);detail.setBooking(this);}
}
