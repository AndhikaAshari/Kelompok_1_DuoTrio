package arena7.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/** Hash kata sandi: SHA-256(salt + sandi), memakai java.security bawaan JDK. */
public final class PasswordUtil {

    private PasswordUtil() { }

    public static String buatSalt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return heks(b);
    }

    public static String hash(String sandi, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return heks(md.digest((salt + sandi).getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }

    public static boolean cocok(String sandi, String salt, String hashTersimpan) {
        byte[] a = hash(sandi, salt).getBytes(StandardCharsets.UTF_8);
        byte[] b = hashTersimpan.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(a, b);
    }

    private static String heks(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte x : data) {
            sb.append(String.format("%02x", x));
        }
        return sb.toString();
    }

    /** Alat bantu: java arena7.util.PasswordUtil <sandi> -> mencetak salt dan hash untuk INSERT pengguna baru. */
    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("Pemakaian: java arena7.util.PasswordUtil <sandi>");
            return;
        }
        String salt = buatSalt();
        System.out.println("salt         = " + salt);
        System.out.println("password_hash = " + hash(args[0], salt));
    }
}
