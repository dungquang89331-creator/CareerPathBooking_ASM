package poly.edu.careerpath.service;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import poly.edu.careerpath.dto.*;import poly.edu.careerpath.entity.*;import poly.edu.careerpath.repository.*;import poly.edu.careerpath.exception.BusinessException;

import org.springframework.data.domain.Pageable;
import java.util.*; import poly.edu.careerpath.util.InputRules;
@Service @RequiredArgsConstructor public class AdminService {
    private final ConsultationCategoryRepository categories;private final ConsultationPackageRepository packages;private final ConsultantRepository consultants;
    private final ConsultantAccountRepository consultantAccounts;private final ConsultantPackageRepository offerings;private final AccountRepository accounts;
    private final BookingRepository bookings;private final BookingDetailRepository details;private final AccountPasswordService passwordService;
    private final PasswordResetTokenRepository resetTokens;
    @Transactional public void saveCategory(CategoryForm f){ConsultationCategory c=categories.findById(f.getId()).orElse(new ConsultationCategory());c.setId(f.getId().trim());c.setName(f.getName().trim());categories.save(c);}
    @Transactional public void deleteCategory(String id){if(!packages.findByCategory_Id(id).isEmpty())throw new BusinessException("Không thể xóa danh mục đang có gói tư vấn.");categories.deleteById(id);}
    @Transactional public void savePackage(PackageForm f,String image){ConsultationPackage p=f.getId()==null?new ConsultationPackage():packages.findById(f.getId()).orElseThrow(()->new BusinessException("Không có gói tư vấn."));
        if(f.getPrice()==null||!Double.isFinite(f.getPrice())||f.getPrice()<0||f.getPrice()>1_000_000_000d)throw new BusinessException("Giá gói không hợp lệ.");
        p.setName(f.getName().trim());p.setPrice(f.getPrice());p.setDuration(f.getDuration());p.setDescription(f.getDescription());p.setActive(Boolean.TRUE.equals(f.getActive()));
        p.setCategory(categories.findById(f.getCategoryId()).orElseThrow(()->new BusinessException("Loại tư vấn không hợp lệ.")));
        if(image!=null)p.setImage(image);else if(f.getImage()!=null&&!f.getImage().isBlank())p.setImage(f.getImage().trim());
        packages.save(p);}
    @Transactional public void removePackage(int id){ConsultationPackage p=packages.findById(id).orElseThrow(()->new BusinessException("Không tìm thấy gói."));
        if(!details.findByConsultationPackage_Id(id).isEmpty()){p.setActive(false);packages.save(p);}else{offerings.deleteByConsultationPackage_Id(id);packages.delete(p);}}
    @Transactional public void saveConsultant(ConsultantForm f){Consultant c=f.getId()==null?new Consultant():consultants.findById(f.getId()).orElseThrow(()->new BusinessException("Không tìm thấy chuyên viên."));
        consultants.findByEmailIgnoreCase(f.getEmail()).filter(existing->!Objects.equals(existing.getId(),f.getId())).ifPresent(other->{throw new BusinessException("Email chuyên viên đã tồn tại.");});
        c.setFullName(f.getFullName());c.setEmail(f.getEmail());c.setSpecialty(f.getSpecialty());c.setActive(Boolean.TRUE.equals(f.getActive()));consultants.save(c);}
    @Transactional public void deleteConsultant(int id){Consultant c=consultants.findById(id).orElseThrow(()->new BusinessException("Không tìm thấy chuyên viên."));
        if(!details.findByConsultant_Id(id).isEmpty()||consultantAccounts.existsByConsultant_Id(id)){c.setActive(false);consultants.save(c);}else{offerings.deleteByConsultant_Id(id);consultants.delete(c);}}
    @Transactional public void changeOffering(int consultantId,int packageId,boolean enabled){
        consultants.findById(consultantId).orElseThrow(()->new BusinessException("Không tìm thấy chuyên viên."));packages.findById(packageId).orElseThrow(()->new BusinessException("Không tìm thấy gói."));
        List<ConsultantPackage> matches=offerings.findByConsultant_Id(consultantId).stream().filter(o->o.getConsultationPackage().getId()==packageId).toList();
        if(enabled&&matches.isEmpty()){ConsultantPackage o=new ConsultantPackage();o.setConsultant(consultants.findById(consultantId).orElseThrow());o.setConsultationPackage(packages.findById(packageId).orElseThrow());offerings.save(o);}
        if(!enabled)offerings.deleteAll(matches);
    }
    @Transactional public void saveAccount(AccountAdminForm f){
        Account a=accounts.lockByUsername(f.getUsername()).orElse(new Account());boolean isNew=a.getUsername()==null;
        a.requireEditable();
        if ("admin".equalsIgnoreCase(f.getUsername().strip())) throw new BusinessException("Tên dành riêng cho Admin gốc.");
        if(isNew&&(!InputRules.validNewPassword(f.getPassword())))throw new BusinessException("Tài khoản mới cần mật khẩu tối thiểu 8 ký tự.");
        accounts.findByEmailIgnoreCase(f.getEmail()).filter(other->!other.getUsername().equals(f.getUsername())).ifPresent(other->{throw new BusinessException("Email đã được sử dụng.");});
        if(!Set.of("ADMIN","CONSULTANT","CUSTOMER").contains(f.getRole()))throw new BusinessException("Vai trò không hợp lệ.");
        if("CONSULTANT".equals(f.getRole())&&f.getConsultantId()==null)throw new BusinessException("Tài khoản Consultant phải liên kết chuyên viên.");
        if(!isNew) protectLastAdmin(a, f.getRole(), Boolean.TRUE.equals(f.getActive()));
        if(!isNew&&!Objects.equals(a.getEmail(),f.getEmail()))a.setEmailVerified(false);
        a.setUsername(f.getUsername());a.setFullname(f.getFullname());a.setEmail(f.getEmail());a.setRole(f.getRole());a.setActive(Boolean.TRUE.equals(f.getActive()));
        if(f.getPassword()!=null&&!f.getPassword().isBlank()){if(!InputRules.validNewPassword(f.getPassword()))throw new BusinessException("Mật khẩu mới phải từ 8 ký tự.");a.setPassword(passwordService.encode(f.getPassword()));}
        accounts.save(a);
        consultantAccounts.findById(a.getUsername()).ifPresent(consultantAccounts::delete);consultantAccounts.flush();
        if("CONSULTANT".equals(f.getRole())){
            Consultant c=consultants.findById(f.getConsultantId()).orElseThrow(()->new BusinessException("Không tìm thấy chuyên viên."));
            if(consultantAccounts.existsByConsultant_Id(c.getId()))throw new BusinessException("Chuyên viên này đã được liên kết tài khoản khác.");
            ConsultantAccount ca=new ConsultantAccount();ca.setUsername(a.getUsername());ca.setConsultant(c);consultantAccounts.save(ca);
        }
    }
    @Transactional public void removeAccount(String username,String actor){
        if(username.equals(actor))throw new BusinessException("Không thể xóa tài khoản của chính bạn.");
        Account a=accounts.lockByUsername(username).orElseThrow(()->new BusinessException("Không tìm thấy tài khoản."));
        a.requireEditable();protectLastAdmin(a, a.getRole(), false);
        if(!bookings.findByAccount_UsernameOrderByIdDesc(username).isEmpty() || resetTokens.existsByAccount_Username(username)){
            a.setActive(false);accounts.save(a);return;
        }
        consultantAccounts.findById(username).ifPresent(consultantAccounts::delete);
        consultantAccounts.flush();accounts.delete(a);
    }
    @Transactional public void disableAccount(String username,String actor){if(username.equals(actor))throw new BusinessException("Không thể khóa tài khoản của chính bạn.");Account a=accounts.lockByUsername(username).orElseThrow();a.requireEditable();protectLastAdmin(a, a.getRole(), false);a.setActive(false);accounts.save(a);}
    private void protectLastAdmin(Account a,String nextRole,boolean active){
        if("ADMIN".equals(a.getRole()) && Boolean.TRUE.equals(a.getActive()) && (!active || !"ADMIN".equals(nextRole)) && accounts.countByRoleAndActiveTrue("ADMIN")<=1)throw new BusinessException("Không thể vô hiệu hóa quản trị viên cuối cùng.");
    }
    @Transactional public void bookingStatus(Long id,String status){
        if(status==null||!Set.of("NEW","CONFIRMED","DONE","CANCELLED").contains(status))throw new BusinessException("Trạng thái không hợp lệ.");
        Booking b=bookings.lockById(id).orElseThrow(()->new BusinessException("Không tìm thấy lịch đặt."));if("CANCELLED".equals(b.getStatus())&&!"CANCELLED".equals(status))throw new BusinessException("Không thể phục hồi lịch đã hủy.");
        if(!Objects.equals(b.getStatus(),status) && !("NEW".equals(b.getStatus())&&Set.of("CONFIRMED","CANCELLED").contains(status)) && !("CONFIRMED".equals(b.getStatus())&&Set.of("DONE","CANCELLED").contains(status)))throw new BusinessException("Chuyển trạng thái không hợp lệ.");
        b.setStatus(status);bookings.save(b);
    }
    @Transactional public void markPaid(Long detailId,Long bookingId,boolean paid){
        BookingDetail d=details.findById(detailId).orElseThrow(()->new BusinessException("Không tìm thấy chi tiết lịch."));
        if(d.getBooking()==null||!Objects.equals(d.getBooking().getId(),bookingId))throw new BusinessException("Chi tiết không thuộc lịch đặt này.");
        Booking b=bookings.lockById(bookingId).orElseThrow(()->new BusinessException("Không tìm thấy lịch đặt."));
        if("CANCELLED".equals(b.getStatus())&&paid)throw new BusinessException("Không thể đánh dấu thanh toán cho lịch bị hủy.");
        d.setPaid(paid);details.save(d);
    }
    public List<Object[]> categoryReport(){return details.categoryReport();}
    public List<Object[]> topCustomers(){return details.topCustomers(PageRequest.of(0,10));}
    public List<Object[]> consultantReport(){return details.consultantReport(PageRequest.of(0,10));}
}
