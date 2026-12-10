package poly.edu.careerpath.util;
import java.time.LocalTime;
/** End-exclusive overlap: 09:00-10:00 and 10:00-11:00 do not overlap. */
public final class SlotConflict {
    private SlotConflict() {}
    public static boolean overlaps(LocalTime a,LocalTime b,LocalTime c,LocalTime d){
        if(a==null||b==null||c==null||d==null||!a.isBefore(b)||!c.isBefore(d))
            throw new IllegalArgumentException("Khoảng thời gian không hợp lệ.");
        return a.isBefore(d)&&c.isBefore(b);
    }
}
