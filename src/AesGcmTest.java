import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class AesGcmTest {

    private static final int NONCE_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final String CIPHER = "AES/GCM/NoPadding";

    private final SecureRandom secureRandom = new SecureRandom();
    private final SecretKey secretKey;

    public AesGcmTest(String encryptionKey) {
        this.secretKey = createSecretKey(encryptionKey);
    }

    /**
     * 加密
     */
    public EncryptedValue encrypt(String plainText) {
        try {
            byte[] nonce = new byte[NONCE_BYTES];
            secureRandom.nextBytes(nonce);

            Cipher cipher = Cipher.getInstance(CIPHER);

            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    secretKey,
                    new GCMParameterSpec(GCM_TAG_BITS, nonce)
            );

            byte[] ciphertext = cipher.doFinal(
                    plainText.getBytes(StandardCharsets.UTF_8)
            );

            return new EncryptedValue(
                    Base64.getEncoder().encodeToString(nonce),
                    Base64.getEncoder().encodeToString(ciphertext)
            );

        } catch (Exception e) {
            throw new RuntimeException("加密失败", e);
        }
    }

    /**
     * 解密
     */
    public String decrypt(EncryptedValue encryptedValue) {
        try {
            byte[] nonce = Base64.getDecoder()
                    .decode(encryptedValue.nonce());

            byte[] ciphertext = Base64.getDecoder()
                    .decode(encryptedValue.ciphertext());

            Cipher cipher = Cipher.getInstance(CIPHER);

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    secretKey,
                    new GCMParameterSpec(GCM_TAG_BITS, nonce)
            );

            byte[] plainBytes = cipher.doFinal(ciphertext);

            return new String(
                    plainBytes,
                    StandardCharsets.UTF_8
            );

        } catch (Exception e) {
            throw new RuntimeException("解密失败", e);
        }
    }

    /**
     * 将普通字符串通过 SHA-256 转换成32字节的AES密钥
     */
    private SecretKey createSecretKey(String encryptionKey) {
        try {
            MessageDigest messageDigest =
                    MessageDigest.getInstance("SHA-256");

            byte[] keyBytes = messageDigest.digest(
                    encryptionKey.getBytes(StandardCharsets.UTF_8)
            );

            return new SecretKeySpec(keyBytes, "AES");

        } catch (Exception e) {
            throw new RuntimeException("生成AES密钥失败", e);
        }
    }

    /**
     * 保存 nonce 和密文
     */
    public record EncryptedValue(
            String nonce,
            String ciphertext
    ) {
    }

    public static void main(String[] args) {
        // 自己定义的加密密钥
        String encryptionKey =
                "interview-platform-secret-key-2026";

        // 要加密的 Provider API Key
        String providerApiKey =
                "sk-1234567890abcdef";

        AesGcmTest aesGcmTest =
                new AesGcmTest(encryptionKey);

        // 加密
        EncryptedValue encryptedValue =
                aesGcmTest.encrypt(providerApiKey);

        System.out.println("原始 API Key：");
        System.out.println(providerApiKey);

        System.out.println("\nNonce：");
        System.out.println(encryptedValue.nonce());

        System.out.println("\n密文：");
        System.out.println(encryptedValue.ciphertext());

        // 解密
        String decryptedApiKey =
                aesGcmTest.decrypt(encryptedValue);

        System.out.println("\n解密结果：");
        System.out.println(decryptedApiKey);

        // 验证解密结果是否和原文一致
        System.out.println("\n解密是否成功：");
        System.out.println(
                providerApiKey.equals(decryptedApiKey)
        );
    }
}