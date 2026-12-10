package poly.edu.careerpath;
import org.junit.jupiter.api.Test;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.repository.ConsultantPackageRepository;
import poly.edu.careerpath.service.*;
import poly.edu.careerpath.exception.BusinessException;
import java.time.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class CartBookingTimeRegressionTest {
    private final CatalogService catalog=mock(CatalogService.class);
    private final ConsultantPackageRepository relations=mock(ConsultantPackageRepository.class);
    private final CartService cart=new CartService(catalog,relations);
    private final LocalDate future=LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(2);
    private void setup(int duration){ConsultationPackage p=new ConsultationPackage();p.setDuration(duration);Consultant c=new Consultant();c.setId(2);when(catalog.get(1)).thenReturn(p);when(relations.existsByConsultant_IdAndConsultationPackage_Id(2,1)).thenReturn(true);when(catalog.availableConsultants(1)).thenReturn(List.of(c));}
    @Test void endExactlyAtClosingTime(){setup(150);assertDoesNotThrow(()->cart.validate(1,2,future,"16:30"));}
    @Test void endAfterClosingTime(){setup(151);assertThrows(BusinessException.class,()->cart.validate(1,2,future,"16:30"));}
    @Test void rejectMissingPackageId(){assertThrows(BusinessException.class,()->cart.validate(null,2,future,"09:00"));}
    @Test void rejectPastDate(){assertThrows(BusinessException.class,()->cart.validate(1,2,future.minusDays(3),"09:00"));}
    @Test void rejectInvalidDuration(){setup(0);assertThrows(BusinessException.class,()->cart.validate(1,2,future,"09:00"));}
}
