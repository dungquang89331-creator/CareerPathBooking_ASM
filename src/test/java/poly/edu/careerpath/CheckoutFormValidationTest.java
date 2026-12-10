package poly.edu.careerpath;
import org.junit.jupiter.api.Test;
import jakarta.validation.*;
import poly.edu.careerpath.dto.CheckoutForm;
import static org.junit.jupiter.api.Assertions.*;
class CheckoutFormValidationTest {
    private final Validator validator=Validation.buildDefaultValidatorFactory().getValidator();
    @Test void missingFieldsAreRejected(){assertFalse(validator.validate(new CheckoutForm()).isEmpty());}
    @Test void validFormPasses(){CheckoutForm form=new CheckoutForm();form.setFullName("Nguyễn An");form.setEmail("student@example.com");form.setPhone("0912345678");assertTrue(validator.validate(form).isEmpty());}
    @Test void invalidPhoneRejected(){CheckoutForm form=new CheckoutForm();form.setFullName("Nguyễn An");form.setEmail("student@example.com");form.setPhone("123");assertFalse(validator.validate(form).isEmpty());}
}
