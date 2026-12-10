package poly.edu.careerpath.controller;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;import jakarta.servlet.http.*;import jakarta.validation.Valid;
import poly.edu.careerpath.dto.*;import poly.edu.careerpath.service.*;import poly.edu.careerpath.exception.BusinessException;
@Controller @RequiredArgsConstructor public class AuthController {
    private final AuthService auth;
    private final LoginRateLimiter loginRateLimiter;
    @GetMapping("/auth/login") public String loginPage(Model m){m.addAttribute("form",new LoginForm());return "auth/login";}
    @PostMapping("/auth/login") public String login(@Valid @ModelAttribute("form") LoginForm f,BindingResult result,HttpServletRequest request,HttpServletResponse response,Model m){
        if(result.hasErrors())return "auth/login";
        if (!loginRateLimiter.allow(request.getRemoteAddr())) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            m.addAttribute("error", "Bạn đã thử đăng nhập nhiều lần. Vui lòng đợi một phút.");
            return "auth/login";
        }
        try{auth.login(f,request);}catch(BusinessException e){m.addAttribute("error",e.getMessage());return "auth/login";}
        String role=(String)request.getSession().getAttribute("CURRENT_ROLE");
        Object saved=request.getSession().getAttribute("AFTER_LOGIN");request.getSession().removeAttribute("AFTER_LOGIN");
        if(java.util.Set.of("CUSTOMER","ADMIN","CONSULTANT").contains(role)&&"/booking/checkout".equals(saved))return "redirect:/booking/checkout";
        return "redirect:"+("ADMIN".equals(role)?"/admin/dashboard":"CONSULTANT".equals(role)?"/consultant/schedule":"/home/index");
    }
    @PostMapping("/auth/logout") public String logout(HttpServletRequest req){java.util.Locale locale=org.springframework.context.i18n.LocaleContextHolder.getLocale();req.getSession().invalidate();req.getSession(true).setAttribute(org.springframework.web.servlet.i18n.SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME,locale);return "redirect:/auth/login";}
    @GetMapping("/auth/access-denied") public String denied(){return "error/denied";}
    @GetMapping("/account/sign-up") public String signup(Model m){m.addAttribute("form",new RegisterForm());return "auth/signup";}
    @PostMapping("/account/sign-up") public String signupSave(@Valid @ModelAttribute("form") RegisterForm f,BindingResult result,Model m,RedirectAttributes ra){
        if(result.hasErrors())return "auth/signup";
        try{auth.register(f);ra.addFlashAttribute("success","Đăng ký thành công! Vui lòng đăng nhập.");return "redirect:/auth/login";}catch(BusinessException e){m.addAttribute("error",e.getMessage());return "auth/signup";}
    }
}
