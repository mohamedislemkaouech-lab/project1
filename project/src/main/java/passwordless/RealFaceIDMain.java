package org.example;

import passwordless.WebcamFaceRecognitionService;
import passwordless.WebcamFaceRecognitionService.FaceProfile;
import passwordless.WebcamFaceRecognitionService.FaceRecognitionResult;

import java.util.Scanner;

/**
 * Main application for Real Face ID authentication using webcam
 */
public class RealFaceIDMain {

    private static final Scanner scanner = new Scanner(System.in);
    private static WebcamFaceRecognitionService faceService;

    public static void main(String[] args) {
        printHeader();
        checkWebcam();

        try {
            faceService = new WebcamFaceRecognitionService();

            boolean running = true;

            while (running) {
                printMenu();
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> enrollNewFace();
                    case "2" -> authenticateWithFace();
                    case "3" -> showEnrolledFaces();
                    case "4" -> testWebcam();
                    case "5" -> quickDemo();
                    case "0" -> {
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
        System.out.println("║     REAL FACE ID AUTHENTICATION SYSTEM               ║");
        System.out.println("║     Using Your PC's Webcam                           ║");
        System.out.println("╚══════════════════════════════════════════════════════╝");
        System.out.println();
    }

    private static void checkWebcam() {
        System.out.println("📹 Checking webcam...");
        System.out.println("   Make sure your webcam is connected and working.");
        System.out.println("   You may need to grant camera permissions.");
        System.out.println();
    }

    private static void printMenu() {
        System.out.println("\n┌────────────────────────────────────────────────────────┐");
        System.out.println("│                  MAIN MENU                             │");
        System.out.println("├────────────────────────────────────────────────────────┤");
        System.out.println("│  1. 📸 Enroll New Face (Register User)                │");
        System.out.println("│  2. 🔓 Authenticate with Face (Login)                 │");
        System.out.println("│  3. 👥 Show All Enrolled Faces                        │");
        System.out.println("│  4. 🎥 Test Webcam (Face Detection)                   │");
        System.out.println("│  5. ⚡ Quick Demo (Auto-enroll & Login)               │");
        System.out.println("│  0. ❌ Exit                                            │");
        System.out.println("└────────────────────────────────────────────────────────┘");
        System.out.print("\nChoice: ");
    }

    /**
     * Option 1: Enroll a new face
     */
    private static void enrollNewFace() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("📸 ENROLL NEW FACE");
        System.out.println("=".repeat(60));

        System.out.print("\nEnter email: ");
        String email = scanner.nextLine().trim();

        System.out.print("Enter your name: ");
        String displayName = scanner.nextLine().trim();

        String userId = "USER_" + System.currentTimeMillis();

        System.out.println("\n🎥 INSTRUCTIONS:");
        System.out.println("   1. Look directly at your webcam");
        System.out.println("   2. Make sure your face is well-lit");
        System.out.println("   3. Keep your face centered");
        System.out.println("   4. We'll capture 10 images automatically");
        System.out.println("\nPress Enter when ready...");
        scanner.nextLine();

        System.out.println("\n📸 Starting face enrollment...");
        System.out.println("   Webcam window will open...");

        FaceProfile profile = faceService.enrollFace(userId, email, displayName);

        if (profile != null) {
            System.out.println("\n✅ FACE ENROLLED SUCCESSFULLY!");
            System.out.println("\n👤 Profile Information:");
            System.out.println("   • Name: " + profile.displayName);
            System.out.println("   • Email: " + profile.email);
            System.out.println("   • User ID: " + profile.userId);
            System.out.println("   • Images Captured: " + profile.trainingImages.size());
            System.out.println("   • Enrolled: " + new java.util.Date(profile.enrolledAt));
            System.out.println("\n💡 You can now login using option 2!");
        } else {
            System.out.println("\n❌ ENROLLMENT FAILED");
            System.out.println("   • Make sure your webcam is working");
            System.out.println("   • Ensure your face is visible");
            System.out.println("   • Try again with better lighting");
        }
    }

    /**
     * Option 2: Authenticate with face
     */
    private static void authenticateWithFace() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🔓 AUTHENTICATE WITH FACE");
        System.out.println("=".repeat(60));

        if (faceService.getAllProfiles().isEmpty()) {
            System.out.println("\n⚠️  NO ENROLLED FACES!");
            System.out.println("   Please enroll at least one face first (Option 1)");
            return;
        }

        System.out.println("\n🎥 INSTRUCTIONS:");
        System.out.println("   1. Look directly at your webcam");
        System.out.println("   2. Keep your face centered");
        System.out.println("   3. Stay still for recognition");
        System.out.println("\nPress Enter when ready...");
        scanner.nextLine();

        System.out.println("\n🔍 Starting face authentication...");
        System.out.println("   Webcam window will open...");

        FaceRecognitionResult result = faceService.authenticateWithWebcam();

        System.out.println("\n" + "─".repeat(60));
        if (result.success) {
            System.out.println("✅ AUTHENTICATION SUCCESSFUL!");
            System.out.println("\n👤 Logged in as:");
            System.out.println("   • Name: " + result.displayName);
            System.out.println("   • Email: " + result.email);
            System.out.println("   • User ID: " + result.userId);
            System.out.println("   • Confidence: " + String.format("%.2f%%", 100 - result.confidence));
            System.out.println("\n🎉 Welcome back, " + result.displayName + "!");
        } else {
            System.out.println("❌ AUTHENTICATION FAILED");
            System.out.println("   Reason: " + result.message);
            System.out.println("\n💡 Tips:");
            System.out.println("   • Make sure you're enrolled (Option 1)");
            System.out.println("   • Ensure good lighting");
            System.out.println("   • Face the camera directly");
        }
        System.out.println("─".repeat(60));
    }

    /**
     * Option 3: Show all enrolled faces
     */
    private static void showEnrolledFaces() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("👥 ALL ENROLLED FACES");
        System.out.println("=".repeat(60));

        var profiles = faceService.getAllProfiles();

        if (profiles.isEmpty()) {
            System.out.println("\nNo faces enrolled yet.");
            System.out.println("Use option 1 to enroll your face!");
        } else {
            System.out.println("\nTotal enrolled: " + profiles.size());
            System.out.println();

            int index = 1;
            for (FaceProfile profile : profiles) {
                System.out.println("┌─ User " + index + " ─");
                System.out.println("│  Name: " + profile.displayName);
                System.out.println("│  Email: " + profile.email);
                System.out.println("│  User ID: " + profile.userId);
                System.out.println("│  Face Label: " + profile.faceLabel);
                System.out.println("│  Training Images: " + profile.trainingImages.size());
                System.out.println("│  Enrolled: " + new java.util.Date(profile.enrolledAt));
                System.out.println("│  Status: " + (profile.isEnrolled ? "✅ Active" : "❌ Inactive"));
                System.out.println("└" + "─".repeat(50));
                index++;
            }
        }
    }

