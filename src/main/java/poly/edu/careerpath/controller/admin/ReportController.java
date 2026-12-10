package poly.edu.careerpath.controller.admin;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;
import poly.edu.careerpath.service.*;import poly.edu.careerpath.repository.*;
@Controller @RequiredArgsConstructor @RequestMapping("/admin/report") public class ReportController {
    private final AdminService service;private final NotificationOutboxRepository notifications;
    @GetMapping({"","/index"}) public String index(Model m){m.addAttribute("categoryReport",service.categoryReport());m.addAttribute("customers",service.topCustomers());m.addAttribute("consultantReport",service.consultantReport());return "admin/reports";}
    @GetMapping("/notifications") public String notifications(Model m){m.addAttribute("outbox",notifications.findAll(org.springframework.data.domain.Sort.by("id").descending()));return "admin/notifications";}
}
