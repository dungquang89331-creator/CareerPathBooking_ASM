package poly.edu.careerpath.controller.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.core.io.*;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.service.AdminService;
import poly.edu.careerpath.exception.BusinessException;
import java.io.IOException;
import java.time.LocalDate;
import java.nio.file.*;
import java.util.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/booking")
public class BookingAdminController {
    private static final List<String> STATUSES = List.of("NEW", "CONFIRMED", "DONE", "CANCELLED");
    private final BookingRepository repo;
    private final BookingDetailRepository details;
    private final ConsultantRepository consultants;
    private final AdminService service;
    private final BookingContactRepository contacts;

    @ModelAttribute("bookingStatuses")
    public List<String> bookingStatuses() { return STATUSES; }

    @GetMapping({"", "/index"})
    public String index(@RequestParam(name="status", required=false) String status,
                        @RequestParam(name="consultant", required=false) Integer consultant,
                        @RequestParam(name="date", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
                        Model model) {
        String selected = status == null ? "" : status.trim();
        if (!selected.isEmpty() && !STATUSES.contains(selected))
            throw new BusinessException("Trạng thái lọc không hợp lệ.");
        if (consultant != null && consultant <= 0)
            throw new BusinessException("Mã chuyên viên không hợp lệ.");
        List<Booking> rows = selected.isEmpty()
            ? repo.findAll(Sort.by("id").descending()) : repo.findByStatusOrderByIdDesc(selected);
        if (consultant != null || date != null) {
            // Both criteria must match the same appointment line.
            rows = rows.stream().filter(b -> b.getDetails().stream().anyMatch(d ->
                (consultant == null || d.getConsultant() != null && Objects.equals(d.getConsultant().getId(), consultant)) &&
                (date == null || date.equals(d.getPreferredDate())))).toList();
        }
        model.addAttribute("bookings", rows);
        model.addAttribute("date", date);
        model.addAttribute("status", selected);
        model.addAttribute("consultant", consultant);
        model.addAttribute("consultants", consultants.findAll(Sort.by("fullName")));
        return "admin/bookings";
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable("id") Long id, Model model) {
        Booking booking = repo.findById(id).orElseThrow(() -> new BusinessException("Không tìm thấy lịch đặt."));
        model.addAttribute("booking", booking);
        // The repository loads these associations explicitly, including when OSIV is disabled.
        model.addAttribute("details", details.findByBooking_Id(id));
        model.addAttribute("contact", contacts.findById(id).orElse(null));
        return "admin/booking-detail";
    }

    @GetMapping("/attachment/{id}")
    public ResponseEntity<Resource> download(@PathVariable("id") Long id) {
        BookingContact contact = contacts.findById(id).orElseThrow(() -> new BusinessException("Không có thông tin liên hệ."));
        if (contact.getAttachmentPath() == null || contact.getAttachmentPath().isBlank())
            throw new BusinessException("Lịch này không có tài liệu đính kèm.");
        try {
            Path root = Paths.get("private-attachments").toRealPath();
            Path path = Paths.get(contact.getAttachmentPath()).toRealPath();
            if (!path.startsWith(root) || !Files.isRegularFile(path))
                throw new BusinessException("Không tìm thấy tệp đính kèm.");
            Resource resource = new FileSystemResource(path);
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(path.getFileName().toString(), java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_OCTET_STREAM).body(resource);
        } catch (IOException | InvalidPathException ex) {
            throw new BusinessException("Không tìm thấy tệp đính kèm.");
        }
    }

    @PostMapping("/status/{id}")
    public String status(@PathVariable("id") Long id, @RequestParam("status") String status, RedirectAttributes ra) {
        try { service.bookingStatus(id, status); ra.addFlashAttribute("success", "Đã đổi trạng thái."); }
        catch (BusinessException ex) { ra.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/admin/booking/detail/" + id;
    }

    @PostMapping("/paid/{id}")
    public String paid(@PathVariable("id") Long id, @RequestParam("paid") boolean paid,
                       @RequestParam("bookingId") Long bookingId, RedirectAttributes ra) {
        try { service.markPaid(id, bookingId, paid); ra.addFlashAttribute("success", "Đã cập nhật trạng thái thanh toán (thủ công)."); }
        catch (BusinessException ex) { ra.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/admin/booking/detail/" + bookingId;
    }
}
