package poly.edu.careerpath.util;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.Base64;

/** Persistent random secret for a single local-demo user, not for production. */
public final class LocalOtpSecret {
    private LocalOtpSecret() {}
    public static synchronized String loadOrCreate(Path path) throws IOException {
        path = path.toAbsolutePath().normalize();
        Path dir = path.getParent();
        boolean posix = FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
        if (posix) Files.createDirectories(dir, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        else Files.createDirectories(dir);
        if (Files.isSymbolicLink(dir) || Files.isSymbolicLink(path)) throw new IOException("Secret path must not be a symbolic link");
        if (posix) {
            try { Files.createFile(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))); }
            catch (FileAlreadyExistsException ignored) { }
            Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
        }
        try (FileChannel ch = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
             var lock = ch.lock()) {
            if (ch.size() == 0) {
                byte[] bytes = new byte[32]; new SecureRandom().nextBytes(bytes);
                String key = Base64.getEncoder().encodeToString(bytes);
                ByteBuffer b = StandardCharsets.UTF_8.encode(key);
                while (b.hasRemaining()) ch.write(b);
                ch.force(true);
                return key;
            }
            if (ch.size() != 44) throw new IOException("Invalid local OTP key file length");
            ByteBuffer b = ByteBuffer.allocate(44);
            while (b.hasRemaining() && ch.read(b) != -1) { }
            b.flip(); String key = StandardCharsets.UTF_8.decode(b).toString();
            try { if (Base64.getDecoder().decode(key).length != 32) throw new IOException("Invalid local OTP key"); }
            catch (IllegalArgumentException e) { throw new IOException("Invalid local OTP key", e); }
            return key;
        }
    }
}
