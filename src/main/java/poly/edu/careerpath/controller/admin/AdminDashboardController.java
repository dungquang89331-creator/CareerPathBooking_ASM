package poly.edu.careerpath.controller.admin;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.GetMapping;import org.springframework.ui.Model;
import poly.edu.careerpath.repository.*;
@Controller @RequiredArgsConstructor public class AdminDashboardController {
    private final AccountRepository accounts;private final BookingRepository bookings;private final ConsultationPackageRepository packages;private final ConsultantRepository consultants;
    @GetMapping("/admin/dashboard") public String dashboard(Model m){m.addAttribute("accountCount",accounts.count());m.addAttribute("bookingCount",bookings.count());m.addAttribute("packageCount",packages.count());m.addAttribute("consultantCount",consultants.count());
        m.addAttribute("latest",bookings.findAll(org.springframework.data.domain.PageRequest.of(0,6,org.springframework.data.domain.Sort.by("id").descending())).getContent());return "admin/dashboard";}
}
