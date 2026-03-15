    package utils;

    import java.nio.ByteBuffer;
    import java.nio.file.Files;
    import java.nio.file.Paths;
    import java.security.*;
    import java.security.spec.AlgorithmParameterSpec;
    import java.util.Base64;
    import java.util.List;
    import java.util.Random;
    import javax.crypto.Cipher;
    import javax.crypto.SecretKey;
    import javax.crypto.spec.GCMParameterSpec;
    import javax.crypto.spec.IvParameterSpec;
    import javax.crypto.spec.SecretKeySpec;

    public class CryptoTools {

        private static final String CONFIG_PATH = "utils/cryptoconfig.txt";
        private static final int GCM_TAG_LENGTH = 128;

        public static final String algorithm;
        public static final SecretKey secretKey;
        public static final long masterSeed; // For Challenge 3 XOR
        private static Cipher cipher;

        static {
            try {
                List<String> lines = Files.readAllLines(Paths.get(CONFIG_PATH));

                // Load Algorithm
                algorithm = lines.stream()
                        .map(String::trim)
                        .filter(line -> line.startsWith("ALGORITHM:"))
                        .map(line -> line.split(":", 2)[1].trim())
                        .findFirst()
                        .orElse("AES/GCM/NoPadding"); // fallback

                // Load Symmetric Key from Base64
                String keyBase64 = lines.stream()
                        .map(String::trim)
                        .filter(line -> line.startsWith("SYMMETRIC_KEY:"))
                        .map(line -> line.split(":", 2)[1].trim())
                        .findFirst()
                        .orElse("6nBy7S4/mXmXv6z8f8z9j0k1l2m3n4o5p6q7r8s9t0u="); // fallback

                byte[] decodedKey = Base64.getDecoder().decode(keyBase64);
                String keyType = algorithm.contains("ChaCha20") ? "ChaCha20" : "AES";
                secretKey = new SecretKeySpec(decodedKey, keyType);

                // Load Seed for XOR Challenge
                String seedStr = lines.stream()
                        .map(String::trim)
                        .filter(line -> line.startsWith("SEED:"))
                        .map(line -> line.split(":", 2)[1].trim())
                        .findFirst()
                        .orElse("123456789");
                masterSeed = Long.parseLong(seedStr);

                if (!algorithm.equals("DPRG-XOR"))
                    cipher = Cipher.getInstance(algorithm);

            } catch (Exception e) {
                throw new RuntimeException("Static initialization of CryptoTools failed", e);
            }
        }

        private static AlgorithmParameterSpec getSpec(byte[] ivBytes) {
            if (algorithm.contains("GCM")) {
                return new GCMParameterSpec(GCM_TAG_LENGTH, ivBytes);
            }
            return new IvParameterSpec(ivBytes);
        }

        public static byte[] encrypt(byte[] plaintext, int frameNumber) throws Exception {

            if (algorithm.equals("DPRG-XOR")) {
                byte[] ciphertext = encryptXOR(plaintext, frameNumber);

                // FrameNumber (4 bytes) + cipherText
                ByteBuffer bb = ByteBuffer.allocate(4 + ciphertext.length);
                bb.putInt(frameNumber);
                bb.put(ciphertext);
                return bb.array();
            }

            // Generate Fresh IV
            int ivLen = algorithm.contains("CBC") ? 16 : 12;
            byte[] freshIv = new byte[ivLen];
            new SecureRandom().nextBytes(freshIv);

            cipher.init(Cipher.ENCRYPT_MODE, secretKey, getSpec(freshIv));
            byte[] ciphertext = cipher.doFinal(plaintext);

            // Combine IV + Ciphertext
            byte[] combined = new byte[freshIv.length + ciphertext.length];
            System.arraycopy(freshIv, 0, combined, 0, freshIv.length);
            System.arraycopy(ciphertext, 0, combined, freshIv.length, ciphertext.length);

            return combined;
        }

        public static byte[] decrypt(byte[] combinedPayload) throws Exception {

            if (algorithm.equals("DPRG-XOR")) {
                ByteBuffer bb = ByteBuffer.wrap(combinedPayload);

                // read the actual frame number sent by the server
                int receivedFrameNumber = bb.getInt();

                byte[] ciphertext = new byte[bb.remaining()];
                bb.get(ciphertext);

                // Use the number we JUST READ to decrypt
                return decryptXOR(ciphertext, receivedFrameNumber);
            }

            // Extract IV from the start of the payload
            int ivLen = algorithm.contains("CBC") ? 16 : 12;
            byte[] extractedIv = new byte[ivLen];
            System.arraycopy(combinedPayload, 0, extractedIv, 0, ivLen);

            // Extract the actual encrypted data
            int ciphertextLen = combinedPayload.length - ivLen;
            byte[] ciphertext = new byte[ciphertextLen];
            System.arraycopy(combinedPayload, ivLen, ciphertext, 0, ciphertextLen);

            cipher.init(Cipher.DECRYPT_MODE, secretKey, getSpec(extractedIv));
            return cipher.doFinal(ciphertext);
        }

        public static byte[] encryptXOR(byte[] plaintext, int frameNumber) throws NoSuchAlgorithmException {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(ByteBuffer.allocate(8).putLong(masterSeed).array());
            digest.update(ByteBuffer.allocate(4).putInt(frameNumber).array());
            byte[] frameSeed = digest.digest();

            SecureRandom rnd = SecureRandom.getInstance("SHA1PRNG");
            rnd.setSeed(frameSeed);

            byte[] ciphertext = new byte[plaintext.length];
            for (int i = 0; i < plaintext.length; i++) {
                ciphertext[i] = (byte) (plaintext[i] ^ rnd.nextInt(256));
            }
            return ciphertext;
        }

        public static byte[] decryptXOR(byte[] ciphertext, int frameNumber) throws NoSuchAlgorithmException {
            return encryptXOR(ciphertext, frameNumber);
        }
    }