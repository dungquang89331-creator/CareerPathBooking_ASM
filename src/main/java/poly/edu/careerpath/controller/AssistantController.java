package poly.edu.careerpath.controller;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataAccessException;
import poly.edu.careerpath.service.AssistantService;
import java.util.*;

@RestController
public class AssistantController {
    private final AssistantService assistant;
    public AssistantController(AssistantService assistant){this.assistant=assistant;}
    @PostMapping("/api/assistant/chat")
    public Map<String,Object> chat(@RequestParam(defaultValue="") String q,HttpSession session){
        if (q.length() > 500) return Map.of("reply", "Vui lòng nhập tối đa 500 ký tự.", "mode", "local");
        if (q.isBlank()) return assistant.answer("", "");
        String previous;
        synchronized (org.springframework.web.util.WebUtils.getSessionMutex(session)) {
            long now = System.currentTimeMillis();
            Long last = (Long) session.getAttribute("AI_LAST");
            if (last != null && now - last < 1800) {
                return Map.of("reply", "Vui lòng đợi vài giây trước khi gửi tiếp.", "mode", "local");
            }
            session.setAttribute("AI_LAST", now);
            previous = Objects.toString(session.getAttribute("AI_PREVIOUS"), "");
            if (!AssistantService.privateQuestion(q) && !AssistantService.isFollowUp(q)) {
                session.setAttribute("AI_PREVIOUS", q);
            }
        }
        try{return assistant.answer(q,previous);}catch(DataAccessException e){return Map.of("reply","Kho dữ liệu hiện không khả dụng. Vui lòng thử lại hoặc xem trang gói tư vấn.","actionUrl","/consultation/list");}
    }
    @PostMapping("/api/assistant/reset") public Map<String,Object> reset(HttpSession session){synchronized(org.springframework.web.util.WebUtils.getSessionMutex(session)){session.removeAttribute("AI_PREVIOUS");session.removeAttribute("AI_LAST");}return Map.of("reply","Đã bắt đầu cuộc trò chuyện mới.");}
}
