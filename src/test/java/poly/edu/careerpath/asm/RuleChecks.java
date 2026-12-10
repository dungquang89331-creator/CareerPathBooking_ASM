package poly.edu.careerpath.asm;
import poly.edu.careerpath.util.InputRules;
import poly.edu.careerpath.util.SlotConflict;
import poly.edu.careerpath.service.Combo;
import java.time.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
/** Calls production methods, not a reimplementation. The expected values are in a reviewed fixture. */
public final class RuleChecks {
    private RuleChecks(){}
    public static String actual(String operation,String data) {
        return switch(operation){
            case "password" -> Boolean.toString(InputRules.validNewPassword(data.equals("<NULL>")?null:data));
            case "name" -> Boolean.toString(InputRules.name(data).matches(InputRules.NAME));
            case "email" -> Boolean.toString(InputRules.email(data).matches(InputRules.EMAIL));
            case "phone" -> Boolean.toString(InputRules.phone(data).matches(InputRules.PHONE));
            case "localPhone" -> InputRules.localPhone(data);
            case "normalizeName" -> InputRules.name(data);
            case "normalizeEmail" -> InputRules.email(data);
            case "slot" -> {String[] x=data.split(",");try{yield Boolean.toString(SlotConflict.overlaps(LocalTime.parse(x[0]),LocalTime.parse(x[1]),LocalTime.parse(x[2]),LocalTime.parse(x[3])));}catch(IllegalArgumentException e){yield "IllegalArgumentException";}}
            case "combo" -> {String[] x=data.split(",");var t=ZonedDateTime.of(LocalDate.of(2030,1,15),LocalTime.parse(x[0]),ZoneId.of("Asia/Ho_Chi_Minh"));Combo c=Combo.at(t);yield c.percent()+"|"+c.price(Double.parseDouble(x[1])).toPlainString();}
            default -> throw new IllegalArgumentException(operation);
        };
    }
    public static List<String[]> read(Path path)throws Exception {return Files.readAllLines(path,StandardCharsets.UTF_8).stream().skip(1).filter(s->!s.isBlank()).map(s->s.split("\t",-1)).toList();}
    public static void main(String[] args)throws Exception {
        if(args.length!=2)throw new IllegalArgumentException("RuleChecks <fixture.tsv> <result.tsv>");
        List<String> out=new ArrayList<>();out.add("ID\tExpected\tActual\tStatus");int failed=0;
        for(String[] r:read(Path.of(args[0]))) {String got;try{got=actual(r[1],r[2]);}catch(Exception e){got=e.getClass().getSimpleName();}
            boolean ok=r[3].equals(got);if(!ok)failed++;out.add(r[0]+"\t"+r[3]+"\t"+got+"\t"+(ok?"PASS":"FAIL"));}
        Files.write(Path.of(args[1]),out,StandardCharsets.UTF_8);
        System.out.println("Standalone assertions: "+(out.size()-1)+"; failed: "+failed);if(failed!=0)System.exit(1);
    }
}
