package poly.edu.careerpath.asm;

import org.junit.jupiter.api.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import poly.edu.careerpath.controller.AuthController;
import poly.edu.careerpath.controller.admin.CategoryAdminController;
import poly.edu.careerpath.dto.*;
import poly.edu.careerpath.entity.ConsultationCategory;
import poly.edu.careerpath.exception.BusinessException;
import poly.edu.careerpath.repository.ConsultationCategoryRepository;
import poly.edu.careerpath.service.*;

import java.util.*;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AsmControllerTest {
    private CartService cart;
    private AuthService auth;
    private LoginRateLimiter limiter;
    private AdminService admin;
    private ConsultationCategoryRepository categories;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        cart = mock(CartService.class);
        auth = mock(AuthService.class);
        limiter = mock(LoginRateLimiter.class);
        admin = mock(AdminService.class);
        categories = mock(ConsultationCategoryRepository.class);
        when(limiter.allow(anyString())).thenReturn(true);
        mvc = MockMvcBuilders.standaloneSetup(new AuthController(auth, limiter), new CategoryAdminController(categories, admin)).build();
    }

    @Test
    @DisplayName("MVC-001")
    void signupGet() throws Exception {
        mvc.perform(get("/account/sign-up")).andExpect(status().isOk()).andExpect(view().name("auth/signup")).andExpect(model().attributeExists("form"));
    }

    @Test
    @DisplayName("MVC-002")
    void signupInvalid() throws Exception {
        mvc.perform(post("/account/sign-up").param("username", "ab").param("fullname", "Name").param("email", "bad").param("password", "short").param("confirmPassword", "short"))
                .andExpect(view().name("auth/signup")).andExpect(model().attributeHasFieldErrors("form", "username", "email", "password"));
        verifyNoInteractions(auth);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder signup() {
        return post("/account/sign-up").param("username", "qa_user").param("fullname", "Sinh Vien").param("email", "qa@example.test").param("password", "QApass123").param("confirmPassword", "QApass123");
    }

    @Test
    @DisplayName("MVC-003")
    void signupValid() throws Exception {
        mvc.perform(signup()).andExpect(redirectedUrl("/auth/login")).andExpect(flash().attributeExists("success"));
        verify(auth).register(any(RegisterForm.class));
    }

    @Test
    @DisplayName("MVC-004")
    void duplicate() throws Exception {
        doThrow(new BusinessException("duplicate")).when(auth).register(any(RegisterForm.class));
        mvc.perform(signup()).andExpect(view().name("auth/signup")).andExpect(model().attribute("error", "duplicate"));
    }

    @Test
    @DisplayName("MVC-005")
    void loginBlank() throws Exception {
        mvc.perform(post("/auth/login").param("username", "").param("password", "123456")).andExpect(view().name("auth/login")).andExpect(model().attributeHasFieldErrors("form", "username"));
        verifyNoInteractions(auth);
    }

    @Test
    @DisplayName("MVC-006")
    void loginRateLimited() throws Exception {
        when(limiter.allow(anyString())).thenReturn(false);
        mvc.perform(post("/auth/login").param("username", "student").param("password", "123456")).andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "60"));
        verifyNoInteractions(auth);
    }

    @Test
    @DisplayName("MVC-007")
    void categoryList() throws Exception {
        var category = new ConsultationCategory();
        category.setId("QA");
        category.setName("QA Name");
        when(categories.findAllByOrderByNameAsc()).thenReturn(List.of(category));
        mvc.perform(get("/admin/category/index")).andExpect(view().name("admin/categories")).andExpect(model().attribute("categories", List.of(category)));
    }

    @Test
    @DisplayName("MVC-008")
    void categorySaveInvalid() throws Exception {
        mvc.perform(post("/admin/category/save").param("id", "QA").param("name", "")).andExpect(view().name("admin/category-form")).andExpect(model().attributeHasFieldErrors("form", "name"));
        verifyNoInteractions(admin);
    }

    @Test
    @DisplayName("MVC-009")
    void categorySaveValid() throws Exception {
        mvc.perform(post("/admin/category/save").param("id", "QA").param("name", "QA Name")).andExpect(redirectedUrl("/admin/category/index")).andExpect(flash().attributeExists("success"));
        verify(admin).saveCategory(any(CategoryForm.class));
    }

    @Test
    @DisplayName("MVC-010")
    void categoryDeleteBlocked() throws Exception {
        doThrow(new BusinessException("linked")).when(admin).deleteCategory("ACADEMIC");
        mvc.perform(post("/admin/category/delete/ACADEMIC")).andExpect(redirectedUrl("/admin/category/index")).andExpect(flash().attribute("error", "linked"));
    }

    @Test
    @DisplayName("MVC-011")
    void categoryDelete() throws Exception {
        mvc.perform(post("/admin/category/delete/QA")).andExpect(redirectedUrl("/admin/category/index")).andExpect(flash().attributeExists("success"));
        verify(admin).deleteCategory("QA");
    }

    @Test
    @DisplayName("MVC-012")
    void categoryEdit() throws Exception {
        var c = new ConsultationCategory();
        c.setId("QA");
        c.setName("QA Name");
        when(categories.findById("QA")).thenReturn(Optional.of(c));
        mvc.perform(get("/admin/category/edit/QA")).andExpect(view().name("admin/category-form")).andExpect(model().attribute("editing", true)).andExpect(model().attributeExists("form"));
    }
}
