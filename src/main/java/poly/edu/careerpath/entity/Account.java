package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="Accounts") @Getter @Setter @NoArgsConstructor
public class Account {
    @Id @Column(name="Username",length=50) private String username;
    public boolean isRootAdmin() { return username != null && "admin".equalsIgnoreCase(username.strip()); }
    public void requireEditable() {
        if (isRootAdmin()) throw new poly.edu.careerpath.exception.BusinessException("Admin gốc được bảo vệ. Chỉ chủ tài khoản có thể đổi mật khẩu.");
    }
    @Column(name="Password",nullable=false,length=100) private String password;
    @Column(name="Fullname",nullable=false,length=100) private String fullname;
    @Column(name="Email",nullable=false,length=100) private String email;
    @Column(name="Role",nullable=false,length=20) private String role="CUSTOMER";
    @Column(name="EmailVerified",nullable=false) private Boolean emailVerified=false;
    @Column(name="Active",nullable=false) private Boolean active=true;
    @Column(name="SessionVersion",nullable=false) private long sessionVersion=0;
}
