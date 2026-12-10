package poly.edu.careerpath.service;
import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; 
import jakarta.servlet.http.*; import poly.edu.careerpath.dto.*; import poly.edu.careerpath.entity.*; import poly.edu.careerpath.repository.*; import poly.edu.careerpath.exception.BusinessException;
import java.util.*; import poly.edu.careerpath.util.InputRules; import poly.edu.careerpath.util.CredentialStamp; import org.springframework.transaction.annotation.Transactional;
@Service @RequiredArgsConstructor public class AuthService {
    private final AccountRepository accounts; private final AccountPasswordService passwordService;
    public Account current(HttpSession s){Object u=s.getAttribute("CURRENT_USER");return u==null?null:accounts.findById(u.toString()).filter(a->Boolean.TRUE.equals(a.getActive())&&CredentialStamp.equal(CredentialStamp.of(a),(String)s.getAttribute("CREDENTIAL_STAMP"))).orElse(null);}
    public void login(LoginForm f,HttpServletRequest request){
        String identifier=f.getUsername().strip();
        Account a=(identifier.contains("@")?accounts.findByEmailIgnoreCase(identifier):accounts.findById(identifier)).orElseThrow(()->new BusinessException("Tên đăng nhập hoặc mật khẩu không đúng."));
        if(!Boolean.TRUE.equals(a.getActive())||!passwordService.matches(f.getPassword(),a.getPassword()))throw new BusinessException("Tên đăng nhập hoặc mật khẩu không đúng.");
        HttpSession s=request.getSession();Object previous=s.getAttribute("CURRENT_USER");if(previous!=null && !a.getUsername().equals(previous.toString()))s.removeAttribute("CART");request.changeSessionId();s.removeAttribute("csrfToken");s.setAttribute("CURRENT_USER",a.getUsername());s.setAttribute("CURRENT_ROLE",a.getRole());s.setAttribute("CREDENTIAL_STAMP",CredentialStamp.of(a));s.removeAttribute("RECOVERY_FLOW");
    }
    public void register(RegisterForm f){
        if(!InputRules.validNewPassword(f.getPassword()))throw new BusinessException("Mật khẩu cần từ 8 ký tự và tối đa 72 byte UTF-8.");
        if(!f.getPassword().equals(f.getConfirmPassword()))throw new BusinessException("Mật khẩu xác nhận không khớp.");
        if("admin".equalsIgnoreCase(f.getUsername().strip()) || accounts.existsById(f.getUsername()))throw new BusinessException("Tên tài khoản đã tồn tại.");
        if(accounts.existsByEmailIgnoreCase(f.getEmail()))throw new BusinessException("Email đã được sử dụng.");
        Account a=new Account(); a.setUsername(f.getUsername().trim());a.setFullname(f.getFullname().trim());a.setEmail(f.getEmail().trim());a.setPassword(passwordService.encode(f.getPassword()));a.setRole("CUSTOMER");a.setActive(true);accounts.save(a);
    }
    public Account required(HttpSession s){Account a=current(s);if(a==null)throw new BusinessException("Phiên đăng nhập không hợp lệ.");return a;}
    private Account lockedCurrent(HttpSession s){Object username=s.getAttribute("CURRENT_USER");if(username==null)throw new BusinessException("Phiên đăng nhập không hợp lệ.");return accounts.lockByUsername(username.toString()).filter(a->Boolean.TRUE.equals(a.getActive())&&CredentialStamp.equal(CredentialStamp.of(a),(String)s.getAttribute("CREDENTIAL_STAMP"))).orElseThrow(()->new BusinessException("Phiên đăng nhập không hợp lệ."));}
    @Transactional public void updateProfile(HttpSession s,ProfileForm f){
        Account a=lockedCurrent(s);a.requireEditable();if(accounts.findByEmailIgnoreCase(f.getEmail()).filter(other->!other.getUsername().equals(a.getUsername())).isPresent())throw new BusinessException("Email đã thuộc tài khoản khác.");
        if(!a.getEmail().equalsIgnoreCase(f.getEmail().trim())){if(!passwordService.matches(f.getCurrentPassword(),a.getPassword()))throw new BusinessException("Nhập mật khẩu hiện tại để thay đổi email.");a.setEmail(f.getEmail().trim());a.setEmailVerified(false);}
        a.setFullname(f.getFullname().trim());accounts.save(a);s.setAttribute("CREDENTIAL_STAMP",CredentialStamp.of(a));s.removeAttribute("RECOVERY_FLOW");
    }
    @Transactional public void changePassword(HttpSession s,ChangePasswordForm f){
        Account a=lockedCurrent(s);
        if(!passwordService.matches(f.getCurrentPassword(),a.getPassword()))throw new BusinessException("Mật khẩu hiện tại không đúng.");
        if(!f.getNewPassword().equals(f.getConfirmPassword()))throw new BusinessException("Xác nhận mật khẩu không khớp.");
        if(!InputRules.validNewPassword(f.getNewPassword()))throw new BusinessException("Mật khẩu cần từ 8 ký tự và tối đa 72 byte UTF-8.");
        a.setPassword(passwordService.encode(f.getNewPassword()));accounts.save(a);s.setAttribute("CREDENTIAL_STAMP",CredentialStamp.of(a));s.removeAttribute("RECOVERY_FLOW");
    }
}
