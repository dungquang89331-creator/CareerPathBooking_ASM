package poly.edu.careerpath.notification;
import lombok.RequiredArgsConstructor;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import org.springframework.scheduling.annotation.Scheduled;
import poly.edu.careerpath.entity.*;import poly.edu.careerpath.repository.*;import java.time.*;import java.util.*;
@Service @RequiredArgsConstructor public class NotificationService {
    private final NotificationOutboxRepository outbox;private final BookingRepository bookings;private final BookingDetailRepository details;private final BookingContactRepository contacts;
    private final EmailService email;private final ZaloService zalo;
    @org.springframework.beans.factory.annotation.Value("${app.reminder.enabled:true}") private boolean remindersEnabled;
    public void enqueue(Booking booking,String emailAddress,String phone,String event){
        create(booking,"EMAIL",emailAddress,event);create(booking,"ZALO",phone,event);
    }
    private void create(Booking b,String channel,String destination,String event){
        if(destination==null||destination.isBlank()||outbox.existsByBooking_IdAndChannelAndEventType(b.getId(),channel,event))return;
        NotificationOutbox item=new NotificationOutbox();item.setBooking(b);item.setChannel(channel);item.setDestination(destination);item.setEventType(event);item.setStatus("PENDING");item.setAttempts(0);item.setCreatedAt(LocalDateTime.now());outbox.save(item);
    }
    @Scheduled(fixedDelay=60000,initialDelay=12000)
    @Transactional public void dispatch(){
        for(NotificationOutbox n:outbox.findTop20ByStatusOrderByCreatedAtAsc("PENDING")){
            if("EMAIL".equals(n.getChannel())&&!email.isEnabled()||"ZALO".equals(n.getChannel())&&!zalo.isEnabledFor(n.getEventType())){
                n.setStatus("SKIPPED");n.setLastError("Provider chưa được cấu hình.");outbox.save(n);continue;
            }
            try{
                Booking b=n.getBooking();BookingContact c=contacts.findById(b.getId()).orElse(null);
                String name=c==null?b.getAccount().getFullname():c.getFullName();
                String summary=details.findByBooking_Id(b.getId()).stream().map(d->d.getConsultationPackage().getName()+" - "+d.getPreferredDate()+" "+d.getPreferredTime()).reduce("",(x,y)->x+y+"\n");
                String subject=switch(n.getEventType()){case "CANCELLED"->"CareerPath - Lịch đã hủy #";case "REMINDER"->"CareerPath - Nhắc lịch #";default->"CareerPath - Đặt lịch thành công #";};
                if("EMAIL".equals(n.getChannel()))email.send(n.getDestination(),subject+b.getId(),"Xin chào "+name+",\nMã đặt lịch: #"+b.getId()+"\n"+summary+"\nTrạng thái: "+b.getStatus()+"\nCareerPath Booking Portal");
                else zalo.sendBooking(n.getDestination(),name,b.getId(),summary.length()>60?summary.substring(0,60):summary,n.getEventType());
                n.setStatus("SENT");n.setSentAt(LocalDateTime.now());n.setLastError(null);
            }catch(Exception ex){n.setAttempts(n.getAttempts()+1);n.setLastError(ex instanceof org.springframework.web.client.RestClientResponseException response
                    ? "HTTP " + response.getStatusCode().value() : ex.getClass().getSimpleName());if(n.getAttempts()>=3)n.setStatus("FAILED");}
            outbox.save(n);
        }
    }
    @Scheduled(cron="0 0 18 * * *",zone="Asia/Ho_Chi_Minh")
    @Transactional public void remindTomorrow(){
        if(!remindersEnabled)return;
        LocalDate tomorrow=LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1);
        Set<Long> processed=new HashSet<>();
        for(BookingDetail d:details.comingOn(tomorrow)){
            Booking b=d.getBooking();if(processed.add(b.getId()))contacts.findById(b.getId()).ifPresent(c->enqueue(b,c.getEmail(),c.getPhone(),"REMINDER"));
        }
    }
}
