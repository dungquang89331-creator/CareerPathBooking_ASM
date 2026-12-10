package poly.edu.careerpath.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
@Entity @Table(name="ConsultantAccountActions") @Getter @Setter @NoArgsConstructor
public class ConsultantAccountAction {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="Id") private Long id;
 @Column(name="Actor",nullable=false,length=50) private String actor;
 @Column(name="TargetUsername",nullable=false,length=50) private String targetUsername;
 @Column(name="Reason",nullable=false,length=500) private String reason;
 @Column(name="ActionTime",nullable=false) private LocalDateTime actionTime;
 @Column(name="BeforeActive",nullable=false) private Boolean beforeActive;
 @Column(name="AfterActive",nullable=false) private Boolean afterActive;
 @Column(name="Outcome",nullable=false,length=20) private String outcome;
}
