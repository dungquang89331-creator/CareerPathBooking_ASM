package poly.edu.careerpath.service;

import java.time.ZonedDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import poly.edu.careerpath.dto.AccountAdminForm;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.exception.BusinessException;
import poly.edu.careerpath.repository.AccountRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PortalUpgradeTest {
    @Test void otherAdminCannotModifyRoot() {
        var accounts=mock(AccountRepository.class);
        var admin=new AdminService(null,null,null,null,null,accounts,null,null,null,null);
        var root=new Account();
        root.setUsername("admin");
        root.setRole("ADMIN");
        when(accounts.lockByUsername("admin")).thenReturn(Optional.of(root));
        var form=new AccountAdminForm();
        form.setUsername("admin");
        assertThrows(BusinessException.class,()->admin.saveAccount(form));
        assertThrows(BusinessException.class,()->admin.disableAccount("admin","staff"));
        assertThrows(BusinessException.class,()->admin.removeAccount("admin","staff"));
        verify(accounts,never()).delete(any(Account.class));
        verify(accounts,never()).save(any(Account.class));
        assertTrue(root.getActive());
    }
    @Test void saleStartsAt19AndEndsAt22() {
        var start=ZonedDateTime.parse("2026-12-08T19:00:00+07:00");
        assertEquals(10,Combo.at(start.minusSeconds(1)).percent());
        assertEquals(20,Combo.at(start).percent());
        assertEquals(20,Combo.at(start.plusHours(3).minusSeconds(1)).percent());
        assertEquals(10,Combo.at(start.plusHours(3)).percent());
    }
    @Test void freeBenefitOverridesComboAndChangesQuote() {
        var catalog=mock(CatalogService.class);
        var cart=new CartService(catalog,null);
        var session=new MockHttpSession();
        var pkg=new ConsultationPackage();
        pkg.setId(1);pkg.setPrice(100000d);pkg.setDuration(60);
        when(catalog.availablePackage(1)).thenReturn(Optional.of(pkg));
        when(catalog.availableConsultants(1)).thenReturn(List.of(new Consultant()));
        cart.add(session,1);
        assertEquals(100000,cart.total(cart.views(cart.items(session),"ADMIN")).intValueExact());
        assertEquals(0,cart.total(cart.views(cart.items(session),"CONSULTANT")).signum());
        assertThrows(BusinessException.class,()->cart.add(session,1));
        assertThrows(BusinessException.class,()->cart.add(session,1,2));
        assertEquals(1,cart.items(session).size());
        cart.clear(session);
        cart.add(session,1,2);
        assertThrows(BusinessException.class,()->cart.add(session,1));
        assertThrows(BusinessException.class,()->cart.add(session,1,2));
        var lines=cart.items(session);
        assertEquals(2,lines.stream().map(x->x.getLineId()).distinct().count());
        var paid=cart.views(lines,"CUSTOMER");
        var free=cart.views(lines,"CONSULTANT");
        assertEquals(0,cart.total(free).signum());
        CartService.applyCombo(paid,new Combo(20,true,0));
        assertEquals(160000,cart.total(paid).intValueExact());
        assertNotEquals(cart.quote(paid),cart.quote(free));
        cart.remove(session,lines.get(1).getLineId());
        assertEquals(100000,cart.total(cart.views(cart.items(session),"CUSTOMER")).intValueExact());
    }
    @Test void unavailableConsultantLeavesCartEmpty() {
        var cart=new CartService(mock(CatalogService.class),null);
        var session=new MockHttpSession();
        assertThrows(BusinessException.class,()->cart.add(session,1,2));
        assertTrue(cart.items(session).isEmpty());
    }
}
