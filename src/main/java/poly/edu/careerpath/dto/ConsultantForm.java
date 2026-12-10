package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import poly.edu.careerpath.util.InputRules; import lombok.*;
@Getter @Setter @NoArgsConstructor public class ConsultantForm {
    private Integer id;
    @NotBlank @Size(max=100) @Pattern(regexp=InputRules.NAME,message="{validation.name}") private String fullName;
    @NotBlank @Email @Size(max=100) @Pattern(regexp=InputRules.EMAIL,message="{validation.email}") private String email;
    @NotBlank @Size(max=100) private String specialty;
    private Boolean active=true;
    public void setFullName(String value) {this.fullName=InputRules.name(value);}
    public void setEmail(String value) {this.email=InputRules.email(value);}
}
