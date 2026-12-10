package poly.edu.careerpath.interceptor;
import org.springframework.stereotype.Component;import org.springframework.web.servlet.HandlerInterceptor;import jakarta.servlet.http.*;
import org.slf4j.*;import java.time.*;
@Component public class LogInterceptor implements HandlerInterceptor {
    private static final Logger LOG=LoggerFactory.getLogger(LogInterceptor.class);
    @Override public void afterCompletion(HttpServletRequest req,HttpServletResponse res,Object handler,Exception ex){
        if(ex!=null) LOG.error("Request/render failure: {} {} handler={}",req.getMethod(),req.getServletPath(),handler,ex);
        HttpSession s=req.getSession(false);String u=s==null?"GUEST":String.valueOf(s.getAttribute("CURRENT_USER"));String role=s==null?"GUEST":String.valueOf(s.getAttribute("CURRENT_ROLE"));
        boolean blocked="BLOCKED".equals(req.getAttribute("auditOutcome"))||res.getStatus()==403;
        LOG.info("{} {} user={} role={} time={} result={} status={}",req.getMethod(),req.getServletPath(),u,role,LocalDateTime.now(),blocked?"BLOCKED":"ALLOWED",res.getStatus());
    }
}
