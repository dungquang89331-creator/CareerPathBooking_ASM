package poly.edu.careerpath.notification;
import org.springframework.stereotype.Service;import org.springframework.beans.factory.annotation.Value;import org.springframework.web.client.RestClient;
import java.util.*;
@Service public class ZaloService {
    @Value("${app.zalo.enabled:false}") private boolean enabled;
    @Value("${app.zalo.access-token:}") private String token;
    @Value("${app.zalo.template-id:}") private String templateId;
    @Value("${app.zalo.template-reminder-id:}") private String reminderId;
    @Value("${app.zalo.template-cancelled-id:}") private String cancelledId;
    @Value("${app.zalo.api-url:https://business.openapi.zalo.me/message/template}") private String url;
    private final RestClient http = RestClient.builder().requestFactory(requestFactory()).build();

    private static org.springframework.http.client.SimpleClientHttpRequestFactory requestFactory() {
        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(4000);
        factory.setReadTimeout(8000);
        return factory;
    }
    public boolean isEnabled(){return enabled&&!token.isBlank()&&!templateId.isBlank();}
    public boolean isEnabledFor(String event){return enabled&&!token.isBlank()&&!templateFor(event).isBlank();}
    private String templateFor(String event){return switch(event){case "CANCELLED"->cancelledId;case "REMINDER"->reminderId;default->templateId;};}
    public void sendBooking(String phone,String name,Long bookingId,String date,String event){
        if(!isEnabledFor(event))throw new IllegalStateException("Chưa cấu hình mẫu Zalo đã duyệt cho sự kiện: "+event);
        // Parameter keys must match the approved Zalo template for the connected OA.
        Map<String,Object> data=new LinkedHashMap<>();data.put("customer_name",name);data.put("booking_id",String.valueOf(bookingId));data.put("booking_date",date);
        Map<String,Object> payload=Map.of("phone",phone,"template_id",templateFor(event),"template_data",data);
        @SuppressWarnings("unchecked") Map<String,Object> response=http.post().uri(url).header("access_token",token).body(payload).retrieve().body(Map.class);
        if(response==null||!"0".equals(String.valueOf(response.get("error"))))throw new IllegalStateException("Zalo API từ chối yêu cầu.");
    }
}
