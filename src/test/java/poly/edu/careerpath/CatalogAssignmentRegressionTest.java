package poly.edu.careerpath;

import org.junit.jupiter.api.Test;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.service.*;
import poly.edu.careerpath.exception.BusinessException;
import org.springframework.mock.web.MockHttpSession;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogAssignmentRegressionTest {
    private final ConsultationPackageRepository packages=mock(ConsultationPackageRepository.class);
    private final ConsultantPackageRepository relations=mock(ConsultantPackageRepository.class);
    private final ConsultantRepository consultants=mock(ConsultantRepository.class);
    private final CatalogService catalog=new CatalogService(packages,consultants,relations,mock(ConsultationCategoryRepository.class));
    private ConsultationPackage pkg(int id,boolean active){var p=new ConsultationPackage();p.setId(id);p.setActive(active);return p;}
    private Consultant expert(int id,String name,boolean active){var c=new Consultant();c.setId(id);c.setFullName(name);c.setActive(active);return c;}
    private ConsultantPackage assignment(ConsultationPackage p,Consultant c){var a=new ConsultantPackage();a.setConsultationPackage(p);a.setConsultant(c);return a;}
    @Test void onlyAssignedActiveExpertsAndNoDuplicateIds(){
        var p=pkg(12,true);var good=expert(1,"Nguyễn Minh Anh",true);
        when(relations.findByConsultationPackage_Id(12)).thenReturn(List.of(assignment(p,good),assignment(p,expert(1,"Nguyễn Minh Anh",true)),assignment(p,expert(2,"Trần Khánh Linh",false))));
        assertEquals(List.of(1),catalog.availableConsultants(12).stream().map(Consultant::getId).toList());
        verifyNoInteractions(consultants);
    }
    @Test void inactivePackageReturnsNoExperts(){var p=pkg(12,false);when(relations.findByConsultationPackage_Id(12)).thenReturn(List.of(assignment(p,expert(1,"Nguyễn Minh Anh",true))));assertTrue(catalog.availableConsultants(12).isEmpty());}
    @Test void unassignedPackageReturnsEmpty(){when(relations.findByConsultationPackage_Id(12)).thenReturn(List.of());assertTrue(catalog.availableConsultants(12).isEmpty());}
    @Test void cannotAddUnassignedPackageToCart(){when(packages.findById(12)).thenReturn(java.util.Optional.of(pkg(12,true)));when(relations.findByConsultationPackage_Id(12)).thenReturn(List.of());var cart=new CartService(catalog,relations);var session=new MockHttpSession();assertThrows(BusinessException.class,()->cart.add(session,12));assertTrue(cart.items(session).isEmpty());}
    @Test void assignedPackageCanBeAddedToCart(){var p=pkg(12,true);when(packages.findById(12)).thenReturn(java.util.Optional.of(p));when(relations.findByConsultationPackage_Id(12)).thenReturn(List.of(assignment(p,expert(1,"Nguyễn Minh Anh",true))));var cart=new CartService(catalog,relations);var session=new MockHttpSession();cart.add(session,12);assertEquals(1,cart.items(session).size());}
}
