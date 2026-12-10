package poly.edu.careerpath.asm;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;
import java.nio.file.Path;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;
class AsmBusinessRulesTest {
    static Stream<Arguments> cases() throws Exception {
        return RuleChecks.read(Path.of("src/test/resources/asm/rules.tsv")).stream().map(r->Arguments.of(r[0],r[1],r[2],r[3]));
    }
    @ParameterizedTest(name="{0}") @MethodSource("cases")
    void check(String id,String op,String data,String expected){assertEquals(expected,RuleChecks.actual(op,data),id);}
}
