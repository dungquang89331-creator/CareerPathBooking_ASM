package poly.edu.careerpath;
import org.junit.jupiter.api.Test;
import java.time.LocalTime;
import static org.junit.jupiter.api.Assertions.*;
import poly.edu.careerpath.util.SlotConflict;
class SlotConflictTest {
    @Test void overlappingShouldBeRejected(){assertTrue(SlotConflict.overlaps(LocalTime.of(9,0),LocalTime.of(10,30),LocalTime.of(9,30),LocalTime.of(10,0)));}
    @Test void consecutiveAppointmentsShouldBeAllowed(){assertFalse(SlotConflict.overlaps(LocalTime.of(9,0),LocalTime.of(10,0),LocalTime.of(10,0),LocalTime.of(11,0)));}
    @Test void invalidIntervalShouldThrow(){assertThrows(IllegalArgumentException.class,()->SlotConflict.overlaps(LocalTime.NOON,LocalTime.NOON,LocalTime.of(10,0),LocalTime.of(11,0)));}
}
