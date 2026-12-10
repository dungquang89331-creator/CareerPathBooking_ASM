package poly.edu.careerpath.service;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import poly.edu.careerpath.controller.AccountController;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class PasswordResetRoutesTest {
    private final PasswordResetService reset=mock(PasswordResetService.class);
    @Test void directResetPageCannotBypassOtp() throws Exception {
        var mvc=MockMvcBuilders.standaloneSetup(new AccountController(mock(AuthService.class),reset,new RecoveryRateLimiter())).build();
        mvc.perform(get("/account/reset-password").param("token","forged")).andExpect(redirectedUrl("/account/forgot-password"));
        verifyNoInteractions(reset);
    }
    @Test void directResetPostCannotBypassOtp() throws Exception {
        var mvc=MockMvcBuilders.standaloneSetup(new AccountController(mock(AuthService.class),reset,new RecoveryRateLimiter())).build();
        mvc.perform(post("/account/reset-password").param("password","NewPassword123").param("confirm","NewPassword123")).andExpect(redirectedUrl("/account/forgot-password"));
        verifyNoInteractions(reset);
    }
}
