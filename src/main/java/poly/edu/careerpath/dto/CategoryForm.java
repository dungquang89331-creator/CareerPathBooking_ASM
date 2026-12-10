package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import lombok.*;
@Getter @Setter @NoArgsConstructor public class CategoryForm {
    @NotBlank @Size(max=20) private String id;
    @NotBlank @Size(max=100) private String name;
}
