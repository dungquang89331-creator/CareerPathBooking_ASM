package poly.edu.careerpath.util;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Locale;
public final class InputRules {
    private InputRules() {}
    public static final String NAME = "\\p{L}[\\p{L}\\p{M}]*(?:[ '\u2019-]+\\p{L}[\\p{L}\\p{M}]*)*";
    public static final String EMAIL = "[^\\s@\\p{Cntrl}]+@(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+[A-Za-z]{2,63}";
    public static final String PHONE = "(?:0|\\+84)[35789][0-9]{8}";
    public static String name(String v) {return v == null ? null : Normalizer.normalize(v.strip().replaceAll("\\s+", " "),Normalizer.Form.NFC);}
    public static String email(String v) {return v == null ? null : v.strip().toLowerCase(Locale.ROOT);}
    public static String phone(String v) {return v == null ? null : v.strip();}
    public static String localPhone(String v) {return v.startsWith("+84") ? "0"+v.substring(3) : v;}
    public static boolean validNewPassword(String v) {return v != null && !v.isBlank() && v.length()>=8 && v.getBytes(StandardCharsets.UTF_8).length<=72;}
}
