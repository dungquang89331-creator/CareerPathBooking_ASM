package poly.edu.careerpath.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import jakarta.annotation.PostConstruct;
import java.nio.file.Path;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.scheduling.annotation.Scheduled;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.notification.EmailService;
import poly.edu.careerpath.exception.BusinessException;
import poly.edu.careerpath.util.*;
import java.time.*;import java.util.*;import java.security.SecureRandom;import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;import javax.crypto.spec.SecretKeySpec;

@Service @RequiredArgsConstructor public class PasswordResetService {
    public static final String RESET="RESET", VERIFY="VERIFY";
    public static final String INVALID="Mã xác thực không hợp lệ hoặc đã hết hạn.";
    private final AccountRepository accounts;
    private final PasswordResetRequestRepository requests;
    private final AccountPasswordService passwordService;
    private final EmailService email;
    private final RecoveryMailQueue mailQueue;
    private final SecureRandom random=new SecureRandom();
    @Value("${app.recovery.otp-key:}") private String otpKey;

    @Autowired private Environment environment;
    @Value("${app.recovery.local-key-file}") private String localKeyFile;

    @PostConstruct void initializeOtpKey() {
        if (otpKey != null && !otpKey.isBlank()) return;
        var profiles = Arrays.asList(environment.getActiveProfiles());
        if (!profiles.contains("local-demo") || profiles.contains("prod")) return;
        try { otpKey = LocalOtpSecret.loadOrCreate(Path.of(localKeyFile)); }
        catch (java.io.IOException | RuntimeException ex) {
            org.slf4j.LoggerFactory.getLogger(getClass()).warn("Local OTP key unavailable ({}); check user-home permissions", ex.getClass().getSimpleName());
        }
    }

    public boolean available(){return email.isEnabled() && otpKey!=null && otpKey.getBytes(StandardCharsets.UTF_8).length>=32;}
    private LocalDateTime now(){return LocalDateTime.now(Clock.systemUTC());}
    private BusinessException invalid(){return new BusinessException(INVALID);}
    private String mac(String id,String code){
        try {Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(otpKey.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return HexFormat.of().formatHex(m.doFinal((id+":"+code).getBytes(StandardCharsets.UTF_8)));}
        catch(java.security.GeneralSecurityException ex){throw new IllegalStateException(ex);}
    }
    private String randomToken(){byte[] bytes=new byte[32];random.nextBytes(bytes);return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
    private boolean eligible(Account a,String purpose,String actor){return a!=null && Boolean.TRUE.equals(a.getActive()) && (RESET.equals(purpose) ? Boolean.TRUE.equals(a.getEmailVerified()) : VERIFY.equals(purpose)&&a.getUsername().equals(actor));}
    // Random challenge ID is also returned for unknown/ineligible accounts; never reveal existence.
    @Transactional public String request(String address,String purpose,String actor){
        if(!available())throw new BusinessException("Dịch vụ email chưa sẵn sàng. Vui lòng thử lại sau.");
        address=InputRules.email(address);
        if(address==null||address.length()>100||!address.matches(InputRules.EMAIL))throw new BusinessException("Email không hợp lệ.");
        String id=UUID.randomUUID().toString(); LocalDateTime now=now();
        Account a=accounts.lockByEmail(address).orElse(null);
        if(!eligible(a,purpose,actor))return id;
        Optional<PasswordResetRequest> last=requests.findTopByAccount_UsernameOrderByCreatedAtDesc(a.getUsername());
        if(last.isPresent()&&last.get().getCreatedAt().plusSeconds(60).isAfter(now))return last.get().getPurpose().equals(purpose)&&last.get().getUsedAt()==null&&CredentialStamp.equal(last.get().getCredentialStamp(),CredentialStamp.of(a))?last.get().getId():id;
        if(requests.countByAccount_UsernameAndCreatedAtAfter(a.getUsername(),now.minusHours(1))>=5)return id;
        invalidate(a,now);
        String code=String.format(Locale.ROOT,"%06d",random.nextInt(1000000));
        PasswordResetRequest r=new PasswordResetRequest();r.setId(id);r.setAccount(a);r.setPurpose(purpose);r.setOtpHash(mac(id,code));r.setCredentialStamp(CredentialStamp.of(a));r.setCreatedAt(now);r.setExpiresAt(now.plusMinutes(5));requests.save(r);
        String recipient=a.getEmail();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){mailQueue.submit(recipient,code,purpose);}});
        return id;
    }
    private void invalidate(Account a,LocalDateTime time){for(PasswordResetRequest r:requests.findByAccount_UsernameAndUsedAtIsNull(a.getUsername()))r.setUsedAt(time);}
    private PasswordResetRequest get(String address,String id,String purpose,String actor){
        if(address==null||id==null)throw invalid();
        Account a=accounts.lockByEmail(address).orElse(null);if(!eligible(a,purpose,actor))throw invalid();
        PasswordResetRequest r=requests.findById(id).orElseThrow(this::invalid);
        if(!a.getUsername().equals(r.getAccount().getUsername())||!purpose.equals(r.getPurpose())||r.getUsedAt()!=null||!CredentialStamp.equal(r.getCredentialStamp(),CredentialStamp.of(a)))throw invalid();
        return r;
    }
    // Failed-attempt increments must commit even when the user receives a validation error.
    @Transactional(noRollbackFor=BusinessException.class) public String verify(String address,String id,String code,String purpose,String actor){
        if(!available())throw invalid();
        PasswordResetRequest r=get(address,id,purpose,actor);LocalDateTime now=now();
        if(r.getVerifiedAt()!=null||r.getFailedAttempts()>=5||!r.getExpiresAt().isAfter(now))throw invalid();
        if(code==null||!code.matches("[0-9]{6}")||!CredentialStamp.equal(r.getOtpHash(),mac(id,code))){r.setFailedAttempts(r.getFailedAttempts()+1);if(r.getFailedAttempts()>=5)r.setUsedAt(now);throw invalid();}
        r.setVerifiedAt(now);
        if(VERIFY.equals(purpose)){r.getAccount().setEmailVerified(true);invalidate(r.getAccount(),now);return null;}
        String token=randomToken();r.setResetTokenHash(CredentialStamp.digest(token));r.setResetTokenExpiresAt(now.plusMinutes(5));return token;
    }
    @Transactional public void reset(String address,String id,String token,String password,String confirm){
        if(!InputRules.validNewPassword(password)||!password.equals(confirm))throw new BusinessException("Mật khẩu cần ít nhất 8 ký tự, tối đa 72 byte UTF-8 và xác nhận phải trùng.");
        PasswordResetRequest r=get(address,id,RESET,null);LocalDateTime now=now();
        if(token==null||r.getVerifiedAt()==null||r.getResetTokenExpiresAt()==null||!r.getResetTokenExpiresAt().isAfter(now)||!CredentialStamp.equal(r.getResetTokenHash(),CredentialStamp.digest(token)))throw invalid();
        Account a=r.getAccount();if(passwordService.matches(password,a.getPassword()))throw new BusinessException("Vui lòng chọn mật khẩu khác mật khẩu hiện tại.");
        a.setPassword(passwordService.encode(password));invalidate(a,now);
        String recipient=a.getEmail();TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){@Override public void afterCommit(){mailQueue.passwordChanged(recipient);}});
    }
    @Scheduled(cron="0 15 3 * * *",zone="UTC") @Transactional public void cleanup(){requests.deleteByCreatedAtBefore(now().minusDays(2));}
}
