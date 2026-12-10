package poly.edu.careerpath.entity;
import jakarta.persistence.*; import lombok.*;
@Entity @Table(name="ConsultationPackages") @Getter @Setter @NoArgsConstructor
public class ConsultationPackage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) @Column(name="Id") private Integer id;
    @Column(name="Name",nullable=false,length=150) private String name;
    @Column(name="Image",length=255) private String image;
    @Column(name="Price",nullable=false) private Double price;
    @Column(name="Duration",nullable=false) private Integer duration;
    @Column(name="Description",length=500) private String description;
    @Column(name="Active",nullable=false) private Boolean active=true;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="CategoryId",nullable=false) private ConsultationCategory category;
}
