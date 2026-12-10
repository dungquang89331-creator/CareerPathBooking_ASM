package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*; import java.time.LocalDateTime;
@Entity @Table(name="NotificationOutbox") @Getter @Setter @NoArgsConstructor
public class NotificationOutbox {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="Id") private Long id;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="BookingId",nullable=false) private Booking booking;
    @Column(name="Channel",length=10,nullable=false) private String channel;
    @Column(name="EventType",length=20,nullable=false) private String eventType;
    @Column(name="Destination",length=120) private String destination;
    @Column(name="Status",length=15,nullable=false) private String status="PENDING";
    @Column(name="Attempts",nullable=false) private Integer attempts=0;
    @Column(name="LastError",length=500) private String lastError;
    @Column(name="CreatedAt",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(name="SentAt") private LocalDateTime sentAt;
}
