package passwordless;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for handling biometric authentication (Face ID, Touch ID, etc.)
 * This simulates server-side biometric authentication logic
 */
public class BiometricAuthService {

    private static final Logger logger = LoggerFactory.getLogger(BiometricAuthService.class);
    private static final int CHALLENGE_LENGTH = 32;
    private static final int CHALLENGE_VALIDITY_MINUTES = 5;

    private final Map<String, User> users;
    private final Map<String, BiometricCredential> biometricCredentials;
    private final Map<String, BiometricChallenge> activeChallenges;
    private final SecureRandom secureRandom;

    public BiometricAuthService() {
        this.users = new ConcurrentHashMap<>();
        this.biometricCredentials = new ConcurrentHashMap<>();
        this.activeChallenges = new ConcurrentHashMap<>();
        this.secureRandom = new SecureRandom();
        setupDemoUsers();
    }

    // --- Inner Classes ---

    public static class User {
        public String userId;
        public String email;
        public String displayName;
        public long createdAt;
        public long lastLogin;
        public boolean biometricEnabled;

        public User(String email, String displayName) {
            this.userId = "USER_" + UUID.randomUUID().toString().substring(0, 8);
            this.email = email;
            this.displayName = displayName;
            this.createdAt = System.currentTimeMillis();
            this.lastLogin = System.currentTimeMillis();
            this.biometricEnabled = false;
        }
    }

    public static class BiometricCredential {
        public String credentialId;
        public String userId;
        public String publicKey; // In real implementation, this would be actual public key
        public BiometricType type;
        public String deviceId;
        public long registeredAt;
        public long lastUsed;

        public BiometricCredential(String userId, String deviceId, BiometricType type) {
            this.credentialId = "CRED_" + UUID.randomUUID().toString();
            this.userId = userId;
            this.deviceId = deviceId;
            this.type = type;
            this.publicKey = generatePublicKey();
            this.registeredAt = System.currentTimeMillis();
            this.lastUsed = System.currentTimeMillis();
        }

        private String generatePublicKey() {
            // Simulate public key generation
            return Base64.getEncoder().encodeToString(
                    UUID.randomUUID().toString().getBytes()
            );
        }
    }

    public static class BiometricChallenge {
        public String challengeId;
        public String userId;
        public String challenge;
        public long createdAt;
        public long expiresAt;
        public ChallengeStatus status;

        public BiometricChallenge(String userId, String challenge) {
            this.challengeId = "CHALLENGE_" + UUID.randomUUID().toString();
            this.userId = userId;
            this.challenge = challenge;
            this.createdAt = System.currentTimeMillis();
            this.expiresAt = createdAt + (CHALLENGE_VALIDITY_MINUTES * 60 * 1000);
            this.status = ChallengeStatus.PENDING;
        }
    }

    public static class BiometricAuthResult {
        public boolean success;
        public String message;
        public User user;
        public String sessionToken;

        public BiometricAuthResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public BiometricAuthResult(boolean success, String message, User user, String sessionToken) {
            this.success = success;
            this.message = message;
            this.user = user;
            this.sessionToken = sessionToken;
        }
    }

    public enum BiometricType {
        FACE_ID,
        TOUCH_ID,
        FINGERPRINT,
        IRIS
    }

    public enum ChallengeStatus {
        PENDING,
        VERIFIED,
        FAILED,
        EXPIRED
    }

    // --- Core Methods ---

    /**
     * Register a new user with biometric authentication
     */
    public User registerUser(String email, String displayName) {
        User existingUser = getUserByEmail(email);
        if (existingUser != null) {
            return existingUser;
        }

        User user = new User(email, displayName);
        users.put(user.userId, user);
        logger.info("✅ User registered: {} ({})", displayName, email);
        return user;
    }

    /**
     * Enroll biometric credential for a user
     */
    public BiometricCredential enrollBiometric(String userId, String deviceId, BiometricType type) {
        User user = users.get(userId);
        if (user == null) {
            logger.warn("❌ User not found: {}", userId);
            return null;
        }

        BiometricCredential credential = new BiometricCredential(userId, deviceId, type);
        biometricCredentials.put(credential.credentialId, credential);
        user.biometricEnabled = true;

        logger.info("✅ Biometric enrolled: {} for user {}", type, user.displayName);
        return credential;
    }

    /**
     * Generate authentication challenge for biometric login
     */
    public BiometricChallenge generateChallenge(String email) {
        User user = getUserByEmail(email);
        if (user == null) {
            logger.warn("❌ User not found: {}", email);
            return null;
        }

        if (!user.biometricEnabled) {
            logger.warn("❌ Biometric not enabled for user: {}", email);
            return null;
        }

        // Generate random challenge
        byte[] challengeBytes = new byte[CHALLENGE_LENGTH];
        secureRandom.nextBytes(challengeBytes);
        String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes);

        BiometricChallenge bioChallenge = new BiometricChallenge(user.userId, challenge);
        activeChallenges.put(bioChallenge.challengeId, bioChallenge);

