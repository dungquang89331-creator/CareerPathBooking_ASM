package poly.edu.careerpath.notification;
import lombok.RequiredArgsConstructor;import org.springframework.beans.factory.annotation.*;import java.util.Optional;import org.springframework.mail.SimpleMailMessage;import org.springframework.mail.javamail.JavaMailSender;import org.springframework.stereotype.Service;
import poly.edu.careerpath.exception.BusinessException;
@Service public class EmailService {
    private final JavaMailSender sender;
    public EmailService(Optional<JavaMailSender> sender){this.sender=sender.orElse(null);}
    @Value("${app.mail.enabled:false}") private boolean enabled;
    @Value("${app.mail.from:no-reply@example.invalid}") private String from;
    @Value("${spring.mail.username:}") private String smtpUsername;
    @Value("${spring.mail.password:}") private String smtpPassword;
    public boolean isEnabled(){return enabled && sender!=null && from!=null && !from.isBlank()
        && smtpUsername!=null && !smtpUsername.isBlank() && smtpPassword!=null && !smtpPassword.isBlank();}
    public void sendRecoveryOtp(String to,String code,String purpose){
        if(!isEnabled())throw new BusinessException("SMTP chưa được cấu hình.");
        String title="VERIFY".equals(purpose)?"Xác minh email":"Khôi phục mật khẩu";
        try {
            var message=sender.createMimeMessage();
            var helper=new org.springframework.mail.javamail.MimeMessageHelper(message,false,"UTF-8");
            helper.setFrom(from);helper.setTo(to);helper.setSubject("CareerPath - "+title);
            helper.setText("<div style='font-family:Arial,sans-serif;max-width:520px;margin:auto;padding:24px;border:1px solid #cbd5e1;border-radius:12px'><h2 style='color:#147dff'>CAREERPATH BOOKING</h2><h3>"+title+"</h3><p>Xin chào, mã xác thực của bạn là:</p><p style='font-size:32px;letter-spacing:8px;font-weight:bold'>"+code+"</p><p>Mã có hiệu lực trong 5 phút. Không chia sẻ mã này với bất kỳ ai.</p><p>Nếu bạn không yêu cầu, hãy bỏ qua email này.</p><p>Trân trọng,<br>CareerPath Booking Team.</p></div>",true);
            sender.send(message);
        } catch(jakarta.mail.MessagingException e){throw new org.springframework.mail.MailPreparationException("Recovery email preparation failed",e);}
    }
    public void send(String to,String subject,String body){
        if(!isEnabled())throw new BusinessException("SMTP chưa được cấu hình.");
        SimpleMailMessage m=new SimpleMailMessage();m.setFrom(from);m.setTo(to);m.setSubject(subject);m.setText(body);sender.send(m);
    }
}
