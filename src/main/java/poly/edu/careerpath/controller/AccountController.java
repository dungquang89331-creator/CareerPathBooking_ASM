package poly.edu.careerpath.controller;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;import jakarta.servlet.http.*;import jakarta.validation.Valid;
import poly.edu.careerpath.dto.*;import poly.edu.careerpath.entity.*;import poly.edu.careerpath.service.*;import poly.edu.careerpath.exception.BusinessException;
@Controller @RequiredArgsConstructor @RequestMapping("/account") public class AccountController {
    private final AuthService auth;private final PasswordResetService reset;private final RecoveryRateLimiter recoveryLimit;
    @GetMapping("/profile") public String profile(HttpSession s,Model m){Account a=auth.required(s);ProfileForm f=new ProfileForm();f.setFullname(a.getFullname());f.setEmail(a.getEmail());m.addAttribute("form",f);return "account/profile";}
    @PostMapping("/profile") public String saveProfile(@Valid @ModelAttribute("form") ProfileForm f,BindingResult br,HttpSession s,Model m,RedirectAttributes ra){if(br.hasErrors())return "account/profile";try{auth.updateProfile(s,f);ra.addFlashAttribute("success","Cập nhật hồ sơ thành công.");return "redirect:/account/profile";}catch(BusinessException e){m.addAttribute("error",e.getMessage());return "account/profile";}}
    @GetMapping("/change-password") public String password(Model m){m.addAttribute("form",new ChangePasswordForm());return "account/password";}
    @PostMapping("/change-password") public String passwordSave(@Valid @ModelAttribute("form") ChangePasswordForm f,BindingResult br,HttpSession s,Model m,RedirectAttributes ra){if(br.hasErrors())return "account/password";try{auth.changePassword(s,f);ra.addFlashAttribute("success","Đã đổi mật khẩu.");return "redirect:/account/profile";}catch(BusinessException e){m.addAttribute("error",e.getMessage());return "account/password";}}
    private static final String FLOW="RECOVERY_FLOW";
    private static final String NEUTRAL="Nếu email đã được đăng ký, xác minh và đủ điều kiện, hệ thống sẽ gửi mã OTP. Kiểm tra cả thư rác.";
    private record Flow(String email,String id,String purpose,String actor,String token,long verifiedUntil) implements java.io.Serializable {}
    private Flow flow(HttpSession s){return (Flow)s.getAttribute(FLOW);}
    private String actor(Flow f,HttpSession s){if(PasswordResetService.RESET.equals(f.purpose()))return null;Account a=auth.required(s);if(!a.getUsername().equals(f.actor()))throw new BusinessException("Phiên xác minh không hợp lệ.");return a.getUsername();}
    private void noCache(HttpServletResponse response){response.setHeader("Cache-Control","no-store");response.setHeader("Referrer-Policy","no-referrer");}
    private boolean allowed(HttpServletRequest req,HttpServletResponse res,Model m){if(recoveryLimit.allow(req.getRemoteAddr()))return true;res.setStatus(429);res.setHeader("Retry-After","60");m.addAttribute("error","Quá nhiều yêu cầu. Vui lòng thử lại sau một phút.");return false;}
    @GetMapping("/forgot-password") public String forgot(HttpServletResponse res,Model m){noCache(res);m.addAttribute("mailReady",reset.available());return "account/forgot";}
    @PostMapping("/forgot-password") public String forgotSave(@RequestParam(defaultValue="") String email,HttpServletRequest req,HttpServletResponse res,Model m,RedirectAttributes ra){
        noCache(res);m.addAttribute("mailReady",reset.available());if(!allowed(req,res,m))return "account/forgot";
        try{String address=poly.edu.careerpath.util.InputRules.email(email);String id=reset.request(address,PasswordResetService.RESET,null);req.getSession().setAttribute(FLOW,new Flow(address,id,PasswordResetService.RESET,null,null,0));ra.addFlashAttribute("success",NEUTRAL);return "redirect:/account/verify-otp";}
        catch(BusinessException ex){m.addAttribute("error",ex.getMessage());return "account/forgot";}
    }
    @PostMapping("/verify-email") public String verifyEmail(HttpServletRequest req,HttpServletResponse res,Model m,RedirectAttributes ra){
        noCache(res);if(!allowed(req,res,m)){ra.addFlashAttribute("error","Quá nhiều yêu cầu. Vui lòng thử lại sau.");return "redirect:/account/profile";}
        try{Account a=auth.required(req.getSession());String id=reset.request(a.getEmail(),PasswordResetService.VERIFY,a.getUsername());req.getSession().setAttribute(FLOW,new Flow(a.getEmail(),id,PasswordResetService.VERIFY,a.getUsername(),null,0));ra.addFlashAttribute("success","Nếu đủ điều kiện, mã xác minh sẽ được gửi đến email của bạn.");return "redirect:/account/verify-otp";}
        catch(BusinessException ex){ra.addFlashAttribute("error",ex.getMessage());return "redirect:/account/profile";}
    }
    @GetMapping("/verify-otp") public String otpPage(HttpSession s,HttpServletResponse res,Model m){noCache(res);Flow f=flow(s);if(f==null)return "redirect:/account/forgot-password";if(f.token()!=null)return "redirect:/account/reset-password";m.addAttribute("verification",PasswordResetService.VERIFY.equals(f.purpose()));return "account/otp";}
    @PostMapping("/verify-otp") public String verifyOtp(@RequestParam(defaultValue="") String code,HttpServletRequest req,HttpServletResponse res,Model m,RedirectAttributes ra){
        noCache(res);HttpSession s=req.getSession();Flow f=flow(s);if(f==null)return "redirect:/account/forgot-password";m.addAttribute("verification",PasswordResetService.VERIFY.equals(f.purpose()));if(!allowed(req,res,m))return "account/otp";
        try{String token=reset.verify(f.email(),f.id(),code,f.purpose(),actor(f,s));if(PasswordResetService.VERIFY.equals(f.purpose())){s.removeAttribute(FLOW);ra.addFlashAttribute("success","Email đã được xác minh. Bạn có thể dùng chức năng quên mật khẩu.");return "redirect:/account/profile";}s.setAttribute(FLOW,new Flow(f.email(),f.id(),f.purpose(),null,token,System.currentTimeMillis()+300000));return "redirect:/account/reset-password";}
        catch(BusinessException ex){m.addAttribute("error",ex.getMessage());return "account/otp";}
    }
    @PostMapping("/resend-otp") public String resend(HttpServletRequest req,HttpServletResponse res,Model m,RedirectAttributes ra){
        noCache(res);HttpSession s=req.getSession();Flow f=flow(s);if(f==null)return "redirect:/account/forgot-password";m.addAttribute("verification",PasswordResetService.VERIFY.equals(f.purpose()));if(!allowed(req,res,m))return "account/otp";
        try{String id=reset.request(f.email(),f.purpose(),actor(f,s));s.setAttribute(FLOW,new Flow(f.email(),id,f.purpose(),f.actor(),null,0));ra.addFlashAttribute("success","Nếu đủ điều kiện và đã hết thời gian chờ, mã OTP sẽ được gửi.");return "redirect:/account/verify-otp";}catch(BusinessException ex){m.addAttribute("error",ex.getMessage());return "account/otp";}
    }
    private boolean granted(Flow f){return f!=null&&PasswordResetService.RESET.equals(f.purpose())&&f.token()!=null&&f.verifiedUntil()>System.currentTimeMillis();}
    @GetMapping("/reset-password") public String resetPage(HttpSession s,HttpServletResponse res){noCache(res);return granted(flow(s))?"account/reset":"redirect:/account/forgot-password";}
    @PostMapping("/reset-password") public String resetSave(@RequestParam(defaultValue="") String password,@RequestParam(defaultValue="") String confirm,HttpServletRequest req,HttpServletResponse res,Model m,RedirectAttributes ra){
        noCache(res);HttpSession s=req.getSession();Flow f=flow(s);if(!granted(f))return "redirect:/account/forgot-password";if(!allowed(req,res,m))return "account/reset";
        try{reset.reset(f.email(),f.id(),f.token(),password,confirm);s.invalidate();ra.addFlashAttribute("success","Đã đổi mật khẩu. Hãy đăng nhập bằng mật khẩu mới.");return "redirect:/auth/login";}
        catch(BusinessException ex){m.addAttribute("error",ex.getMessage());return "account/reset";}
    }
}
