package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="Consultants") @Getter @Setter @NoArgsConstructor
public class Consultant {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="Id") private Integer id;
    @Column(name="FullName",nullable=false,length=100) private String fullName;
    @Column(name="Email",nullable=false,length=100) private String email;
    @Column(name="Specialty",length=100) private String specialty;
    @Column(name="Active",nullable=false) private Boolean active=true;
}
