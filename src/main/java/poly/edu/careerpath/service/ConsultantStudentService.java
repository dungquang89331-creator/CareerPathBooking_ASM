package poly.edu.careerpath.service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.exception.BusinessException;
import java.time.*;
import java.util.*;
@Service @RequiredArgsConstructor
public class ConsultantStudentService {
    private final ConsultantAccountRepository links;
    private final BookingDetailRepository details;
    private final AccountRepository accounts;
    private final ConsultantAccountActionRepository audit;
    private final MessageSource messages;
    public record Student(String username,String fullname,String email,boolean active,boolean verified,int sessions,boolean canDisable,List<BookingDetail> assigned) {}
    private BusinessException denied(String key){return new BusinessException(messages.getMessage("repair."+key,null,LocaleContextHolder.getLocale()));}
    private Integer consultantId(Account actor){
        if(!"CONSULTANT".equals(actor.getRole()) || !Boolean.TRUE.equals(actor.getActive()))throw denied("student.denied");
        return links.findById(actor.getUsername()).map(l->l.getConsultant().getId()).orElseThrow(()->denied("student.denied"));
    }
    private boolean customer(Account a){return "CUSTOMER".equals(a.getRole())&&!a.isRootAdmin();}
    private boolean assignedTo(BookingDetail d,Integer cid){return Objects.equals(d.getConsultant().getId(),cid);}
    // Scope is based on real assignments. Never expose another advisor's sessions to the view.
    private boolean mayDisable(Account a,List<BookingDetail> all,Integer cid){
        return customer(a)&&Boolean.TRUE.equals(a.getActive())&&!all.isEmpty()&&all.stream().allMatch(d->assignedTo(d,cid))
            &&all.stream().noneMatch(d->Boolean.TRUE.equals(d.getPaid())||Set.of("NEW","CONFIRMED").contains(d.getBooking().getStatus()));
    }
    private Student summary(Account a,List<BookingDetail> assigned,boolean canDisable){return new Student(a.getUsername(),a.getFullname(),a.getEmail(),Boolean.TRUE.equals(a.getActive()),Boolean.TRUE.equals(a.getEmailVerified()),assigned.size(),canDisable,List.copyOf(assigned));}
    @Transactional(readOnly=true) public List<Student> list(Account actor,String keyword,Integer packageId,String status){
        Integer cid=consultantId(actor);String q=keyword==null?"":keyword.strip().toLowerCase(Locale.ROOT);
        Map<String,List<BookingDetail>> grouped=new LinkedHashMap<>();
        for(BookingDetail d:details.findByConsultant_IdOrderByPreferredDateAscPreferredTimeAsc(cid)){
            Account a=d.getBooking().getAccount();if(!customer(a))continue;
            if(!(a.getUsername()+" "+a.getFullname()+" "+a.getEmail()).toLowerCase(Locale.ROOT).contains(q))continue;
            if(packageId!=null&&!packageId.equals(d.getConsultationPackage().getId()))continue;
            if(status!=null&&!status.isBlank()&&!status.equals(d.getBooking().getStatus()))continue;
            grouped.computeIfAbsent(a.getUsername(),k->new ArrayList<>()).add(d);
        }
        return grouped.values().stream().map(ds->summary(ds.get(0).getBooking().getAccount(),ds,false)).toList();
    }
    @Transactional(readOnly=true) public Student detail(Account actor,String username){
        Integer cid=consultantId(actor);
        List<BookingDetail> all=details.findByBooking_Account_Username(username);
        List<BookingDetail> scoped=all.stream().filter(d->assignedTo(d,cid)).toList();
        if(scoped.isEmpty())throw denied("student.denied");
        Account a=scoped.get(0).getBooking().getAccount();if(!customer(a))throw denied("student.denied");
        return summary(a,scoped,mayDisable(a,all,cid));
    }
    @Transactional public void disable(Account actor,String username,String reason){
        Integer cid=consultantId(actor);
        if(reason==null||reason.isBlank()||reason.strip().length()>500)throw denied("student.reason.invalid");
        // Checkout locks the same account row, preventing new bookings during account change.
        Account target=accounts.lockByUsername(username).orElseThrow(()->denied("student.denied"));
        List<BookingDetail> all=details.findByBooking_Account_Username(target.getUsername());
        if(!mayDisable(target,all,cid))throw denied("student.blocked");
        target.setActive(false);target.setSessionVersion(target.getSessionVersion()+1);accounts.save(target);
        ConsultantAccountAction action=new ConsultantAccountAction();action.setActor(actor.getUsername());action.setTargetUsername(target.getUsername());action.setReason(reason.strip());action.setActionTime(LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")));action.setBeforeActive(true);action.setAfterActive(false);action.setOutcome("SUCCESS");audit.save(action);
    }
}
