package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*; import java.time.LocalDateTime;
@Entity @Table(name="PasswordResetTokens") @Getter @Setter @NoArgsConstructor
public class PasswordResetToken {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="Id") private Long id;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="Username",nullable=false) private Account account;
    @Column(name="TokenHash",nullable=false,length=64) private String tokenHash;
    @Column(name="ExpiresAt",nullable=false) private LocalDateTime expiresAt;
    @Column(name="Used",nullable=false) private Boolean used=false;
}
