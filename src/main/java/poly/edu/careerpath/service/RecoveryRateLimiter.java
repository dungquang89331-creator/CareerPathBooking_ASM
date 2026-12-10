package poly.edu.careerpath.service;
import org.springframework.stereotype.Component;import java.util.*;
@Component public class RecoveryRateLimiter {
    private final Map<String,Integer> attempts=new HashMap<>(); private long window=-1;
    public synchronized boolean allow(String ip) {
        long minute=System.currentTimeMillis()/60000;
        if(window!=minute){attempts.clear();window=minute;}
        int count=attempts.getOrDefault(ip,0);
        if(count>=12 || (count==0 && attempts.size()>=4096))return false;
        attempts.put(ip,count+1);return true;
    }
}
