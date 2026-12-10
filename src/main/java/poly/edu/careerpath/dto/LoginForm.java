package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import lombok.*;
@Getter @Setter @NoArgsConstructor public class LoginForm {
    @NotBlank @Size(max=100) private String username;
    @NotBlank @Size(max=1000) private String password;
}
