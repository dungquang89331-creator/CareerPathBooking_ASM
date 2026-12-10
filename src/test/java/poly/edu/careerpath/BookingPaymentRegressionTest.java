package poly.edu.careerpath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.exception.BusinessException;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.service.AdminService;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class BookingPaymentRegressionTest {
    @Mock BookingRepository bookings;
    @Mock BookingDetailRepository details;
    @InjectMocks AdminService admin;
    private BookingDetail detail(String status){Booking b=new Booking();b.setId(10L);b.setStatus(status);BookingDetail d=new BookingDetail();d.setId(1L);d.setBooking(b);return d;}
    @Test void rejectsDetailFromDifferentBooking(){when(details.findById(1L)).thenReturn(Optional.of(detail("NEW")));assertThrows(BusinessException.class,()->admin.markPaid(1L,11L,true));verify(details,never()).save(any());}
    @Test void rejectsMissingDetail(){when(details.findById(1L)).thenReturn(Optional.empty());assertThrows(BusinessException.class,()->admin.markPaid(1L,10L,true));}
    @Test void rejectsPaymentForCancelledBooking(){BookingDetail d=detail("CANCELLED");when(details.findById(1L)).thenReturn(Optional.of(d));when(bookings.lockById(10L)).thenReturn(Optional.of(d.getBooking()));assertThrows(BusinessException.class,()->admin.markPaid(1L,10L,true));verify(details,never()).save(any());}
    @Test void updatesMatchingDetail(){BookingDetail d=detail("NEW");when(details.findById(1L)).thenReturn(Optional.of(d));when(bookings.lockById(10L)).thenReturn(Optional.of(d.getBooking()));admin.markPaid(1L,10L,true);assertTrue(d.getPaid());verify(details).save(d);}
    @Test void rejectsMissingBookingForStatus(){when(bookings.lockById(10L)).thenReturn(Optional.empty());assertThrows(BusinessException.class,()->admin.bookingStatus(10L,"CONFIRMED"));}
    @Test void rejectsInvalidTransition(){Booking b=detail("DONE").getBooking();when(bookings.lockById(10L)).thenReturn(Optional.of(b));assertThrows(BusinessException.class,()->admin.bookingStatus(10L,"CANCELLED"));verify(bookings,never()).save(any());}
}
