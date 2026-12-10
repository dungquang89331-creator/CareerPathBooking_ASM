package poly.edu.careerpath.util;
import poly.edu.careerpath.entity.Account;
import java.security.*;import java.nio.charset.StandardCharsets;import java.util.HexFormat;
public final class CredentialStamp {
    private CredentialStamp() {}
    public static String of(Account a) { return digest(a.getPassword()+"\n"+a.getEmail()+"\n"+a.getSessionVersion()); }
    public static String digest(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
    public static boolean equal(String a,String b) { return a!=null && b!=null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8),b.getBytes(StandardCharsets.UTF_8)); }
}
