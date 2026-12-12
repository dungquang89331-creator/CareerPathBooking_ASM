package poly.edu.careerpath.ui.tests;

import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import poly.edu.careerpath.ui.base.BaseTest;
import poly.edu.careerpath.ui.listeners.UiResultListener;
import poly.edu.careerpath.ui.pages.CategoryPage;
import poly.edu.careerpath.ui.pages.LoginPage;
import static org.testng.Assert.*;

@Listeners(UiResultListener.class)
public class CategoryCRUDTest extends BaseTest {
    private CategoryPage admin() {
        LoginPage login = new LoginPage(driver, base);
        login.login(user("admin"), password("admin"), false);
        login.awaitPath("/admin/dashboard");
        CategoryPage page = new CategoryPage(driver, base);
        page.list();
        return page;
    }

    @Test(groups = {"crud"}, description = "UI-012: Create Read Update Delete ")
    public void categoryLifecycle() {
        allowWrites();
        CategoryPage page = admin();
        String id = unique();
        assertFalse(page.exists(id), "Test category ID must be unique");
        System.out.println("[UI-012] Test category: " + id);
        Throwable originalFailure = null;
        try {
            // CREATE and READ
            page.create(id, "QA " + id, false);
            page.awaitPath("/admin/category/index");
            assertFalse(page.success().isBlank());
            assertEquals(page.name(id), "QA " + id);
            screenshot("UI-012-create-read");
            page.list();
            assertEquals(page.name(id), "QA " + id);
            // UPDATE
            assertTrue(page.idReadOnly(id));
            page.rename(id, "Updated " + id);
            page.awaitPath("/admin/category/index");
            assertFalse(page.success().isBlank());
            assertEquals(page.name(id), "Updated " + id);
            screenshot("UI-012-update");
            // DELETE: cancel once, then confirm the deletion.
            page.delete(id, false);
            assertTrue(page.exists(id));
            page.delete(id, true);
            assertFalse(page.success().isBlank());
            page.list();
            assertFalse(page.exists(id));
            screenshot("UI-012-delete");
        } catch (RuntimeException | AssertionError error) {
            originalFailure = error;
            screenshot("UI-012-failure-before-cleanup");
            throw error;
        } finally {
            // Never delete arbitrary data. Clean only the ID generated for this run.
            try {
                page.list();
                if (page.exists(id)) {
                    String name = page.name(id);
                    if (!name.equals("QA " + id) && !name.equals("Updated " + id)) {
                        throw new IllegalStateException("Refusing cleanup of an unrelated category: " + id);
                    }
                    page.delete(id, true);
                    page.success();
                    page.list();
                    assertFalse(page.exists(id), "Test category must be removed after cleanup");
                }
            } catch (RuntimeException | AssertionError cleanup) {
                System.err.println("[UI-012] Cleanup required for " + id);
                if (originalFailure != null) originalFailure.addSuppressed(cleanup);
                else throw cleanup;
            }
        }
    }

    @Test(groups = {"crud"}, description = "UI-013")
    public void blankCategory() {
        allowWrites();
        CategoryPage page = admin();
        page.create(unique(), "", true);
        page.awaitPath("/admin/category/save");
        assertTrue(page.fieldError("name"));
    }

    @Test(groups = {"crud"}, description = "UI-014")
    public void linkedCategoryCannotDelete() {
        allowWrites();
        CategoryPage page = admin();
        String oldName = page.name("ACADEMIC");
        // Verify the seeded linked package before attempting the negative DELETE.
        assertTrue(page.hasLinkedActivePackage("ACADEMIC"), "Import the seeded test SQL before this test");
        page.list();
        page.delete("ACADEMIC", true);
        assertFalse(page.error().isBlank());
        assertEquals(page.name("ACADEMIC"), oldName);
    }
}
