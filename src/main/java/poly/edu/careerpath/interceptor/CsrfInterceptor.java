package poly.edu.careerpath.interceptor;
import org.springframework.stereotype.Component;import org.springframework.web.servlet.HandlerInterceptor;import jakarta.servlet.http.*;
import java.security.*;import java.util.*;import java.nio.charset.StandardCharsets;
@Component public class CsrfInterceptor implements HandlerInterceptor {
    private final SecureRandom random=new SecureRandom();
    @Override public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler)throws Exception{
        HttpSession session = req.getSession();
        String token;
        synchronized (org.springframework.web.util.WebUtils.getSessionMutex(session)) {
            token = (String) session.getAttribute("csrfToken");
            if (token == null) {
                byte[] bytes = new byte[32];
                random.nextBytes(bytes);
                token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                session.setAttribute("csrfToken", token);
            }
        }
        if(!Set.of("POST","PUT","PATCH","DELETE").contains(req.getMethod()))return true;
        String received=req.getHeader("X-CSRF-TOKEN");if(received==null)received=req.getParameter("_csrf");
        if(received==null||!MessageDigest.isEqual(token.getBytes(StandardCharsets.UTF_8),received.getBytes(StandardCharsets.UTF_8))){req.setAttribute("auditOutcome","BLOCKED");res.sendError(403,"CSRF token không hợp lệ. Vui lòng tải lại trang.");return false;}
        return true;
    }
}
