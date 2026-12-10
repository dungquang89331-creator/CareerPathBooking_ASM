package poly.edu.careerpath.controller;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Controller;import org.springframework.web.bind.annotation.*;import org.springframework.ui.Model;import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;import jakarta.servlet.http.HttpSession;import jakarta.validation.Valid;import org.springframework.web.multipart.MultipartFile;
import poly.edu.careerpath.service.*;import poly.edu.careerpath.dto.*;import poly.edu.careerpath.entity.*;import poly.edu.careerpath.repository.*;import poly.edu.careerpath.exception.BusinessException;
import java.util.*;
@Controller @RequiredArgsConstructor @RequestMapping("/booking") public class BookingController {
    private final BookingService booking;private final CartService cart;private final AuthService auth;
    private final BookingRepository bookings;private final ConsultantAccountRepository consultantAccounts;private final BookingDetailRepository details;
    @GetMapping({"/checkout","/form"}) public String checkout(HttpSession s,Model m){
        if(cart.items(s).isEmpty())return "redirect:/cart/index";
        CheckoutForm form=new CheckoutForm();Account a=auth.required(s);form.setFullName(a.getFullname());form.setEmail(a.getEmail());
        m.addAttribute("form",form);checkoutModel(s,m);return "booking/checkout";
    }
    private void checkoutModel(HttpSession session, Model model) {
        var rows = cart.views(cart.items(session),auth.required(session).getRole());
        model.addAttribute("rows", rows);
        model.addAttribute("total", cart.total(rows));
        model.addAttribute("quote", cart.quote(rows));
        model.addAttribute("canConfirm", !rows.isEmpty() && rows.stream()
                .allMatch(row -> row.getPkg() != null && row.getItem().getConsultantId() != null
                        && row.getItem().getPreferredDate() != null && row.getItem().getPreferredTime() != null));
    }
    @PostMapping({"/checkout","/save"})
    public String checkoutSave(@Valid @ModelAttribute("form") CheckoutForm form, BindingResult errors,
            @RequestParam(value="attachment", required=false) MultipartFile attachment,
            @RequestParam(defaultValue="") String quote, HttpSession session, Model model, RedirectAttributes flash) {
        synchronized (org.springframework.web.util.WebUtils.getSessionMutex(session)) {
            if (!errors.hasErrors()) {
                try {
                    Booking created = booking.checkout(session, form, attachment, quote);
                    cart.clear(session);
                    flash.addFlashAttribute("success", "Đặt lịch thành công, mã #" + created.getId()
                            + ". Thông báo được gửi khi đã cấu hình nhà cung cấp.");
                    return "redirect:/booking/detail/" + created.getId();
                } catch (BusinessException ex) {
                    model.addAttribute("error", ex.getMessage());
                }
            }
            checkoutModel(session, model);
            return "booking/checkout";
        }
    }
    @GetMapping("/list") public String list(HttpSession s,Model m){m.addAttribute("bookings",booking.mine(s));return "booking/list";
    }
    @GetMapping("/detail/{id}") public String detail(@PathVariable("id") Long id,HttpSession s,Model m){
        Account a=auth.required(s);
        Booking b=bookings.findById(id).orElseThrow(()->new BusinessException("Không tìm thấy lịch."));
        boolean owner=b.getAccount().getUsername().equals(a.getUsername());
        List<BookingDetail> visibleDetails=details.findByBooking_Id(id);
        if(!owner && !"ADMIN".equals(a.getRole())){
            Integer cid="CONSULTANT".equals(a.getRole()) ? consultantAccounts.findById(a.getUsername())
                .map(c->c.getConsultant().getId()).orElse(-1) : -1;
            visibleDetails=visibleDetails.stream().filter(d->d.getConsultant().getId().equals(cid)).toList();
            if(visibleDetails.isEmpty()) throw new BusinessException("Không có quyền xem lịch này.");
        }
        m.addAttribute("booking",b);
        m.addAttribute("assignedAdvisorView", !owner && "CONSULTANT".equals(a.getRole()));
        m.addAttribute("balance",visibleDetails.stream().filter(d->!Boolean.TRUE.equals(d.getPaid())).mapToDouble(BookingDetail::getPrice).sum());
        m.addAttribute("allDetails",visibleDetails);return "booking/detail";
    }
    @PostMapping("/cancel/{id}") public String cancel(@PathVariable("id") Long id,HttpSession s,RedirectAttributes ra){try{booking.cancel(s,id);ra.addFlashAttribute("success","Đã hủy lịch.");}catch(BusinessException ex){ra.addFlashAttribute("error",ex.getMessage());}return "redirect:/booking/list";}
    @GetMapping("/my-packages") public String myPackages(HttpSession s,Model m){List<Booking> b=booking.mine(s);m.addAttribute("packages",b.stream().filter(x->!"CANCELLED".equals(x.getStatus())).flatMap(x->x.getDetails().stream()).map(BookingDetail::getConsultationPackage).distinct().toList());return "booking/my-packages";}
}
