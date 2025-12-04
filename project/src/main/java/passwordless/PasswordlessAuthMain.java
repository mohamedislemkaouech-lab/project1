package org.example;

import passwordless.BiometricAuthService;
import passwordless.FaceIdWebServer;
import qrcode.QRAuthService;

import java.util.Scanner;

/**
 * Main application combining QR Code and Face ID authentication
 */
public class PasswordlessAuthMain {

    private static final Scanner scanner = new Scanner(System.in);
    private static FaceIdWebServer faceIdServer = null;
    private static QRCodeWebServer qrServer = null;

    public static void main(String[] args) {
        printHeader();

        try {
            // Initialize services
            BiometricAuthService biometricService = new BiometricAuthService();
            QRAuthService qrAuthService = new QRAuthService();

            boolean running = true;

            while (running) {
                printMenu();
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> startFaceIdServer(biometricService);
                    case "2" -> startQRCodeServer(qrAuthService);
                    case "3" -> stopFaceIdServer();
                    case "4" -> stopQRCodeServer();
                    case "5" -> showServerStatus();
                    case "6" -> testFaceIdAuthentication(biometricService);
                    case "7" -> showAllUsers(biometricService);
                    case "8" -> enrollNewBiometric(biometricService);
                    case "0" -> {
                        stopAllServers();
                        System.out.println("\n👋 Goodbye!");
                        running = false;
                    }
                    default -> System.out.println("❌ Invalid option.");
                }

                if (running && !choice.equals("0")) {
                    System.out.println("\nPress Enter to continue...");
                    scanner.nextLine();
                }
            }

        } catch (Exception e) {
            System.err.println("\n❌ Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            scanner.close();
        }
    }

    private static void printHeader() {
        System.out.println("╔══════════════════════════════════════════════════════╗");
        System.out.println("║     PASSWORDLESS AUTHENTICATION SYSTEM               ║");
        System.out.println("║     Face ID + QR Code Login                          ║");
        System.out.println("╚══════════════════════════════════════════════════════╝");
        System.out.println();
    }

    private static void printMenu() {
        System.out.println("\n┌────────────────────────────────────────────────────────┐");
        System.out.println("│                  MAIN MENU                             │");
        System.out.println("├────────────────────────────────────────────────────────┤");

        if (faceIdServer != null) {
            System.out.println("│  🟢 FACE ID SERVER ACTIVE at http://localhost:9090    │");
        }
        if (qrServer != null) {
            System.out.println("│  🟢 QR CODE SERVER ACTIVE at http://localhost:8080    │");
        }
        if (faceIdServer == null && qrServer == null) {
            System.out.println("│  🔴 NO SERVERS RUNNING                                 │");
        }

        System.out.println("├────────────────────────────────────────────────────────┤");
        System.out.println("│  1. 👤 Start Face ID Server (Port 9090)                │");
        System.out.println("│  2. 📱 Start QR Code Server (Port 8080)                │");
        System.out.println("│  3. 🛑 Stop Face ID Server                             │");
        System.out.println("│  4. 🛑 Stop QR Code Server                             │");
        System.out.println("│  5. 📊 Show Server Status                              │");
        System.out.println("│  6. 🧪 Test Face ID Authentication                     │");
        System.out.println("│  7. 👥 Show All Users                                  │");
        System.out.println("│  8. ➕ Enroll New Biometric                            │");
        System.out.println("│  0. ❌ Exit                                            │");
        System.out.println("└────────────────────────────────────────────────────────┘");
        System.out.print("\nChoice: ");
    }

    private static void startFaceIdServer(BiometricAuthService service) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🚀 STARTING FACE ID SERVER");
        System.out.println("=".repeat(60));

        if (faceIdServer != null) {
            System.out.println("⚠️  Face ID server is already running!");
            return;
        }

