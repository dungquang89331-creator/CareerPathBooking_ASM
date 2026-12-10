package poly.edu.careerpath.service;
import jakarta.annotation.PreDestroy;import org.springframework.stereotype.Component;import poly.edu.careerpath.notification.EmailService;
import java.util.concurrent.*;
@Component public class RecoveryMailQueue {
    private final EmailService email;
    private final ThreadPoolExecutor executor=new ThreadPoolExecutor(1,2,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(64));
    public RecoveryMailQueue(EmailService email){this.email=email;}
    public void submit(String recipient,String code,String purpose){enqueue(()->email.sendRecoveryOtp(recipient,code,purpose));}
    public void passwordChanged(String recipient){enqueue(()->email.send(recipient,"CareerPath - Mật khẩu đã thay đổi","Mật khẩu tài khoản của bạn vừa được thay đổi. Nếu không phải bạn, hãy liên hệ quản trị viên."));}
    private void enqueue(Runnable task){try{executor.execute(()->{try{task.run();}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Recovery email delivery failed ({})",e.getClass().getSimpleName());}});}catch(RejectedExecutionException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Recovery email queue full; delivery not scheduled");}}
    @PreDestroy public void close(){executor.shutdownNow();}
}
