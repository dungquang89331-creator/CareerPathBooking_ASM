package poly.edu.careerpath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import poly.edu.careerpath.dto.*;
import poly.edu.careerpath.util.InputRules;
import static org.junit.jupiter.api.Assertions.*;
class InputRulesRegressionTest {
    private final Validator validator=Validation.buildDefaultValidatorFactory().getValidator();
    @ParameterizedTest @ValueSource(strings={"12345","Nguyễn An2","@@@@","   "})
    void rejectsInvalidNames(String name){ProfileForm f=new ProfileForm();f.setFullname(name);f.setEmail("a@example.com");assertFalse(validator.validateProperty(f,"fullname").isEmpty());}
    @ParameterizedTest @ValueSource(strings={"Nguyễn Văn An","Jean-Luc","Trần Thị Ánh"})
    void acceptsNames(String name){ProfileForm f=new ProfileForm();f.setFullname(name);assertTrue(validator.validateProperty(f,"fullname").isEmpty());}
    @ParameterizedTest @ValueSource(strings={"abc","a@@example.com","@gmail.com","a b@gmail.com","a@localhost"})
    void rejectsInvalidEmails(String email){ProfileForm f=new ProfileForm();f.setEmail(email);assertFalse(validator.validateProperty(f,"email").isEmpty());}
    @Test void normalizesEmail(){ProfileForm f=new ProfileForm();f.setEmail(" A@EXAMPLE.COM ");assertEquals("a@example.com",f.getEmail());assertTrue(validator.validateProperty(f,"email").isEmpty());}
    @ParameterizedTest @ValueSource(strings={"0912345678","0381234567","+84912345678"})
    void acceptsPhones(String phone){CheckoutForm f=new CheckoutForm();f.setPhone(phone);assertTrue(validator.validateProperty(f,"phone").isEmpty());}
    @ParameterizedTest @ValueSource(strings={"123","0912abc567","09123456789","0012345678"})
    void rejectsPhones(String phone){CheckoutForm f=new CheckoutForm();f.setPhone(phone);assertFalse(validator.validateProperty(f,"phone").isEmpty());}
    @Test void passwordByteLimit(){assertFalse(InputRules.validNewPassword("á".repeat(37)));assertTrue(InputRules.validNewPassword("abcdefgh"));}
}