        logger.info("🔐 Challenge generated for user: {}", user.displayName);
        return bioChallenge;
    }

    /**
     * Verify biometric authentication
     * In real implementation, this would verify the signature with public key
     */
    public BiometricAuthResult verifyBiometric(String challengeId, String response, String deviceId) {
        BiometricChallenge challenge = activeChallenges.get(challengeId);

        if (challenge == null) {
            return new BiometricAuthResult(false, "Challenge not found");
        }

        if (System.currentTimeMillis() > challenge.expiresAt) {
            challenge.status = ChallengeStatus.EXPIRED;
            return new BiometricAuthResult(false, "Challenge expired");
        }

        if (challenge.status != ChallengeStatus.PENDING) {
            return new BiometricAuthResult(false, "Challenge already processed");
        }

        // Find credential for this user and device
        BiometricCredential credential = findCredential(challenge.userId, deviceId);
        if (credential == null) {
            challenge.status = ChallengeStatus.FAILED;
            return new BiometricAuthResult(false, "No biometric credential found for this device");
        }

        // In real implementation, verify signature with public key
        // For demo, we simulate successful verification
        boolean verified = simulateSignatureVerification(challenge.challenge, response, credential.publicKey);

        if (verified) {
            challenge.status = ChallengeStatus.VERIFIED;
            credential.lastUsed = System.currentTimeMillis();

            User user = users.get(challenge.userId);
            user.lastLogin = System.currentTimeMillis();

            String sessionToken = generateSessionToken();

            logger.info("✅ Biometric authentication successful for user: {}", user.displayName);
            return new BiometricAuthResult(true, "Authentication successful", user, sessionToken);
        } else {
            challenge.status = ChallengeStatus.FAILED;
            logger.warn("❌ Biometric verification failed");
            return new BiometricAuthResult(false, "Biometric verification failed");
        }
    }

    /**
     * Simulate Face ID authentication
     * In real app, this would communicate with device's biometric API
     */
    public BiometricAuthResult authenticateWithFaceId(String email, String deviceId) {
        logger.info("👤 Face ID authentication requested for: {}", email);

        // Generate challenge
        BiometricChallenge challenge = generateChallenge(email);
        if (challenge == null) {
            return new BiometricAuthResult(false, "Failed to generate challenge");
        }

        // Simulate biometric capture and response
        // In real app, device would sign the challenge with private key
        String simulatedResponse = simulateBiometricResponse(challenge.challenge);

        // Verify the response
        return verifyBiometric(challenge.challengeId, simulatedResponse, deviceId);
    }

    /**
     * Check if user has biometric enrolled
     */
    public boolean hasBiometricEnabled(String email) {
        User user = getUserByEmail(email);
        return user != null && user.biometricEnabled;
    }

    /**
     * Get all biometric credentials for a user
     */
    public List<BiometricCredential> getUserCredentials(String userId) {
        List<BiometricCredential> credentials = new ArrayList<>();
        for (BiometricCredential cred : biometricCredentials.values()) {
            if (cred.userId.equals(userId)) {
                credentials.add(cred);
            }
        }
        return credentials;
    }

    /**
     * Remove biometric credential
     */
    public boolean removeBiometric(String credentialId) {
        BiometricCredential removed = biometricCredentials.remove(credentialId);
        if (removed != null) {
            logger.info("🗑️ Biometric credential removed: {}", credentialId);
            return true;
        }
        return false;
    }

    // --- Helper Methods ---

    private User getUserByEmail(String email) {
        return users.values().stream()
                .filter(user -> user.email.equalsIgnoreCase(email))
                .findFirst()
                .orElse(null);
    }

    private BiometricCredential findCredential(String userId, String deviceId) {
        return biometricCredentials.values().stream()
                .filter(cred -> cred.userId.equals(userId) && cred.deviceId.equals(deviceId))
                .findFirst()
                .orElse(null);
    }

    private boolean simulateSignatureVerification(String challenge, String response, String publicKey) {
        // In real implementation, verify signature using public key cryptography
        // For demo, we simulate successful verification
        return response != null && !response.isEmpty();
    }

    private String simulateBiometricResponse(String challenge) {
        // In real implementation, device would sign challenge with private key
        // For demo, we return a simulated signature
        return Base64.getEncoder().encodeToString(
                (challenge + "_SIGNED").getBytes()
        );
    }

    private String generateSessionToken() {
        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    private void setupDemoUsers() {
        User alice = registerUser("alice@example.com", "Alice Tester");
        enrollBiometric(alice.userId, "DEVICE_ALICE_PHONE", BiometricType.FACE_ID);

        User bob = registerUser("bob@example.com", "Bob Developer");
        enrollBiometric(bob.userId, "DEVICE_BOB_PHONE", BiometricType.TOUCH_ID);

        User charlie = registerUser("charlie@example.com", "Charlie Admin");
        enrollBiometric(charlie.userId, "DEVICE_CHARLIE_PHONE", BiometricType.FACE_ID);
    }

    public List<User> getAllUsers() {
        return new ArrayList<>(users.values());
    }

    public User getUserById(String userId) {
        return users.get(userId);
    }

    /**
     * Cleanup expired challenges
     */
    public void cleanupExpiredChallenges() {
        long currentTime = System.currentTimeMillis();
        int removed = 0;

        Iterator<Map.Entry<String, BiometricChallenge>> iterator = activeChallenges.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, BiometricChallenge> entry = iterator.next();
            if (currentTime > entry.getValue().expiresAt) {
                entry.getValue().status = ChallengeStatus.EXPIRED;
                iterator.remove();
                removed++;
            }
        }

        if (removed > 0) {
            logger.info("🧹 Cleaned up {} expired challenges", removed);
        }
    }
}