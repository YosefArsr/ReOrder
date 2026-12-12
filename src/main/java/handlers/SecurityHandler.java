package handlers;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;

public class SecurityHandler {

    private static final String CIPHER_ALGO = "AES/GCM/NoPadding";
    private static final String KDF_ALGO = "PBKDF2WithHmacSHA256";
    private static final int IV_LENGTH = 12;
    private static final int TAG_LENGTH = 128;
    private static final int ITERATIONS = 65536;
    private static final int KEY_LENGTH = 256;

    //It generates an irreversible PBKDF2 hash for login authentication.
    public static String hashPassword(String password, String username) throws Exception {
        byte[] salt = ("AUTH_" + username.trim().toLowerCase()).getBytes(StandardCharsets.UTF_8);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(KDF_ALGO);
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
        byte[] hash = factory.generateSecret(spec).getEncoded();
        return Base64.getEncoder().encodeToString(hash);
    }

    //It safely compares the entered password hash with the stored hash.
    public static boolean verifyPassword(String inputPassword, String username, String storedHash) throws Exception {
        String inputHash = hashPassword(inputPassword, username);
        return MessageDigest.isEqual(
                inputHash.getBytes(StandardCharsets.UTF_8),
                storedHash.getBytes(StandardCharsets.UTF_8)
        );
    }

    //It derives a 256-bit AES key from the password and owner name.
    private static SecretKey deriveEncryptionKey(String password, String ownerName) throws Exception {
        byte[] salt = ("ENC_" + ownerName.trim().toLowerCase()).getBytes(StandardCharsets.UTF_8);
        SecretKeyFactory factory = SecretKeyFactory.getInstance(KDF_ALGO);
        KeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
        byte[] secretBytes = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(secretBytes, "AES");
    }

    //It encrypts plain text using AES-GCM and returns a Base64-encoded string.
    public static String encrypt(String plainText, String secretPassword, String ownerName) throws Exception {
        SecretKey key = deriveEncryptionKey(secretPassword, ownerName);

        byte[] iv = new byte[IV_LENGTH];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance(CIPHER_ALGO);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH, iv));
        byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));

        ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherText.length);
        buffer.put(iv);
        buffer.put(cipherText);

        return Base64.getEncoder().encodeToString(buffer.array());
    }

    //It decrypts a Base64-encoded AES-GCM string in memory.
    public static String decrypt(String encryptedBase64, String secretPassword, String ownerName) throws Exception {
        SecretKey key = deriveEncryptionKey(secretPassword, ownerName);

        byte[] decoded = Base64.getDecoder().decode(encryptedBase64);
        ByteBuffer buffer = ByteBuffer.wrap(decoded);

        byte[] iv = new byte[IV_LENGTH];
        buffer.get(iv);

        byte[] cipherText = new byte[buffer.remaining()];
        buffer.get(cipherText);

        Cipher cipher = Cipher.getInstance(CIPHER_ALGO);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH, iv));
        byte[] plainBytes = cipher.doFinal(cipherText);

        return new String(plainBytes, StandardCharsets.UTF_8);
    }
}