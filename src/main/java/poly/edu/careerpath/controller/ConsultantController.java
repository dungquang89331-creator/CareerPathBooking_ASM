package poly.edu.careerpath.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import jakarta.servlet.http.HttpSession;
import poly.edu.careerpath.service.AuthService;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.exception.BusinessException;
import java.time.*;
import java.util.*;

@Controller @RequiredArgsConstructor @RequestMapping("/consultant")
public class ConsultantController {
    private final AuthService auth;
    private final ConsultantAccountRepository links;
    private final BookingDetailRepository details;
    private final poly.edu.careerpath.service.ConsultantStudentService students;

    @GetMapping("/schedule")
    public String schedule(HttpSession session, Model model,
        @RequestParam(required=false) @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(required=false) String status) {
        Account account = auth.required(session);
        List<BookingDetail> assigned;
        if ("ADMIN".equals(account.getRole())) {
            assigned = details.findAllByOrderByPreferredDateAscPreferredTimeAsc();
        } else if ("CONSULTANT".equals(account.getRole())) {
            assigned = links.findById(account.getUsername())
                .map(link -> details.findByConsultant_IdOrderByPreferredDateAscPreferredTimeAsc(link.getConsultant().getId()))
                .orElse(List.of());
        } else throw new BusinessException("Bạn không có quyền xem lịch này.");
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        model.addAttribute("totalSessions", assigned.size());
        LocalDate today=now.toLocalDate();LocalDate week=today.with(java.time.DayOfWeek.MONDAY);LocalDate month=today.withDayOfMonth(1);
        model.addAttribute("weekSessions",assigned.stream().filter(d->!d.getPreferredDate().isBefore(week)&&d.getPreferredDate().isBefore(week.plusWeeks(1))).count());
        model.addAttribute("monthSessions",assigned.stream().filter(d->!d.getPreferredDate().isBefore(month)&&d.getPreferredDate().isBefore(month.plusMonths(1))).count());
        long done=assigned.stream().filter(d->"DONE".equals(d.getBooking().getStatus())).count();
        model.addAttribute("completionRate",assigned.isEmpty()?0:Math.round(done*100.0/assigned.size()));
        model.addAttribute("newSessions",assigned.stream().filter(d->"NEW".equals(d.getBooking().getStatus())).count());
        model.addAttribute("confirmedSessions",assigned.stream().filter(d->"CONFIRMED".equals(d.getBooking().getStatus())).count());
        model.addAttribute("todaySessions", assigned.stream().filter(d -> now.toLocalDate().equals(d.getPreferredDate()) && !"CANCELLED".equals(d.getBooking().getStatus())).count());
        model.addAttribute("upcomingSessions", assigned.stream().filter(d -> Set.of("NEW", "CONFIRMED").contains(d.getBooking().getStatus()) && !LocalDateTime.of(d.getPreferredDate(), LocalTime.parse(d.getPreferredTime())).isBefore(now)).count());
        model.addAttribute("doneSessions", assigned.stream().filter(d -> "DONE".equals(d.getBooking().getStatus())).count());
        model.addAttribute("cancelledSessions", assigned.stream().filter(d -> "CANCELLED".equals(d.getBooking().getStatus())).count());
        model.addAttribute("customerCount", assigned.stream().map(d -> d.getBooking().getAccount().getUsername()).distinct().count());
        model.addAttribute("rows", assigned.stream().filter(d -> date == null || date.equals(d.getPreferredDate())).filter(d -> status == null || status.isBlank() || status.equals(d.getBooking().getStatus())).toList());
        model.addAttribute("date", date);
        model.addAttribute("status", status);
        model.addAttribute("statuses", List.of("NEW", "CONFIRMED", "DONE", "CANCELLED"));
        return "consultant/schedule";
    }
    @GetMapping("/students") public String students(HttpSession session,Model model,@RequestParam(defaultValue="") String keyword,@RequestParam(required=false) Integer packageId,@RequestParam(required=false) String status){
        model.addAttribute("students",students.list(auth.required(session),keyword,packageId,status));model.addAttribute("keyword",keyword);model.addAttribute("packageId",packageId);model.addAttribute("status",status);return "consultant/students";
    }
    @GetMapping("/students/{username}") public String student(HttpSession session,Model model,@PathVariable String username){
        model.addAttribute("student",students.detail(auth.required(session),username));return "consultant/student-detail";
    }
    @PostMapping("/students/disable") public String disable(HttpSession session,@RequestParam String username,@RequestParam String reason,org.springframework.web.servlet.mvc.support.RedirectAttributes flash){
        students.disable(auth.required(session),username,reason);flash.addFlashAttribute("success",message("student.disabled"));return "redirect:/consultant/students";
    }
    private String message(String key){return messages.getMessage("repair."+key,null,org.springframework.context.i18n.LocaleContextHolder.getLocale());}
    private final org.springframework.context.MessageSource messages;
}
