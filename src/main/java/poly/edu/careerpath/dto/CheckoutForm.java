package poly.edu.careerpath.dto;
import jakarta.validation.constraints.*; import poly.edu.careerpath.util.InputRules; import lombok.*;
@Getter @Setter @NoArgsConstructor public class CheckoutForm {
    @NotBlank(message="Vui lòng nhập họ tên") @Size(max=100) @Pattern(regexp=InputRules.NAME,message="{validation.name}") private String fullName;
    @NotBlank(message="Vui lòng nhập email") @Email(message="Email không hợp lệ") @Size(max=100) @Pattern(regexp=InputRules.EMAIL,message="{validation.email}") private String email;
    @NotBlank(message="Vui lòng nhập số điện thoại") @Pattern(regexp=InputRules.PHONE,message="{validation.phone}") private String phone;
    @Size(max=255,message="Ghi chú tối đa 255 ký tự") private String note;
    @NotNull @Pattern(regexp="DESK|QR|CARD",message="Phương thức không hợp lệ") private String paymentMethod="DESK";
    public void setFullName(String value) {this.fullName=InputRules.name(value);}
    public void setEmail(String value) {this.email=InputRules.email(value);}
    public void setPhone(String value) {this.phone=InputRules.phone(value);}
}
