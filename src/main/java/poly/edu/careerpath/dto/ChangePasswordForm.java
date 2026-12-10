package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import lombok.*;
@Getter @Setter @NoArgsConstructor public class ChangePasswordForm {
    @NotBlank private String currentPassword;
    @NotBlank @Size(min=8,max=72) private String newPassword;
    @NotBlank private String confirmPassword;
}