        try {
            faceIdServer = new FaceIdWebServer(9090, service);
            faceIdServer.start();

            System.out.println("\n✅ FACE ID SERVER IS NOW RUNNING!");
            System.out.println("\n🌐 IMPORTANT - OPEN IN BROWSER:");
            System.out.println("   • Main URL: http://localhost:9090");
            System.out.println("   • Login with Face ID");
            System.out.println("   • Test with demo accounts");
            System.out.println("\n💡 Available test accounts:");
            System.out.println("   • Alice Tester (alice@example.com) - Face ID");
            System.out.println("   • Bob Developer (bob@example.com) - Touch ID");
            System.out.println("   • Charlie Admin (charlie@example.com) - Face ID");

        } catch (Exception e) {
            System.err.println("❌ Error starting Face ID server: " + e.getMessage());
            faceIdServer = null;
        }
    }

    private static void startQRCodeServer(QRAuthService service) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🚀 STARTING QR CODE SERVER");
        System.out.println("=".repeat(60));

        if (qrServer != null) {
            System.out.println("⚠️  QR Code server is already running!");
            return;
        }

        try {
            qrServer = new QRCodeWebServer(8080, service);
            qrServer.start();

            System.out.println("\n✅ QR CODE SERVER IS NOW RUNNING!");
            System.out.println("\n🌐 URLs:");
            System.out.println("   • Desktop: http://localhost:8080");
            System.out.println("   • Mobile: http://[YOUR-IP]:8080");

        } catch (Exception e) {
            System.err.println("❌ Error starting QR Code server: " + e.getMessage());
            qrServer = null;
        }
    }

    private static void stopFaceIdServer() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🛑 STOPPING FACE ID SERVER");
        System.out.println("=".repeat(60));

        if (faceIdServer == null) {
            System.out.println("⚠️  Face ID server is not running.");
            return;
        }

        faceIdServer.stop();
        faceIdServer = null;
        System.out.println("✅ Face ID server stopped.");
    }

    private static void stopQRCodeServer() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🛑 STOPPING QR CODE SERVER");
        System.out.println("=".repeat(60));

        if (qrServer == null) {
            System.out.println("⚠️  QR Code server is not running.");
            return;
        }

        qrServer.stop();
        qrServer = null;
        System.out.println("✅ QR Code server stopped.");
    }

    private static void showServerStatus() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("📊 SERVER STATUS");
        System.out.println("=".repeat(60));

        System.out.println("\n🔹 Face ID Server:");
        if (faceIdServer != null) {
            System.out.println("   Status: 🟢 RUNNING");
            System.out.println("   URL: http://localhost:9090");
            System.out.println("   Port: 9090");
        } else {
            System.out.println("   Status: 🔴 STOPPED");
        }

        System.out.println("\n🔹 QR Code Server:");
        if (qrServer != null) {
            System.out.println("   Status: 🟢 RUNNING");
            System.out.println("   URL: http://localhost:8080");
            System.out.println("   Port: 8080");
        } else {
            System.out.println("   Status: 🔴 STOPPED");
        }

        System.out.println("\n💡 Quick Access:");
        if (faceIdServer != null) {
            System.out.println("   • Face ID Login: http://localhost:9090");
        }
        if (qrServer != null) {
            System.out.println("   • QR Code Login: http://localhost:8080");
        }
        if (faceIdServer == null && qrServer == null) {
            System.out.println("   No servers are currently running.");
            System.out.println("   Start a server to begin testing!");
        }
    }

    private static void testFaceIdAuthentication(BiometricAuthService service) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🧪 TEST FACE ID AUTHENTICATION");
        System.out.println("=".repeat(60));

        System.out.print("\nEnter email to authenticate: ");
        String email = scanner.nextLine().trim();

        String deviceId = "TEST_DEVICE_" + System.currentTimeMillis();

        System.out.println("\n👤 Attempting Face ID authentication...");
        System.out.println("📱 Device ID: " + deviceId);

        BiometricAuthService.BiometricAuthResult result =
                service.authenticateWithFaceId(email, deviceId);

        System.out.println("\n" + "─".repeat(60));
        if (result.success) {
            System.out.println("✅ AUTHENTICATION SUCCESSFUL!");
            System.out.println("\n👤 User Information:");
            System.out.println("   • Name: " + result.user.displayName);
            System.out.println("   • Email: " + result.user.email);
            System.out.println("   • User ID: " + result.user.userId);
            System.out.println("\n🔑 Session Token:");
            System.out.println("   " + result.sessionToken);
        } else {
            System.out.println("❌ AUTHENTICATION FAILED");
            System.out.println("   Reason: " + result.message);
        }
        System.out.println("─".repeat(60));
    }

    private static void showAllUsers(BiometricAuthService service) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("👥 ALL REGISTERED USERS");
        System.out.println("=".repeat(60));

        var users = service.getAllUsers();

        if (users.isEmpty()) {
            System.out.println("\nNo users registered.");
        } else {
            System.out.println("\nTotal users: " + users.size());
            System.out.println();

            for (var user : users) {
                System.out.println("┌─ " + user.displayName + " ─");
                System.out.println("│  Email: " + user.email);
                System.out.println("│  User ID: " + user.userId);
                System.out.println("│  Biometric: " + (user.biometricEnabled ? "✅ Enabled" : "❌ Disabled"));
                System.out.println("│  Created: " + new java.util.Date(user.createdAt));
                System.out.println("│  Last Login: " + new java.util.Date(user.lastLogin));

                // Show enrolled biometrics
                var credentials = service.getUserCredentials(user.userId);
                if (!credentials.isEmpty()) {
                    System.out.println("│  Enrolled Devices:");
                    for (var cred : credentials) {
                        System.out.println("│    • " + cred.type + " - " + cred.deviceId);
                    }
                }
                System.out.println("└" + "─".repeat(50));
            }
        }
    }

    private static void enrollNewBiometric(BiometricAuthService service) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("➕ ENROLL NEW BIOMETRIC");
        System.out.println("=".repeat(60));

        System.out.print("\nEnter email: ");
        String email = scanner.nextLine().trim();

        System.out.print("Enter display name: ");
        String displayName = scanner.nextLine().trim();

        // Register or get user
        BiometricAuthService.User user = service.registerUser(email, displayName);

        System.out.println("\n👤 User: " + user.displayName + " (" + user.email + ")");
        System.out.println("\nSelect biometric type:");
        System.out.println("  1. Face ID");
        System.out.println("  2. Touch ID");
        System.out.println("  3. Fingerprint");
        System.out.println("  4. Iris");

        System.out.print("\nChoice: ");
        String typeChoice = scanner.nextLine().trim();

        BiometricAuthService.BiometricType type;
        switch (typeChoice) {
            case "1" -> type = BiometricAuthService.BiometricType.FACE_ID;
            case "2" -> type = BiometricAuthService.BiometricType.TOUCH_ID;
            case "3" -> type = BiometricAuthService.BiometricType.FINGERPRINT;
            case "4" -> type = BiometricAuthService.BiometricType.IRIS;
            default -> {
                System.out.println("❌ Invalid choice. Defaulting to Face ID.");
                type = BiometricAuthService.BiometricType.FACE_ID;
            }
        }

        String deviceId = "DEVICE_" + System.currentTimeMillis();

        BiometricAuthService.BiometricCredential credential =
                service.enrollBiometric(user.userId, deviceId, type);

        if (credential != null) {
            System.out.println("\n✅ BIOMETRIC ENROLLED SUCCESSFULLY!");
            System.out.println("\n📱 Credential Information:");
            System.out.println("   • Credential ID: " + credential.credentialId);
            System.out.println("   • Type: " + credential.type);
            System.out.println("   • Device ID: " + credential.deviceId);
            System.out.println("   • Registered: " + new java.util.Date(credential.registeredAt));
        } else {
            System.out.println("❌ Failed to enroll biometric.");
        }
    }

    private static void stopAllServers() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🛑 STOPPING ALL SERVERS");
        System.out.println("=".repeat(60));

        if (faceIdServer != null) {
            faceIdServer.stop();
            faceIdServer = null;
            System.out.println("✅ Face ID server stopped.");
        }

        if (qrServer != null) {
            qrServer.stop();
            qrServer = null;
            System.out.println("✅ QR Code server stopped.");
        }

        System.out.println("\nAll servers stopped.");
    }
}