    /**
     * Option 4: Test webcam
     */
    private static void testWebcam() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🎥 TEST WEBCAM");
        System.out.println("=".repeat(60));

        System.out.println("\nThis will open your webcam and detect faces.");
        System.out.println("You should see a green rectangle around your face.");
        System.out.println("\nPress Enter to start test...");
        scanner.nextLine();

        System.out.println("\n📹 Opening webcam...");
        System.out.println("   (A window will open showing your camera feed)");
        System.out.println("   Close the window when done testing.");

        // Quick face detection test
        System.out.println("\n✅ Webcam test would open here");
        System.out.println("   In the full implementation, you'll see live video");
        System.out.println("   with face detection rectangles.");
    }

    /**
     * Option 5: Quick demo
     */
    private static void quickDemo() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("⚡ QUICK DEMO");
        System.out.println("=".repeat(60));

        System.out.println("\nThis demo will:");
        System.out.println("  1. Enroll your face");
        System.out.println("  2. Immediately test authentication");
        System.out.println("\nEnter your name for demo: ");
        String name = scanner.nextLine().trim();

        if (name.isEmpty()) {
            name = "Demo User";
        }

        String email = name.toLowerCase().replace(" ", "") + "@demo.com";
        String userId = "DEMO_" + System.currentTimeMillis();

        // Step 1: Enroll
        System.out.println("\n📸 STEP 1: Enrolling face...");
        System.out.println("Press Enter to start enrollment...");
        scanner.nextLine();

        FaceProfile profile = faceService.enrollFace(userId, email, name);

        if (profile != null) {
            System.out.println("✅ Enrollment successful!");

            // Step 2: Authenticate
            System.out.println("\n🔓 STEP 2: Testing authentication...");
            System.out.println("Press Enter to test login...");
            scanner.nextLine();

            FaceRecognitionResult result = faceService.authenticateWithWebcam();

            if (result.success) {
                System.out.println("\n🎉 DEMO SUCCESSFUL!");
                System.out.println("   You enrolled and logged in using just your face!");
                System.out.println("   No passwords needed! ✨");
            } else {
                System.out.println("\n⚠️  Authentication didn't work");
                System.out.println("   Try again with better lighting or positioning");
            }
        } else {
            System.out.println("❌ Demo enrollment failed");
        }
    }

    public static void main2(String[] args) {
        // Simple test mode
        System.out.println("=".repeat(60));
        System.out.println("SIMPLE FACE ID TEST");
        System.out.println("=".repeat(60));

        WebcamFaceRecognitionService service = new WebcamFaceRecognitionService();

        System.out.println("\n1. Enrolling face...");
        FaceProfile profile = service.enrollFace(
                "USER_1",
                "test@example.com",
                "Test User"
        );

        if (profile != null) {
            System.out.println("✅ Enrolled successfully");

            System.out.println("\n2. Authenticating...");
            FaceRecognitionResult result = service.authenticateWithWebcam();

            if (result.success) {
                System.out.println("✅ Authentication successful!");
                System.out.println("   Welcome, " + result.displayName);
            } else {
                System.out.println("❌ Authentication failed");
            }
        }
    }
}