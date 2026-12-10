package poly.edu.careerpath.dto;
import lombok.*; import java.io.Serializable; import java.time.LocalDate; import java.util.UUID;
@Getter @Setter @NoArgsConstructor public class CartItem implements Serializable {
    private String lineId=UUID.randomUUID().toString();
    private Integer packageId;
    private Integer consultantId;
    private LocalDate preferredDate;
    private String preferredTime;
    public CartItem(Integer packageId){this.packageId=packageId;}
}
