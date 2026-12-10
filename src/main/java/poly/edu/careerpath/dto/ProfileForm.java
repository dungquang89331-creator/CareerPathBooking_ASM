package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import poly.edu.careerpath.util.InputRules; import lombok.*;
@Getter @Setter @NoArgsConstructor public class ProfileForm {
    @NotBlank @Size(max=100) @Pattern(regexp=InputRules.NAME,message="{validation.name}") private String fullname;
    @NotBlank @Email @Size(max=100) @Pattern(regexp=InputRules.EMAIL,message="{validation.email}") private String email;
    private String currentPassword;
    public void setFullname(String value) {this.fullname=InputRules.name(value);}
    public void setEmail(String value) {this.email=InputRules.email(value);}
}
