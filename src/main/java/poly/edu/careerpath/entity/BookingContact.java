package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="BookingContacts") @Getter @Setter @NoArgsConstructor
public class BookingContact {
    @Id @Column(name="BookingId") private Long bookingId;
    @OneToOne(fetch=FetchType.LAZY) @MapsId @JoinColumn(name="BookingId") private Booking booking;
    @Column(name="FullName",length=100) private String fullName;
    @Column(name="Email",length=100) private String email;
    @Column(name="Phone",length=15) private String phone;
    @Column(name="AttachmentPath",length=255) private String attachmentPath;
}
