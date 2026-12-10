package poly.edu.careerpath;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import poly.edu.careerpath.controller.GlobalExceptionHandler;
import poly.edu.careerpath.controller.admin.BookingAdminController;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.service.AdminService;
import java.time.LocalDate;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

/** Renders real Thymeleaf templates; repositories are mocked, not SQL Server. */
@SpringJUnitConfig(BookingAdminRegressionTest.Config.class)
@WebAppConfiguration
class BookingAdminRegressionTest {
    @TestConfiguration @EnableWebMvc @Import({BookingAdminController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean BookingRepository bookings(){return mock(BookingRepository.class);}
        @Bean BookingDetailRepository details(){return mock(BookingDetailRepository.class);}
        @Bean ConsultantRepository consultants(){return mock(ConsultantRepository.class);}
        @Bean BookingContactRepository contacts(){return mock(BookingContactRepository.class);}
        @Bean AdminService admin(){return mock(AdminService.class);}
        @Bean SpringTemplateEngine templateEngine(){
            ClassLoaderTemplateResolver r=new ClassLoaderTemplateResolver();
            r.setPrefix("templates/");r.setSuffix(".html");r.setTemplateMode("HTML");r.setCharacterEncoding("UTF-8");r.setCacheable(false);
            SpringTemplateEngine e=new SpringTemplateEngine();e.setTemplateResolver(r);return e;
        }
        @Bean ThymeleafViewResolver thymeleafViewResolver(SpringTemplateEngine e){
            ThymeleafViewResolver r=new ThymeleafViewResolver();r.setTemplateEngine(e);r.setCharacterEncoding("UTF-8");r.setOrder(0);return r;
        }
    }
    @Autowired WebApplicationContext context;
    @Autowired BookingRepository repo;
    @Autowired BookingDetailRepository details;
    @Autowired ConsultantRepository consultants;
    @Autowired BookingContactRepository contacts;
    @Autowired AdminService admin;
    MockMvc mvc;
    @BeforeEach void setup(){
        reset(repo,details,consultants,contacts,admin);
        when(repo.findAll(any(Sort.class))).thenReturn(List.of());
        when(consultants.findAll(any(Sort.class))).thenReturn(List.of());
        mvc=MockMvcBuilders.webAppContextSetup(context).build();
    }
    private Booking sample(){
        Booking b=new Booking();b.setId(31L);b.setBookingDate(LocalDate.of(2026,12,1));
        Account a=new Account();a.setUsername("student");a.setFullname("Nguyễn Văn An");b.setAccount(a);
        b.addDetail(line(1,LocalDate.of(2026,12,10)));b.addDetail(line(2,LocalDate.of(2026,12,11)));return b;
    }
    private BookingDetail line(int id,LocalDate day){
        Consultant c=new Consultant();c.setId(id);c.setFullName("Chuyên viên "+id);
        ConsultationPackage p=new ConsultationPackage();p.setName("Tư vấn");p.setDuration(60);p.setPrice(100000d);
        BookingDetail d=new BookingDetail();d.setId((long)id);d.setConsultant(c);d.setConsultationPackage(p);d.setPrice(100000d);d.setPreferredDate(day);d.setPreferredTime("09:00");return d;
    }
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder common(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder r){
        return r.sessionAttr("csrfToken","test-token").flashAttr("defaultTheme","default").flashAttr("onlineFont",false).flashAttr("currentRole","ADMIN");
    }
    @Test void emptyListRendersHtml() throws Exception {
        mvc.perform(common(get("/admin/booking/index"))).andExpect(status().isOk()).andExpect(view().name("admin/bookings")).andExpect(content().string(containsString("Chưa có lịch phù hợp")));
    }
    @Test void populatedListRendersHtml() throws Exception {
        when(repo.findAll(any(Sort.class))).thenReturn(List.of(sample()));
        mvc.perform(common(get("/admin/booking/index"))).andExpect(status().isOk()).andExpect(content().string(containsString("Nguyễn Văn An")));
    }
    @Test void matchingConsultantAndDateMustBeSameLine() throws Exception {
        when(repo.findAll(any(Sort.class))).thenReturn(List.of(sample()));
        mvc.perform(common(get("/admin/booking/index").param("consultant","1").param("date","2026-12-11"))).andExpect(status().isOk()).andExpect(model().attribute("bookings",List.of()));
    }
    @Test void matchingFiltersReturnBooking() throws Exception {
        Booking b=sample();when(repo.findByStatusOrderByIdDesc("NEW")).thenReturn(List.of(b));
        mvc.perform(common(get("/admin/booking/index").param("status","NEW").param("consultant","1").param("date","2026-12-10"))).andExpect(status().isOk()).andExpect(model().attribute("bookings",List.of(b)));
    }
    @Test void detailRendersWithoutContact() throws Exception {
        Booking b=sample();when(repo.findById(31L)).thenReturn(Optional.of(b));when(details.findByBooking_Id(31L)).thenReturn(b.getDetails());when(contacts.findById(31L)).thenReturn(Optional.empty());
        mvc.perform(common(get("/admin/booking/detail/31"))).andExpect(status().isOk()).andExpect(view().name("admin/booking-detail")).andExpect(content().string(containsString("Chi tiết lịch #31")));
    }
    @Test void paymentForwardsBookingAndDetailIds() throws Exception {
        mvc.perform(post("/admin/booking/paid/7").param("bookingId","31").param("paid","true")).andExpect(redirectedUrl("/admin/booking/detail/31"));verify(admin).markPaid(7L,31L,true);
    }
}
