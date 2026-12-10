package poly.edu.careerpath;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

// Run ONLY on an explicitly prepared local test SQL Server database.
@EnabledIfEnvironmentVariable(named="RUN_SQL_INTEGRATION_TEST", matches="true")
@SpringBootTest(classes=CareerPathApplication.class, properties={"gemini.api.key=", "app.reminder.enabled=false"})
@AutoConfigureMockMvc
class DemoLoginSqlIntegrationTest {
    @Autowired MockMvc mvc;

    private MockHttpSession guest() throws Exception {
        return (MockHttpSession) mvc.perform(get("/auth/login").servletPath("/auth/login"))
            .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }
    private MockHttpSession login(String identifier, String username, String role, String target) throws Exception {
        MockHttpSession session=guest();
        var result=mvc.perform(post("/auth/login").servletPath("/auth/login").session(session)
            .param("_csrf", (String)session.getAttribute("csrfToken"))
            .param("username", identifier).param("password", "123456"))
            .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl(target))
            .andExpect(request().sessionAttribute("CURRENT_USER",username))
            .andExpect(request().sessionAttribute("CURRENT_ROLE",role)).andReturn();
        return (MockHttpSession)result.getRequest().getSession(false);
    }
    @Test void adminLogin() throws Exception { login("admin","admin","ADMIN","/admin/dashboard"); }
    @Test void studentLoginAndRoleRestriction() throws Exception {
        var session=login("student","student","CUSTOMER","/home/index");
        mvc.perform(get("/admin/dashboard").servletPath("/admin/dashboard").session(session))
            .andExpect(redirectedUrl("/auth/access-denied"));
    }
    @Test void consultantLogin() throws Exception { login("consultant","consultant","CONSULTANT","/consultant/schedule"); }
    @Test void emailLogin() throws Exception { login("admin@careerpath.demo","admin","ADMIN","/admin/dashboard"); }
    @Test void wrongPasswordDoesNotAuthenticate() throws Exception {
        var session=guest();
        mvc.perform(post("/auth/login").servletPath("/auth/login").session(session).param("_csrf",(String)session.getAttribute("csrfToken"))
            .param("username","admin").param("password","wrong"))
            .andExpect(status().isOk()).andExpect(view().name("auth/login")).andExpect(model().attributeExists("error"));
        assertNull(session.getAttribute("CURRENT_USER"));
    }
    @Test void blankPasswordRejected() throws Exception {
        var session=guest();
        mvc.perform(post("/auth/login").servletPath("/auth/login").session(session).param("_csrf",(String)session.getAttribute("csrfToken"))
            .param("username","admin").param("password",""))
            .andExpect(view().name("auth/login")).andExpect(model().attributeHasFieldErrors("form","password"));
        assertNull(session.getAttribute("CURRENT_USER"));
    }
}
