package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="ConsultationCategories") @Getter @Setter @NoArgsConstructor
public class ConsultationCategory {
    @Id @Column(name="Id",length=20) private String id;
    @Column(name="Name",nullable=false,length=100) private String name;
}
