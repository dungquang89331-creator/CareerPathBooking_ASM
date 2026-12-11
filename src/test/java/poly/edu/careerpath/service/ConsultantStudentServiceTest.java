package poly.edu.careerpath.service;

import org.junit.jupiter.api.*;
import org.springframework.context.support.StaticMessageSource;
import poly.edu.careerpath.entity.*;
import poly.edu.careerpath.repository.*;
import poly.edu.careerpath.exception.BusinessException;
import poly.edu.careerpath.util.CredentialStamp;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConsultantStudentServiceTest {
    final ConsultantAccountRepository links = mock(ConsultantAccountRepository.class);
    final BookingDetailRepository details = mock(BookingDetailRepository.class);
    final AccountRepository accounts = mock(AccountRepository.class);
    final ConsultantAccountActionRepository audit = mock(ConsultantAccountActionRepository.class);
    final StaticMessageSource messages = new StaticMessageSource();
    final ConsultantStudentService service = new ConsultantStudentService(links, details, accounts, audit, messages);
    Account actor, target;

    @BeforeEach
    void setup() {
        messages.setUseCodeAsDefaultMessage(true);
        actor = account("advisor", "CONSULTANT");
        target = account("student", "CUSTOMER");
        Consultant c = new Consultant();
        c.setId(1);
        ConsultantAccount link = new ConsultantAccount();
        link.setConsultant(c);
        when(links.findById("advisor")).thenReturn(Optional.of(link));
        when(accounts.lockByUsername("student")).thenReturn(Optional.of(target));
    }

    Account account(String username, String role) {
        Account a = new Account();
        a.setUsername(username);
        a.setRole(role);
        a.setFullname(username);
        a.setEmail(username + "@example.com");
        a.setPassword("test");
        return a;
    }

    BookingDetail row(int advisor, String status, boolean paid) {
        Consultant c = new Consultant();
        c.setId(advisor);
        Booking booking = new Booking();
        booking.setAccount(target);
        booking.setStatus(status);
        BookingDetail d = new BookingDetail();
        d.setBooking(booking);
        d.setConsultant(c);
        d.setPaid(paid);
        return d;
    }

    @Test
    @DisplayName("SVC-001")
    void scopedListNeverUsesGlobalQuery() {
        when(details.findByConsultant_IdOrderByPreferredDateAscPreferredTimeAsc(1)).thenReturn(List.of(row(1, "DONE", false)));
        assertEquals(1, service.list(actor, "", null, null).size());
        verify(details, never()).findAll();
    }

    @Test
    @DisplayName("SVC-002")
    void unauthorizedDetailDenied() {
        when(details.findByBooking_Account_Username("student")).thenReturn(List.of(row(2, "DONE", false)));
        assertThrows(BusinessException.class, () -> service.detail(actor, "student"));
    }

    @Test
    @DisplayName("SVC-003")
    void disablePreservesHistoryAndRevokesOldStamp() {
        when(details.findByBooking_Account_Username("student")).thenReturn(List.of(row(1, "CANCELLED", false)));
        String old = CredentialStamp.of(target);
        service.disable(actor, "student", "Access error");
        assertFalse(target.getActive());
        assertNotEquals(old, CredentialStamp.of(target));
        verify(audit).save(any(ConsultantAccountAction.class));
        verify(accounts, never()).delete(any(Account.class));
    }

    @Test
    @DisplayName("SVC-004")
    void multipleAdvisorsCannotDisable() {
        when(details.findByBooking_Account_Username("student")).thenReturn(List.of(row(1, "DONE", false), row(2, "CANCELLED", false)));
        assertThrows(BusinessException.class, () -> service.disable(actor, "student", "reason"));
        verifyNoInteractions(audit);
        assertTrue(target.getActive());
    }

    @Test
    @DisplayName("SVC-005")
    void paidOrActiveCannotDisable() {
        for (var row : List.of(row(1, "DONE", true), row(1, "CONFIRMED", false))) {
            when(details.findByBooking_Account_Username("student")).thenReturn(List.of(row));
            assertThrows(BusinessException.class, () -> service.disable(actor, "student", "reason"));
        }
        verifyNoInteractions(audit);
    }

    @Test
    @DisplayName("SVC-006")
    void adminCannotBeDisabledByAdvisor() {
        target.setRole("ADMIN");
        when(details.findByBooking_Account_Username("student")).thenReturn(List.of(row(1, "DONE", false)));
        assertThrows(BusinessException.class, () -> service.disable(actor, "student", "reason"));
    }
}
