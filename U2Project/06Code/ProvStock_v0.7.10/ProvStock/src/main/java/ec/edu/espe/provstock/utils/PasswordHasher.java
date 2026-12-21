package ec.edu.espe.provstock.utils;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash of the passwords with PBKDF2 (HMAC-SHA512, 210 000 rounds): each attempt to guess a
 * password is slow, unlike one single round of SHA-256. The saved text is
 * "pbkdf2-sha512$rounds$hash", so the number of rounds can grow in the future.
 *
 * The hashes of version 0.7.7 and older (one round of SHA-256) can still be checked;
 * AccessManager changes them to PBKDF2 the next time that the user logs in.
 *
 * @author Pachacama Andres, Parra Carlos, Paucar Matias, ByteWorks, @ESPE
 */
public final class PasswordHasher {

    public static final int ROUNDS = 210_000;

    private static final String PREFIX = "pbkdf2-sha512";
    private static final String ALGORITHM = "PBKDF2WithHmacSHA512";
    private static final int KEY_BITS = 256;

    private PasswordHasher() {
        //only static methods
    }

    public static String hash(String password, String salt) {
        return PREFIX + "$" + ROUNDS + "$" + Base64.getEncoder().encodeToString(pbkdf2(password, salt, ROUNDS));
    }

    /**
     * @return true if the password is the one of the saved hash
     */
    public static boolean matches(String password, String salt, String savedHash) {
        if (password == null || salt == null || savedHash == null) {
            return false;
        }
        if (isOutdated(savedHash)) {
            return sameBytes(sha256(password, salt), savedHash);
        }
        String[] parts = savedHash.split("\\$");
        if (parts.length != 3) {
            return false;
        }
        byte[] hash = pbkdf2(password, salt, Integer.parseInt(parts[1]));
        return sameBytes(Base64.getEncoder().encodeToString(hash), parts[2]);
    }

    /**
     * @return true if the hash was made with the old method (SHA-256, one round)
     */
    public static boolean isOutdated(String savedHash) {
        return savedHash != null && !savedHash.startsWith(PREFIX + "$");
    }

    private static byte[] pbkdf2(String password, String salt, int rounds) {
        try {
            PBEKeySpec key = new PBEKeySpec(password.toCharArray(), salt.getBytes(StandardCharsets.UTF_8), rounds,
                    KEY_BITS);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(key).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(ALGORITHM + " no está disponible", e);
        }
    }

    private static String sha256(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest((salt + password).getBytes(StandardCharsets.UTF_8))) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 no está disponible", e);
        }
    }

    /**
     * MessageDigest.isEqual() always takes the same time, so the time gives no clue of the hash.
     */
    private static boolean sameBytes(String one, String other) {
        return MessageDigest.isEqual(one.getBytes(StandardCharsets.UTF_8), other.getBytes(StandardCharsets.UTF_8));
    }
}
