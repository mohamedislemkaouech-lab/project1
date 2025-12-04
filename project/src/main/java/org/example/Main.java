package org.example;

import qrcode.QRAuthService;
import qrcode.QRAuthService.User;
import qrcode.QRAuthService.QRAuthData;
import qrcode.QRCodeGenerator;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

public class Main {

    private static String SERVER_URL;
    private static final Scanner scanner = new Scanner(System.in);
    private static String localIp;
    private static QRCodeWebServer webServer = null;

    public static void main(String[] args) {
        printHeader();

        try {
            // Detect local IP
            localIp = getLocalIP();
            SERVER_URL = "http://" + localIp + ":8080";

            System.out.println("📡 Detected IP: " + localIp);
            System.out.println("🌐 Server URL: " + SERVER_URL);
            System.out.println();

            // Initialize services
            QRAuthService authService = new QRAuthService(SERVER_URL);
            QRCodeGenerator generator = new QRCodeGenerator();

            showAvailableUsers(authService);
            printNetworkInfo();

            boolean running = true;

            while (running) {
                printMenu();
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1" -> startOrStopWebServer(authService);
                    case "2" -> generateQRCodeForLogin(authService, generator);
                    case "3" -> generatePersonalQRCode(authService, generator);
                    case "4" -> generateMobileTestQR(generator);
                    case "5" -> showAllUsers(authService);
                    case "6" -> registerNewUser(authService);
                    case "7" -> testQRCodeScanning();
                    case "8" -> cleanupSessions(authService);
                    case "9" -> checkServerStatus();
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
        System.out.println("╔═══════════════════════════════════════════════════════╗");
        System.out.println("║       QR CODE AUTHENTICATION SYSTEM                  ║");
        System.out.println("║       Passwordless Login with Mobile QR              ║");
        System.out.println("╚═══════════════════════════════════════════════════════╝");
        System.out.println();
    }

    private static void printNetworkInfo() {
        System.out.println("📡 NETWORK INFORMATION:");
        System.out.println("   Your IP: " + localIp);
        System.out.println("   On phone, visit: http://" + localIp + ":8080");
        System.out.println("   Make sure phone is on same WiFi");
        System.out.println();
    }

    private static String getLocalIP() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp()) continue;

                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr.isSiteLocalAddress() && addr.getHostAddress().contains(".")) {
                        return addr.getHostAddress();
                    }
                }
            }
            return "192.168.1.100";
        } catch (Exception e) {
            return "192.168.1.100";
        }
    }

    private static void showAvailableUsers(QRAuthService authService) {
        System.out.println("📋 Available Users:");
        List<User> users = authService.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("   No users found. Use option 6 to register users.");
        } else {
            for (User user : users) {
                System.out.println("   • " + user.displayName + " (" + user.email + ")");
            }
        }
        System.out.println();
    }

    private static void printMenu() {
        System.out.println("\n┌──────────────────────────────────────────────────────┐");
        System.out.println("│                  MAIN MENU                           │");
        System.out.println("├──────────────────────────────────────────────────────┤");

        if (webServer != null) {
            System.out.println("│  🟢 WEB SERVER ACTIVE at http://" + localIp + ":8080  │");
            System.out.println("├──────────────────────────────────────────────────────┤");
        }

        System.out.println("│  1. " + (webServer != null ? "🔴 Stop Web Server" : "🟢 Start Web Server") + "    │");
        System.out.println("│  2. 🎯 Generate Login QR Code                       │");
        System.out.println("│  3. 👤 Generate Personal QR Code                    │");
        System.out.println("│  4. 📱 Generate Mobile Test QR Codes                │");
        System.out.println("│  5. 👥 Show All Users                              │");
        System.out.println("│  6. ➕ Register New User                            │");
        System.out.println("│  7. 🔍 Test QR Code Scanning                       │");
        System.out.println("│  8. 🧹 Cleanup Expired Sessions                     │");
        System.out.println("│  9. 📊 Check Server Status                          │");
        System.out.println("│  0. ❌ Exit                                         │");
        System.out.println("└──────────────────────────────────────────────────────┘");
        System.out.print("\nChoice: ");
    }

    /**
     * Option 1: Start/Stop Web Server
     */
    private static void startOrStopWebServer(QRAuthService authService) {
        if (webServer != null) {
            System.out.println("\n" + "=".repeat(60));
            System.out.println("🛑 STOPPING WEB SERVER");
            System.out.println("=".repeat(60));

            webServer.stop();
            webServer = null;
            System.out.println("✅ Web server stopped.");
        } else {
            System.out.println("\n" + "=".repeat(60));
            System.out.println("🚀 STARTING WEB SERVER");
            System.out.println("=".repeat(60));

            try {
                webServer = new QRCodeWebServer(8080, authService);
                webServer.start();

                System.out.println("\n✅ WEB SERVER IS NOW RUNNING!");
                System.out.println("\n📱 IMPORTANT - ACTIVE SERVER:");
                System.out.println("   • The server continues running");
                System.out.println("   • Your phone can now scan QR codes");
                System.out.println("   • Visit: http://" + localIp + ":8080");
                System.out.println("\n💡 To stop the server, choose option 1 again.");

            } catch (Exception e) {
                System.err.println("❌ Error starting web server: " + e.getMessage());
                webServer = null;
            }
        }
    }

    /**
     * Option 2: Generate QR Code for Login
     */
    /**
     * Option 2: Generate QR Code for Login
     */
    private static void generateQRCodeForLogin(QRAuthService authService, QRCodeGenerator generator) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🎯 GENERATE LOGIN QR CODE");
        System.out.println("=".repeat(60));

        if (webServer == null) {
            System.out.println("\n⚠️  Web server is not started!");
            System.out.println("   Start the server first (option 1) to generate functional QR codes.");
            return;
        }

        try {
            System.out.println("\nSelect user for login:");
            List<User> users = authService.getAllUsers();

            if (users.isEmpty()) {
                System.out.println("No users found. Please register a user first (option 6).");
                return;
            }

            for (int i = 0; i < users.size(); i++) {
                System.out.println("  " + (i + 1) + ". " + users.get(i).displayName + " (" + users.get(i).email + ")");
            }
            System.out.print("\nSelect user (1-" + users.size() + "): ");

            int userChoice;
            try {
                userChoice = Integer.parseInt(scanner.nextLine()) - 1;
            } catch (NumberFormatException e) {
                System.out.println("❌ Please enter a valid number.");
                return;
            }

            if (userChoice < 0 || userChoice >= users.size()) {
                System.out.println("❌ Invalid selection. Please choose between 1 and " + users.size());
                return;
            }

            User selectedUser = users.get(userChoice);

            // Generate auth session - this now includes the user's email
            String authUrl = authService.generateAuthSession(selectedUser.email);

            // Add the email parameter to the URL for auto-login
            String encodedEmail = java.net.URLEncoder.encode(selectedUser.email, "UTF-8");
            authUrl += "&email=" + encodedEmail;

            // Generate the QR code image
            String filename = selectedUser.email.split("@")[0] + "-login-qr.png";
            generator.generateQRCodeToFile(authUrl, filename);

            System.out.println("\n✅ QR CODE GENERATED: " + filename);
            System.out.println("\n🌐 Your login URL (with auto-login for " + selectedUser.email + "):");
            System.out.println(authUrl);
            System.out.println("\n📱 ON YOUR PHONE:");
            System.out.println("1. Transfer " + filename + " to your phone");
            System.out.println("2. Open image in gallery");
            System.out.println("3. Scan with camera");
            System.out.println("4. Click the link to confirm login");

            System.out.println("\n💡 This QR code will automatically log in as: " + selectedUser.displayName);

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }    /**
     * Option 3: Generate Personal QR Code
     */
    private static void generatePersonalQRCode(QRAuthService authService, QRCodeGenerator generator) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("👤 GENERATE PERSONAL QR CODE");
        System.out.println("=".repeat(60));

        try {
            System.out.print("\nEnter YOUR email: ");
            String myEmail = scanner.nextLine().trim();

            // Verify/create account
            User myUser = authService.getUserByEmail(myEmail);
            if (myUser == null) {
                System.out.print("Your name: ");
                String displayName = scanner.nextLine().trim();
                myUser = authService.registerUser(myEmail, displayName);
                System.out.println("✅ New account created!");
            }

            System.out.println("\n👤 Your account: " + myUser.displayName);

            // Generate auth session URL
            String authUrl = authService.generateAuthSession(myEmail);

            // Generate the QR code
            String filename = myEmail.split("@")[0] + "-personal-qr.png";
            generator.generateQRCodeToFile(authUrl, filename);

            System.out.println("\n✅ QR CODE GENERATED: " + filename);
            System.out.println("\n🌐 Your personal URL:");
            System.out.println(authUrl);

            if (webServer != null) {
                System.out.println("\n✅ READY TO SCAN!");
            } else {
                System.out.println("\n⚠️  SERVER INACTIVE - Start server (option 1) before scanning.");
            }

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
        }
    }

    /**
     * Option 4: Generate Mobile Test QR Codes
     */
    private static void generateMobileTestQR(QRCodeGenerator generator) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("📱 GENERATE MOBILE TEST QR CODES");
        System.out.println("=".repeat(60));

        try {
            System.out.println("\n📱 Generating test QR codes for mobile...");

            // QR 1: Google (for testing scanning works)
            generator.generateQRCodeToFile("https://www.google.com", "mobile-test-google.png");
            System.out.println("✅ QR 1: mobile-test-google.png (opens Google)");

            // QR 2: Your server
            if (webServer != null) {
                String serverUrl = "http://" + localIp + ":8080";
                generator.generateQRCodeToFile(serverUrl, "mobile-test-server.png");
                System.out.println("✅ QR 2: mobile-test-server.png (opens your server)");
            }

            System.out.println("\n✅ Test QR codes generated!");
            System.out.println("\n📱 To test on phone:");
            System.out.println("1. Transfer .png files to phone");
            System.out.println("2. Open image in gallery");
            System.out.println("3. Scan with camera app");
            System.out.println("4. Click the link");

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
        }
    }

    /**
     * Option 5: Show All Users
     */
    private static void showAllUsers(QRAuthService authService) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("👥 ALL USERS");
        System.out.println("=".repeat(60));

        List<User> users = authService.getAllUsers();

        if (users.isEmpty()) {
            System.out.println("No users registered.");
        } else {
            System.out.println("\nTotal: " + users.size() + " users");
            for (User user : users) {
                System.out.println("\n─ " + user.displayName + " ─");
                System.out.println("  Email: " + user.email);
                System.out.println("  ID: " + user.userId);
            }
        }
    }

    /**
     * Option 6: Register New User
     */
    private static void registerNewUser(QRAuthService authService) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("➕ REGISTER NEW USER");
        System.out.println("=".repeat(60));

        try {
            System.out.print("\nEnter email: ");
            String email = scanner.nextLine().trim();

            System.out.print("Enter display name: ");
            String displayName = scanner.nextLine().trim();

            User newUser = authService.registerUser(email, displayName);

            if (newUser != null) {
                System.out.println("\n✅ User registered!");
                System.out.println("   ID: " + newUser.userId);
                System.out.println("   Name: " + newUser.displayName);
                System.out.println("   Email: " + newUser.email);
            }

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
        }
    }

    /**
     * Option 7: Test QR Code Scanning
     */
    private static void testQRCodeScanning() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🔍 TEST QR CODE SCANNING");
        System.out.println("=".repeat(60));

        System.out.println("\n⚠️  Note: QR code scanning requires additional setup.");
        System.out.println("Please use the QRCodeScanner class separately for scanning tests.");
        System.out.println("\nTo test scanning:");
        System.out.println("1. Generate a QR code first (options 2, 3, or 4)");
        System.out.println("2. Use the QRCodeScanner class to scan it");
    }

    /**
     * Option 8: Cleanup Expired Sessions
     */
    private static void cleanupSessions(QRAuthService authService) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🧹 CLEANUP EXPIRED SESSIONS");
        System.out.println("=".repeat(60));

        authService.cleanupExpiredSessions();
        System.out.println("✓ Cleanup completed");
    }

    /**
     * Option 9: Check Server Status
     */
    private static void checkServerStatus() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("📊 SERVER STATUS");
        System.out.println("=".repeat(60));

        if (webServer != null) {
            System.out.println("\n🟢 WEB SERVER IS RUNNING");
            System.out.println("   URL: http://" + localIp + ":8080");
            System.out.println("   Port: 8080");
            System.out.println("\n📱 On your phone:");
            System.out.println("   Visit: http://" + localIp + ":8080");
        } else {
            System.out.println("\n🔴 WEB SERVER IS STOPPED");
            System.out.println("   Start it with option 1 to scan QR codes");
        }
    }

    /**
     * Stop all servers before quitting
     */
    private static void stopAllServers() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🛑 STOPPING ALL SERVERS");
        System.out.println("=".repeat(60));

        if (webServer != null) {
            webServer.stop();
            System.out.println("✅ Web server stopped.");
        }

        System.out.println("All servers stopped.");
    }
}