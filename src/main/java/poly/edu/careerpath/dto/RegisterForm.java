package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import poly.edu.careerpath.util.InputRules; import lombok.*;
@Getter @Setter @NoArgsConstructor public class RegisterForm {
    @NotBlank @Size(min=4,max=50) @Pattern(regexp="[a-zA-Z0-9_]+",message="Chỉ dùng chữ, số và _") private String username;
    @NotBlank @Size(min=2,max=100) @Pattern(regexp=InputRules.NAME,message="{validation.name}") private String fullname;
    @NotBlank @Email @Size(max=100) @Pattern(regexp=InputRules.EMAIL,message="{validation.email}") private String email;
    @NotBlank @Size(min=8,max=72) private String password;
    @NotBlank private String confirmPassword;
    public void setFullname(String value) {this.fullname=InputRules.name(value);}
    public void setEmail(String value) {this.email=InputRules.email(value);}
}
