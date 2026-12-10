package poly.edu.careerpath.interceptor;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Component;import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.*;import java.util.Set;import poly.edu.careerpath.entity.*;import poly.edu.careerpath.repository.*;
@Component @RequiredArgsConstructor public class AuthInterceptor implements HandlerInterceptor {
    private final AccountRepository accounts;
    @Override public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler)throws Exception{
        String path=req.getServletPath();
        HttpSession session=req.getSession(false);String username=session==null?null:(String)session.getAttribute("CURRENT_USER");
        Account a=username==null?null:accounts.findById(username).filter(x->Boolean.TRUE.equals(x.getActive())&&poly.edu.careerpath.util.CredentialStamp.equal(poly.edu.careerpath.util.CredentialStamp.of(x),(String)session.getAttribute("CREDENTIAL_STAMP"))).orElse(null);
        if(username!=null&&a==null){session.invalidate();}

        if(path.equals("/")||path.startsWith("/home/")||path.startsWith("/consultation/")||path.equals("/system/status")||("POST".equals(req.getMethod()) && (path.equals("/api/assistant/chat")||path.equals("/api/assistant/reset")))||path.equals("/auth/login")||path.equals("/auth/access-denied")
          ||path.equals("/account/sign-up")||path.equals("/account/forgot-password")||path.equals("/account/reset-password")||path.equals("/account/verify-otp")||path.equals("/account/resend-otp"))return true;
        if(a==null){if(path.startsWith("/cart/")||path.equals("/cart"))return true;if("GET".equals(req.getMethod()) && path.equals("/booking/checkout"))req.getSession().setAttribute("AFTER_LOGIN","/booking/checkout");req.setAttribute("auditOutcome","BLOCKED");res.sendRedirect(req.getContextPath()+"/auth/login");return false;}
        String role=a.getRole();session.setAttribute("CURRENT_ROLE",role);
        boolean allowed;
        if(path.startsWith("/admin/"))allowed="ADMIN".equals(role);
        else if(path.startsWith("/consultant/"))allowed="CONSULTANT".equals(role)||"ADMIN".equals(role);
        else if(path.equals("/cart")||path.startsWith("/cart/"))allowed=Set.of("CUSTOMER","CONSULTANT","ADMIN").contains(role);
        else if(path.startsWith("/booking/checkout")||path.startsWith("/booking/form")||path.startsWith("/booking/save")||path.startsWith("/booking/cancel")||path.startsWith("/booking/my-packages"))allowed=Set.of("CUSTOMER","CONSULTANT","ADMIN").contains(role);
        else if(path.startsWith("/booking/"))allowed=Set.of("CUSTOMER","CONSULTANT","ADMIN").contains(role);
        else if(path.startsWith("/account/"))allowed=Set.of("CUSTOMER","CONSULTANT","ADMIN").contains(role);
        else allowed=true;
        if(!allowed){req.setAttribute("auditOutcome","BLOCKED");res.sendRedirect(req.getContextPath()+"/auth/access-denied");return false;}return true;
    }
}
