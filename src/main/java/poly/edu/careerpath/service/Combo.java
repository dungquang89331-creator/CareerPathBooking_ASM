package poly.edu.careerpath.service;

import java.math.*;
import java.time.*;

public record Combo(int percent, boolean flash, long boundary) {
    public static Combo now() { return at(ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"))); }
    public static Combo at(ZonedDateTime time) {
        var start=time.toLocalDate().atTime(19,0).atZone(time.getZone());
        var end=start.plusHours(3);
        boolean active=!time.isBefore(start) && time.isBefore(end);
        var next=active ? end : time.isBefore(start) ? start : start.plusDays(1);
        return new Combo(active ? 20 : 10,active,next.toInstant().toEpochMilli());
    }
    public BigDecimal price(double original) {
        return BigDecimal.valueOf(original).multiply(BigDecimal.valueOf(100-percent,2))
                .setScale(0,RoundingMode.HALF_UP);
    }
}
