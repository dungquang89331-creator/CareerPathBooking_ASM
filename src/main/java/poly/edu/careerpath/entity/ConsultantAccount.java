package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="ConsultantAccounts") @Getter @Setter @NoArgsConstructor
public class ConsultantAccount {
    @Id @Column(name="Username",length=50) private String username;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="ConsultantId",nullable=false) private Consultant consultant;
}
