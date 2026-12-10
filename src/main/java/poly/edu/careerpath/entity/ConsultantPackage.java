package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="ConsultantPackages") @Getter @Setter @NoArgsConstructor
public class ConsultantPackage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="Id") private Long id;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="ConsultantId",nullable=false) private Consultant consultant;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="PackageId",nullable=false) private ConsultationPackage consultationPackage;
}
