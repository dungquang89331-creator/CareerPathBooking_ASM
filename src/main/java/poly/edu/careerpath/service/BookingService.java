package poly.edu.careerpath.service;
import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import poly.edu.careerpath.dto.*; import poly.edu.careerpath.entity.*; import poly.edu.careerpath.repository.*; import poly.edu.careerpath.exception.BusinessException; import poly.edu.careerpath.notification.NotificationService;
import jakarta.servlet.http.HttpSession; import java.time.*; import java.util.*;
@Service @RequiredArgsConstructor public class BookingService {
    private final ConsultantAccountRepository links;
    private final BookingRepository bookings;private final BookingDetailRepository details;private final BookingContactRepository contacts;
    private final ConsultantRepository consultants;private final CartService cart;private final AuthService auth;private final CatalogService catalog;
    private final AccountRepository accounts;private final ConsultationPackageRepository packages;private final NotificationService notifications;private final UploadService uploads;
    @Transactional public Booking checkout(HttpSession session,CheckoutForm form,MultipartFile attachment,String quote){
        Account student=auth.required(session);
        student=accounts.lockByUsername(student.getUsername()).filter(a->Boolean.TRUE.equals(a.getActive()) && Set.of("CUSTOMER","ADMIN","CONSULTANT").contains(a.getRole())).orElseThrow(()->new BusinessException("Tài khoản không được đặt lịch."));
        
        List<CartItem> lines=new ArrayList<>(cart.items(session));
        if(lines.isEmpty())throw new BusinessException("Giỏ đặt lịch đang trống.");
        if ("CUSTOMER".equals(student.getRole())) {
            Set<Integer> activePackages = new HashSet<>(details.activePackageIds(student.getUsername()));
            if(lines.stream().anyMatch(line->activePackages.contains(line.getPackageId())))
                throw new BusinessException(org.springframework.context.i18n.LocaleContextHolder.getLocale().getLanguage().equals("en") ? "You already have an active booking for this package." : "Bạn đã có lịch tư vấn đang hoạt động cho gói này.");
        }
        if (lines.stream().anyMatch(line -> line.getConsultantId() == null)) {
            throw new BusinessException("Vui lòng chọn chuyên viên, ngày và khung giờ hợp lệ.");
        }
        Integer ownId=links.findById(student.getUsername()).map(link->link.getConsultant().getId()).orElse(null);
        Set<Integer> ids=new TreeSet<>();
        for(CartItem line:lines) ids.add(line.getConsultantId());
        if(ownId!=null) ids.add(ownId);
        for(Integer id:ids)consultants.lockById(id).orElseThrow(()->new BusinessException("Chuyên viên không tồn tại."));
        for (Integer id : lines.stream().map(CartItem::getPackageId).distinct().sorted().toList()) {
            packages.lockById(id).orElseThrow(() -> new BusinessException("Một gói trong giỏ đã ngừng cung cấp."));
        }
        var priced=cart.views(lines,student.getRole());
        if (!cart.quote(priced).equals(quote)) {
            throw new BusinessException("Giỏ đặt lịch đã thay đổi. Hãy kiểm tra lại lịch và tổng tiền trước khi xác nhận.");
        }
        // Locks serialize concurrent checkouts for the same consultant (SQL transaction required).
        for(CartItem line:lines){
            cart.validate(line.getPackageId(),line.getConsultantId(),line.getPreferredDate(),line.getPreferredTime());
            ConsultationPackage pkg=catalog.get(line.getPackageId());
            LocalTime start=LocalTime.parse(line.getPreferredTime());LocalTime end=start.plusMinutes(pkg.getDuration());
            if(line.getConsultantId().equals(ownId)) throw new BusinessException("Vui lòng chọn một chuyên viên khác cho buổi học của bạn.");
            List<BookingDetail> occupied=new ArrayList<>(details.occupied(line.getConsultantId(),line.getPreferredDate()));
            links.findByConsultant_Id(line.getConsultantId()).ifPresent(link ->
                occupied.addAll(details.studentOccupied(link.getUsername(),line.getPreferredDate())));
            if(ownId!=null) occupied.addAll(details.occupied(ownId,line.getPreferredDate()));
            for(BookingDetail old:occupied) if(poly.edu.careerpath.util.SlotConflict.overlaps(start,end,LocalTime.parse(old.getPreferredTime()),LocalTime.parse(old.getPreferredTime()).plusMinutes(old.getDurationMinutes())))
                throw new BusinessException("Chuyên viên đã có lịch trùng ngày/giờ: "+line.getPreferredDate()+" "+line.getPreferredTime());
            for(BookingDetail old:details.studentOccupied(student.getUsername(),line.getPreferredDate()))
                if(poly.edu.careerpath.util.SlotConflict.overlaps(start,end,LocalTime.parse(old.getPreferredTime()),LocalTime.parse(old.getPreferredTime()).plusMinutes(old.getDurationMinutes())))
                    throw new BusinessException("Bạn đã có lịch khác trong khoảng thời gian này.");
        }
        for(int i=0;i<lines.size();i++)for(int j=i+1;j<lines.size();j++){
            CartItem a=lines.get(i),b=lines.get(j);
            if(a.getPreferredDate().equals(b.getPreferredDate())){
                LocalTime sa=LocalTime.parse(a.getPreferredTime()),sb=LocalTime.parse(b.getPreferredTime());
                LocalTime ea=sa.plusMinutes(catalog.get(a.getPackageId()).getDuration()),eb=sb.plusMinutes(catalog.get(b.getPackageId()).getDuration());
                if(poly.edu.careerpath.util.SlotConflict.overlaps(sa,ea,sb,eb))throw new BusinessException("Hai gói trong giỏ đang trùng thời gian tư vấn.");
            }
        }
        String uploadedPath=uploads.saveAttachment(attachment);
        Booking booking=new Booking();booking.setAccount(student);booking.setBookingDate(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")));booking.setStatus("NEW");booking.setNote(form.getNote());booking.setPaymentMethod(cart.total(priced).signum()==0?"FREE":form.getPaymentMethod());
        for(var row:priced){CartItem line=row.getItem();BookingDetail d=new BookingDetail();d.setConsultationPackage(catalog.get(line.getPackageId()));d.setConsultant(consultants.findById(line.getConsultantId()).orElseThrow());
            d.setPrice(row.getPrice().doubleValue());d.setBookedDuration(d.getConsultationPackage().getDuration());d.setPreferredDate(line.getPreferredDate());d.setPreferredTime(line.getPreferredTime());d.setPaid(row.getPrice().signum()==0);booking.addDetail(d);}
        booking=bookings.saveAndFlush(booking);
        BookingContact contact=new BookingContact();contact.setBooking(booking);contact.setFullName(form.getFullName().trim());contact.setEmail(form.getEmail().trim());contact.setPhone(poly.edu.careerpath.util.InputRules.localPhone(form.getPhone()));contact.setAttachmentPath(uploadedPath);contacts.save(contact);
        notifications.enqueue(booking,form.getEmail(),contact.getPhone(),"BOOKED");
        return booking;
    }
    public List<Booking> mine(HttpSession s){Account a=auth.required(s);
        
        return bookings.findByAccount_UsernameOrderByIdDesc(a.getUsername());}
    public Booking visible(HttpSession s,Long id){Account a=auth.required(s);Booking b=bookings.findById(id).orElseThrow(()->new BusinessException("Không tìm thấy lịch."));
        if("ADMIN".equals(a.getRole())||b.getAccount().getUsername().equals(a.getUsername()))return b;
        throw new BusinessException("Bạn không có quyền xem lịch này.");
    }
    @Transactional public void cancel(HttpSession session,Long id){
        Account requester = auth.required(session);
        Booking b = bookings.lockById(id).orElseThrow(() -> new BusinessException("Không tìm thấy lịch."));
        if (!Set.of("CUSTOMER","ADMIN","CONSULTANT").contains(requester.getRole()) || !b.getAccount().getUsername().equals(requester.getUsername())) {
            throw new BusinessException("Bạn không thể hủy lịch này.");
        }
        if(!Set.of("NEW","CONFIRMED").contains(b.getStatus()))throw new BusinessException("Trạng thái hiện tại không cho phép hủy.");
        if(b.getDetails().stream().anyMatch(d->LocalDateTime.of(d.getPreferredDate(),LocalTime.parse(d.getPreferredTime())).isBefore(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusHours(24))))throw new BusinessException("Chỉ được hủy trước giờ tư vấn ít nhất 24 giờ.");
        b.setStatus("CANCELLED");bookings.save(b);
        contacts.findById(b.getId()).ifPresent(c->notifications.enqueue(b,c.getEmail(),c.getPhone(),"CANCELLED"));
    }
    public record SortByNewest(){public static org.springframework.data.domain.Sort sort(){return org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC,"id");}}
}
