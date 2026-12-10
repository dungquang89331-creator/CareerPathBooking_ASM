package poly.edu.careerpath.asm;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import poly.edu.careerpath.controller.HomeController;
import static org.junit.jupiter.api.Assertions.*;

class UiTestDatabaseStatusTest {
    private HomeController controller(boolean enabled, String database) {
        HomeController c = new HomeController(null, null);
        ReflectionTestUtils.setField(c, "uiTestEnabled", enabled);
        ReflectionTestUtils.setField(c, "datasourceUrl", "jdbc:sqlserver://localhost:1433;databaseName=" + database + ";encrypt=true");
        return c;
    }
    @Test void markerOnIsolatedDemoDatabase() {
        assertEquals(Boolean.TRUE, controller(true, "CareerPathBooking_ASM_TEST").status().get("uiTestDatabase"));
    }
    @Test void noWriteMarkerForMainDatabase() {
        assertEquals(Boolean.FALSE, controller(true, "CareerPathBooking").status().get("uiTestDatabase"));
    }
    @Test void noWriteMarkerOutsideDemo() {
        var status = controller(false, "CareerPathBooking_ASM_TEST").status();
        assertEquals(Boolean.FALSE, status.get("uiTestDatabase"));
        assertFalse(status.containsKey("datasourceUrl"));
    }
}
