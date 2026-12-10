package poly.edu.careerpath;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import poly.edu.careerpath.dto.LoginForm;
import poly.edu.careerpath.entity.Account;
import poly.edu.careerpath.repository.AccountRepository;
import poly.edu.careerpath.service.AuthService;
import poly.edu.careerpath.service.AccountPasswordService;
import poly.edu.careerpath.exception.BusinessException;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class AuthServiceRegressionTest {
    private final AccountRepository repo=mock(AccountRepository.class);
    private final AccountPasswordService passwords=mock(AccountPasswordService.class);
    private final AuthService auth=new AuthService(repo,passwords);
    private Account account(boolean active){Account a=new Account();a.setUsername("student");a.setEmail("student@example.com");a.setPassword("stored");a.setRole("CUSTOMER");a.setActive(active);return a;}
    private LoginForm form(String identifier,String password){LoginForm f=new LoginForm();f.setUsername(identifier);f.setPassword(password);return f;}
    @Test void usernameLogin(){when(repo.findById("student")).thenReturn(Optional.of(account(true)));when(passwords.matches("correct","stored")).thenReturn(true);MockHttpServletRequest request=new MockHttpServletRequest();auth.login(form(" student ","correct"),request);assertEquals("student",request.getSession().getAttribute("CURRENT_USER"));assertEquals("CUSTOMER",request.getSession().getAttribute("CURRENT_ROLE"));}
    @Test void emailLogin(){when(repo.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(account(true)));when(passwords.matches("correct","stored")).thenReturn(true);MockHttpServletRequest request=new MockHttpServletRequest();auth.login(form("student@example.com","correct"),request);assertEquals("student",request.getSession().getAttribute("CURRENT_USER"));}
    @Test void wrongPassword(){when(repo.findById("student")).thenReturn(Optional.of(account(true)));MockHttpServletRequest request=new MockHttpServletRequest();assertThrows(BusinessException.class,()->auth.login(form("student","bad"),request));assertNull(request.getSession(false));}
    @Test void lockedAccount(){when(repo.findById("student")).thenReturn(Optional.of(account(false)));MockHttpServletRequest request=new MockHttpServletRequest();assertThrows(BusinessException.class,()->auth.login(form("student","correct"),request));assertNull(request.getSession(false));verifyNoInteractions(passwords);}
    @Test void unknownAccount(){when(repo.findById("unknown")).thenReturn(Optional.empty());assertThrows(BusinessException.class,()->auth.login(form("unknown","correct"),new MockHttpServletRequest()));}
    @Test void passwordResetRevokesOldSession(){Account a=account(true);when(repo.findById("student")).thenReturn(Optional.of(a));when(passwords.matches("correct","stored")).thenReturn(true);MockHttpServletRequest request=new MockHttpServletRequest();auth.login(form("student","correct"),request);assertNotNull(auth.current(request.getSession()));a.setPassword("newHash");assertNull(auth.current(request.getSession()));}
}
