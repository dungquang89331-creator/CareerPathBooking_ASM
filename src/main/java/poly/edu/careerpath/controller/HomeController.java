package poly.edu.careerpath.controller;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import poly.edu.careerpath.service.*;import poly.edu.careerpath.repository.*;import java.util.*;
@Controller @RequiredArgsConstructor public class HomeController {
    private final CatalogService catalog;private final BookingRepository bookings;
    @Value("${app.ui-test.enabled:false}") private boolean uiTestEnabled;
    @Value("${spring.datasource.url:}") private String datasourceUrl = "";
    @GetMapping({"/","/home/index"}) public String home(Model m){m.addAttribute("featured",catalog.featured());m.addAttribute("popular",catalog.popular());var activeExperts = catalog.consultants();m.addAttribute("experts",activeExperts);m.addAttribute("activeExpertCount",activeExperts.size());m.addAttribute("teamMembers",TeamRoster.members(path -> new ClassPathResource("static" + path).exists()));m.addAttribute("totalPackages",catalog.packageCount());m.addAttribute("totalBookings",bookings.countByStatusNot("CANCELLED"));return "home/index";}
    @GetMapping("/home/about") public String about(){return "home/about";}
    @GetMapping("/home/help") public String help(){return "home/help";}
    @GetMapping("/home/contact") public String contact(){return "home/contact";}
    @ResponseBody @GetMapping("/system/status") public Map<String,Object> status(){boolean testDatabase = uiTestEnabled && java.util.Arrays.stream(datasourceUrl.split(";"))
            .anyMatch(part -> part.trim().equalsIgnoreCase("databaseName=CareerPathBooking_ASM_TEST"));
        return Map.of("status","UP","service","CareerPath Booking Portal","uiTestDatabase",testDatabase);}
}
