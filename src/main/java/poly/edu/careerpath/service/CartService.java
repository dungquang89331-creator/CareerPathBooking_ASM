package poly.edu.careerpath.service;
import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Service; import jakarta.servlet.http.HttpSession;
import poly.edu.careerpath.dto.*; import poly.edu.careerpath.entity.*; import poly.edu.careerpath.repository.*; import poly.edu.careerpath.exception.BusinessException;
import java.util.*; import java.math.BigDecimal; import java.time.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.springframework.web.util.WebUtils;
@Service @RequiredArgsConstructor public class CartService {
    private final CatalogService catalog;
    private final ConsultantPackageRepository relations;
    public static final List<String> TIMES=List.of("08:00","08:30","09:00","09:30","10:00","10:30","11:00","13:00","13:30","14:00","14:30","15:00","15:30","16:00","16:30");
    public List<CartItem> items(HttpSession session) {
        synchronized (WebUtils.getSessionMutex(session)) {
            return cart(session).stream().map(item -> {
                CartItem copy = new CartItem(item.getPackageId());
                copy.setLineId(item.getLineId());
                copy.setConsultantId(item.getConsultantId());
                copy.setPreferredDate(item.getPreferredDate());
                copy.setPreferredTime(item.getPreferredTime());
                return copy;
            }).toList();
        }
    }

    @SuppressWarnings("unchecked")
    private List<CartItem> cart(HttpSession session) {
        Object raw = session.getAttribute("CART");
        if (raw instanceof List<?>) return (List<CartItem>) raw;
        List<CartItem> result = new ArrayList<>();
        session.setAttribute("CART", result);
        return result;
    }

    public void add(HttpSession session, Integer packageId) {
        add(session,packageId,1);
    }
    public void add(HttpSession session,Integer packageId,int quantity) {
        if(quantity!=1 && quantity!=2) throw new BusinessException("Số buổi không hợp lệ.");
        synchronized (WebUtils.getSessionMutex(session)) {
            catalog.get(packageId);
            if (catalog.availableConsultants(packageId).isEmpty()) throw new BusinessException("Hiện chưa có chuyên viên phù hợp với gói tư vấn này.");
            List<CartItem> lines = cart(session);
            if (lines.stream().anyMatch(line -> Objects.equals(line.getPackageId(), packageId)))
                throw new BusinessException("Gói tư vấn này đã tồn tại trong giỏ hàng.");
            if (lines.size() + quantity > 15) throw new BusinessException("Giỏ tối đa 15 gói tư vấn.");
            for(int i=0;i<quantity;i++) lines.add(new CartItem(packageId));
        }
    }

    public void update(HttpSession session, CartLineForm form) {
        synchronized (WebUtils.getSessionMutex(session)) {
            CartItem item = cart(session).stream().filter(i -> i.getLineId().equals(form.getLineId()))
                    .findFirst().orElseThrow(() -> new BusinessException("Không tìm thấy mục trong giỏ."));
            validate(item.getPackageId(), form.getConsultantId(), form.getPreferredDate(), form.getPreferredTime());
            item.setConsultantId(form.getConsultantId());
            item.setPreferredDate(form.getPreferredDate());
            item.setPreferredTime(form.getPreferredTime());
        }
    }
    public void validate(Integer pid,Integer cid,LocalDate day,String time){
        if(pid==null||cid==null||day==null||time==null||!TIMES.contains(time)) throw new BusinessException("Vui lòng chọn chuyên viên, ngày và khung giờ hợp lệ.");
        LocalDateTime now=LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        if(day.isBefore(now.toLocalDate())) throw new BusinessException("Không thể đặt ngày trong quá khứ.");
        ConsultationPackage pkg=catalog.get(pid);
        if(!relations.existsByConsultant_IdAndConsultationPackage_Id(cid,pid)||catalog.availableConsultants(pid).stream().noneMatch(c->c.getId().equals(cid)))
            throw new BusinessException("Chuyên viên không cung cấp gói tư vấn này.");
        if(pkg.getDuration()==null||pkg.getDuration()<15||pkg.getDuration()>480)throw new BusinessException("Thời lượng gói không hợp lệ.");
        LocalDateTime start=LocalDateTime.of(day,LocalTime.parse(time));
        if(start.plusMinutes(pkg.getDuration()).isAfter(day.atTime(19,0))) throw new BusinessException("Khung giờ vượt giờ làm việc.");
        if(start.isBefore(now.plusMinutes(30))) throw new BusinessException("Vui lòng đặt lịch trước ít nhất 30 phút.");
    }
    public void remove(HttpSession session, String id) {
        synchronized (WebUtils.getSessionMutex(session)) {
            cart(session).removeIf(item -> item.getLineId().equals(id));
        }
    }

    public void clear(HttpSession session) {
        synchronized (WebUtils.getSessionMutex(session)) {
            session.removeAttribute("CART");
        }
    }

    public BigDecimal total(List<CartView> rows) {
        return rows.stream().map(CartView::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<CartView> views(List<CartItem> items,String role) {
        var rows=views(items);
        if ("CONSULTANT".equals(role)) {
            for(var row:rows) { row.price=BigDecimal.ZERO; row.discount=100; }
        }
        return rows;
    }

    public List<CartView> views(List<CartItem> items) {
        var rows=items.stream().map(item -> catalog.availablePackage(item.getPackageId())
                .map(pkg -> new CartView(item, pkg, catalog.availableConsultants(pkg.getId())))
                .orElseGet(() -> new CartView(item, null, List.of()))).toList();
        applyCombo(rows,Combo.now());
        return rows;
    }
    static void applyCombo(List<CartView> rows, Combo offer) {
        boolean eligible=rows.stream().filter(v->v.pkg!=null && !v.consultants.isEmpty()).count()>=2;
        for(var row:rows) {
            row.discount=eligible && row.pkg!=null && !row.consultants.isEmpty()?offer.percent():0;
            row.price=row.pkg==null?BigDecimal.ZERO:row.discount==0?BigDecimal.valueOf(row.pkg.getPrice()):offer.price(row.pkg.getPrice());
        }
    }

    // Compare the reviewed items, slots, prices and durations to the server's current cart.
    public String quote(List<CartView> rows) {
        StringBuilder text = new StringBuilder();
        for (CartView row : rows) {
            CartItem item = row.getItem();
            ConsultationPackage pkg = row.getPkg();
            text.append(item.getLineId()).append('|').append(item.getPackageId()).append('|')
                    .append(item.getConsultantId()).append('|').append(item.getPreferredDate()).append('|')
                    .append(item.getPreferredTime()).append('|');
            if (pkg != null) text.append(row.getPrice()).append('|').append(row.getDiscount()).append('|').append(pkg.getPrice()).append('|').append(pkg.getDuration());
            text.append('\n');
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    @lombok.Getter public static class CartView {
        private BigDecimal price; private int discount;
        private final CartItem item; private final ConsultationPackage pkg; private final List<Consultant> consultants;
        public CartView(CartItem item,ConsultationPackage pkg,List<Consultant> consultants){this.item=item;this.pkg=pkg;this.consultants=consultants;this.price=pkg==null?BigDecimal.ZERO:BigDecimal.valueOf(pkg.getPrice());}
    }
}
