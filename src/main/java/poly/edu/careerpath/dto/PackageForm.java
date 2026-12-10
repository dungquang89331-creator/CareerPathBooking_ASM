package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import lombok.*;
@Getter @Setter @NoArgsConstructor public class PackageForm {
    private Integer id;
    @NotBlank @Size(max=150) private String name;
    @NotNull @DecimalMin(value="0.0") @DecimalMax(value="1000000000") private Double price;
    @NotNull @Min(15) @Max(480) private Integer duration;
    @Size(max=500) private String description;
    @NotBlank private String categoryId;
    private Boolean active=true;
    @Size(max=255) private String image;
}
