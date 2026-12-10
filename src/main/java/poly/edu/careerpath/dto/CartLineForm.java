package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import lombok.*; import org.springframework.format.annotation.DateTimeFormat; import java.time.LocalDate;
@Getter @Setter @NoArgsConstructor public class CartLineForm {
    @NotBlank private String lineId;
    @NotNull(message="Vui lòng chọn chuyên viên") private Integer consultantId;
    @NotNull(message="Vui lòng chọn ngày") @FutureOrPresent(message="Không chọn ngày quá khứ")
    @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate preferredDate;
    @NotBlank(message="Vui lòng chọn giờ") private String preferredTime;
}
