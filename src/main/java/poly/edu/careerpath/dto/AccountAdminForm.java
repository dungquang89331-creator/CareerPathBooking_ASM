package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import poly.edu.careerpath.util.InputRules; import lombok.*;
@Getter @Setter @NoArgsConstructor public class AccountAdminForm {
    @NotBlank @Size(min=4,max=50) @Pattern(regexp="[A-Za-z0-9_]+") private String username;
    @NotBlank @Size(max=100) @Pattern(regexp=InputRules.NAME,message="{validation.name}") private String fullname;
    @NotBlank @Email @Size(max=100) @Pattern(regexp=InputRules.EMAIL,message="{validation.email}") private String email;
    @NotBlank @Pattern(regexp="ADMIN|CONSULTANT|CUSTOMER") private String role;
    private String password;
    private Boolean active=true;
    private Integer consultantId;
    public void setFullname(String value) {this.fullname=InputRules.name(value);}
    public void setEmail(String value) {this.email=InputRules.email(value);}
}
