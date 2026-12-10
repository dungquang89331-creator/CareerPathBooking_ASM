package poly.edu.careerpath.entity;
import jakarta.persistence.*;import lombok.*;import java.time.LocalDateTime;
@Entity @Table(name="PasswordResetRequests") @Getter @Setter @NoArgsConstructor
public class PasswordResetRequest {
    @Id @Column(name="Id",length=36) private String id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="Username",nullable=false) private Account account;
    @Column(name="Purpose",nullable=false,length=16) private String purpose;
    @Column(name="OtpHash",nullable=false,length=64) private String otpHash;
    @Column(name="CredentialStamp",nullable=false,length=64) private String credentialStamp;
    @Column(name="CreatedAt",nullable=false) private LocalDateTime createdAt;
    @Column(name="ExpiresAt",nullable=false) private LocalDateTime expiresAt;
    @Column(name="VerifiedAt") private LocalDateTime verifiedAt;
    @Column(name="UsedAt") private LocalDateTime usedAt;
    @Column(name="FailedAttempts",nullable=false) private int failedAttempts;
    @Column(name="ResetTokenHash",length=64) private String resetTokenHash;
    @Column(name="ResetTokenExpiresAt") private LocalDateTime resetTokenExpiresAt;
}
