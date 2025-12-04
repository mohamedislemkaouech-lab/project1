// File: src/main/java/org/example/QRCodeWebServer.java
package org.example;

import io.javalin.Javalin;
import qrcode.QRAuthService;
import qrcode.QRAuthService.User;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Web Server for QR Code Authentication
 * Simplified version that shows ONLY the confirmation page
 */
public class QRCodeWebServer {

    private final Javalin app;
    private final QRAuthService authService;
    private final int port;

    public QRCodeWebServer(int port, QRAuthService authService) {
        this.port = port;
        this.authService = authService;
        this.app = createJavalinApp();
    }

    private Javalin createJavalinApp() {
        return Javalin.create(config -> {
            // No static files needed
        });
    }

    private void setupRoutes(Javalin javalin) {
        // Home page - shows login options
        javalin.get("/", ctx -> {
            String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>QR Auth Demo</title>
                    <style>
                        body { font-family: Arial, sans-serif; margin: 0; padding: 20px; background: #f5f5f5; }
                        .container { max-width: 800px; margin: 0 auto; background: white; padding: 30px; border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
                        .header { text-align: center; margin-bottom: 30px; }
                        .button { display: inline-block; padding: 12px 24px; background: #007bff; color: white; text-decoration: none; border-radius: 5px; margin: 10px; font-size: 16px; }
                        .button:hover { background: #0056b3; }
                        .feature-list { margin: 20px 0; }
                        .feature { margin: 10px 0; padding: 10px; background: #f8f9fa; border-radius: 5px; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h1>🔐 QR Code Authentication</h1>
                            <p>Experience passwordless login with QR codes</p>
                        </div>

                        <div style="text-align: center;">
                            <a href="/generate-login" class="button">Generate Login QR Code</a>
                            <a href="/users" class="button">View All Users</a>
                        </div>

                        <div class="feature-list">
                            <h3>How it works:</h3>
                            <div class="feature">
                                <strong>1. Click Generate QR Code</strong> - Creates a login session
                            </div>
                            <div class="feature">
                                <strong>2. Confirm Login</strong> - Authorize the login on your device
                            </div>
                            <div class="feature">
                                <strong>3. Automatic Access</strong> - You're logged in without typing a password!
                            </div>
                        </div>

                        <div style="margin-top: 30px; padding: 20px; background: #e7f3ff; border-radius: 5px;">
                            <h4>💡 No Passwords Required!</h4>
                            <p>This demo shows how you can authenticate users without them ever typing a password.</p>
                        </div>
                    </div>
                </body>
                </html>
                """;
            ctx.html(html);
        });

        // Generate QR code for login - DIRECTLY SHOWS CONFIRMATION PAGE
        javalin.get("/generate-login", ctx -> {
            try {
                // Generate QR code data
                QRAuthService.QRAuthData qrData = authService.generateLoginQR();

                // Get the first user (or create default)
                List<User> allUsers = authService.getAllUsers();
                User user;
                if (allUsers.isEmpty()) {
                    // Create default users if none exist
                    user = authService.registerUser("alice@example.com", "Alice Smith");
                    authService.registerUser("bob@example.com", "Bob Johnson");
                    authService.registerUser("charlie@example.com", "Charlie Brown");
                } else {
                    user = allUsers.get(0); // Use first user
                }

                // Auto-scan the QR code
                QRAuthService.AuthSession scannedSession = authService.scanQRCode(qrData.token, "DIRECT_SCAN");

                // Show the confirmation page immediately
                String html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta charset="UTF-8">
                        <meta name="viewport" content="width=device-width, initial-scale=1.0">
                        <title>Confirm Login</title>
                        <style>
                            body { 
                                font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; 
                                margin: 0; 
                                padding: 20px; 
                                background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%);
                                min-height: 100vh;
                                color: white;
                                text-align: center;
                            }
                            .container { 
                                max-width: 500px; 
                                margin: 50px auto; 
                                background: rgba(255, 255, 255, 0.1);
                                padding: 40px; 
                                border-radius: 20px;
                                backdrop-filter: blur(10px);
                            }
                            .user-card {
                                background: rgba(255, 255, 255, 0.2);
                                padding: 30px;
                                border-radius: 15px;
                                margin: 30px 0;
                                text-align: center;
                            }
                            .user-card h2 {
                                margin: 0 0 10px 0;
                                font-size: 24px;
                            }
                            .user-card p {
                                margin: 5px 0;
                                font-size: 16px;
                            }
                            .confirm-btn {
                                padding: 18px 50px;
                                background: #4CAF50; 
                                color: white;
                                border: none;
                                border-radius: 12px;
                                font-size: 20px;
                                font-weight: bold;
                                cursor: pointer;
                                margin: 20px 0;
                                width: 100%%;
                                transition: all 0.3s;
                            }
                            .confirm-btn:hover {
                                background: #45a049;
                                transform: translateY(-2px);
                                box-shadow: 0 5px 15px rgba(0,0,0,0.2);
                            }
                            .confirm-btn:disabled {
                                background: #6c757d;
                                cursor: not-allowed;
                                transform: none;
                                box-shadow: none;
                            }
                            .cancel-btn {
                                padding: 14px 40px;
                                background: #dc3545;
                                color: white;
                                border: none;
                                border-radius: 10px;
                                font-size: 16px;
                                cursor: pointer;
                                margin: 10px;
                                transition: all 0.3s;
                            }
                            .cancel-btn:hover {
                                background: #c82333;
                                transform: translateY(-2px);
                            }
                            .status {
                                margin: 20px 0;
                                padding: 20px;
                                border-radius: 10px;
                                background: rgba(255, 255, 255, 0.2);
                                font-size: 16px;
                                min-height: 60px;
                                display: flex;
                                align-items: center;
                                justify-content: center;
                            }
                            .status.success {
                                background: rgba(76, 175, 80, 0.3);
                            }
                            .status.error {
                                background: rgba(220, 53, 69, 0.3);
                            }
                            .session-info {
                                margin-top: 30px;
                                padding: 15px;
                                background: rgba(255, 255, 255, 0.1);
                                border-radius: 10px;
                                font-size: 14px;
                                opacity: 0.8;
                            }
                            .session-info code {
                                font-family: monospace;
                                background: rgba(0,0,0,0.2);
                                padding: 2px 6px;
                                border-radius: 4px;
                            }
                        </style>
                    </head>
                    <body>
                        <div class="container">
                            <h1 style="font-size: 28px; margin-bottom: 10px;">🔐 Login Request</h1>
                            <p style="font-size: 16px; opacity: 0.9; margin-bottom: 20px;">A login attempt was initiated on your desktop</p>
                            
                            <div class="user-card">
                                <h2>%s</h2>
                                <p>%s</p>
                                <p style="margin-top: 15px; font-size: 14px; opacity: 0.9;">Click Confirm to authorize this login</p>
                            </div>
                            
                            <div class="status" id="status">
                                Ready to confirm login...
                            </div>
                            
                            <div style="display: flex; gap: 15px; margin-top: 20px;">
                                <button onclick="confirmLogin()" class="confirm-btn" id="confirmBtn">
                                    ✅ Yes, Confirm Login
                                </button>
                                
                                <button onclick="cancelLogin()" class="cancel-btn" id="cancelBtn">
                                    ❌ No, Cancel
                                </button>
                            </div>
                            
                            <div class="session-info">
                                <p>Session ID: <code>%s</code></p>
                                <p>Token: <code>%s</code></p>
                            </div>
                        </div>
                        
                        <script>
                            const token = '%s';
                            const email = '%s';
                            const sessionId = '%s';
                            
                            async function confirmLogin() {
                                const status = document.getElementById('status');
                                const confirmBtn = document.getElementById('confirmBtn');
                                const cancelBtn = document.getElementById('cancelBtn');
                                
                                // Update UI
                                status.textContent = 'Confirming login...';
                                status.className = 'status';
                                confirmBtn.disabled = true;
                                cancelBtn.disabled = true;
                                confirmBtn.textContent = '⏳ Confirming...';
                                
                                try {
                                    // Send confirmation request
                                    const response = await fetch('/confirm-login-direct', {
                                        method: 'POST',
                                        headers: {
                                            'Content-Type': 'application/x-www-form-urlencoded',
                                        },
                                        body: new URLSearchParams({
                                            token: token,
                                            email: email,
                                            deviceId: 'DIRECT_CONFIRM'
                                        })
                                    });
                                    
                                    const result = await response.text();
                                    
                                    if (result === 'SUCCESS') {
                                        // Success
                                        status.textContent = '✅ Login confirmed successfully!';
                                        status.className = 'status success';
                                        confirmBtn.style.display = 'none';
                                        cancelBtn.textContent = 'Close Window';
                                        cancelBtn.onclick = () => window.close();
                                        
                                        // Auto-close after 3 seconds
                                        setTimeout(() => {
                                            window.close();
                                        }, 3000);
                                        
                                        // Update desktop status (if desktop is open)
                                        try {
                                            fetch('/check-auth/' + sessionId);
                                        } catch (e) {
                                            // Ignore if desktop not polling
                                        }
                                    } else {
                                        // Failure
                                        status.textContent = '❌ Login failed. Please try again.';
                                        status.className = 'status error';
                                        confirmBtn.disabled = false;
                                        cancelBtn.disabled = false;
                                        confirmBtn.textContent = '✅ Yes, Confirm Login';
                                    }
                                } catch (error) {
                                    status.textContent = '❌ Error: ' + error.message;
                                    status.className = 'status error';
                                    confirmBtn.disabled = false;
                                    cancelBtn.disabled = false;
                                    confirmBtn.textContent = '✅ Yes, Confirm Login';
                                }
                            }
                            
                            function cancelLogin() {
                                window.close();
                            }
                            
                            // Auto-confirm after 5 seconds (optional)
                            // setTimeout(() => {
                            //     confirmLogin();
                            // }, 5000);
                        </script>
                    </body>
                    </html>
                    """.formatted(
                        user.displayName,
                        user.email,
                        qrData.sessionId.length() > 10 ? qrData.sessionId.substring(0, 10) + "..." : qrData.sessionId,
                        qrData.token.length() > 10 ? qrData.token.substring(0, 10) + "..." : qrData.token,
                        qrData.token,
                        user.email,
                        qrData.sessionId
                );

                ctx.html(html);

            } catch (Exception e) {
                String errorHtml = """
                    <!DOCTYPE html>
                    <html>
                    <head><title>Error</title></head>
                    <body style="font-family: Arial; padding: 50px; text-align: center;">
                        <h1 style="color: #dc3545;">❌ Error</h1>
                        <p>%s</p>
                        <a href="/" style="color: #007bff;">Back to home</a>
                    </body>
                    </html>
                    """.formatted(e.getMessage());
                ctx.html(errorHtml);
            }
        });

        // Direct confirmation endpoint for one-page flow
        javalin.post("/confirm-login-direct", ctx -> {
            String token = ctx.formParam("token");
            String email = ctx.formParam("email");
            String deviceId = ctx.formParam("deviceId");

            if (token == null || email == null) {
                ctx.result("ERROR: Missing parameters");
                return;
            }

            try {
                User user = authService.confirmLogin(token, deviceId != null ? deviceId : "DIRECT_CONFIRM", email);

                if (user != null) {
                    ctx.result("SUCCESS");
                } else {
                    ctx.result("ERROR: Login failed");
                }
            } catch (Exception e) {
                ctx.result("ERROR: " + e.getMessage());
            }
        });

        // Check authentication status (for polling from desktop)
        javalin.get("/check-auth/{sessionId}", ctx -> {
            String sessionId = ctx.pathParam("sessionId");
            User user = authService.checkAuthenticationStatus(sessionId);

            Map<String, Object> response = new HashMap<>();
            if (user != null) {
                response.put("authenticated", true);
                response.put("user", user);
                response.put("sessionId", sessionId);
                response.put("message", "User " + user.displayName + " authenticated successfully");
            } else {
                response.put("authenticated", false);
                QRAuthService.SessionStatus status = authService.getSessionStatus(sessionId);
                response.put("status", status != null ? status.toString() : "UNKNOWN");
                response.put("message", "Waiting for authentication...");
            }

            ctx.json(response);
        });

        // Dashboard for authenticated users
        javalin.get("/dashboard", ctx -> {
            String sessionId = ctx.queryParam("sessionId");

            if (sessionId != null) {
                User user = authService.checkAuthenticationStatus(sessionId);
                if (user != null) {
                    String html = """
                        <!DOCTYPE html>
                        <html>
                        <head>
                            <meta charset="UTF-8">
                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                            <title>Dashboard</title>
                            <style>
                                body { font-family: Arial, sans-serif; margin: 0; padding: 20px; background: #f5f5f5; }
                                .container { max-width: 800px; margin: 0 auto; background: white; padding: 30px; border-radius: 10px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }
                                .welcome { background: #d4edda; padding: 20px; border-radius: 5px; margin-bottom: 20px; text-align: center; }
                                .button { display: inline-block; padding: 10px 20px; background: #007bff; color: white; text-decoration: none; border-radius: 5px; margin: 5px; }
                                .button.logout { background: #dc3545; }
                                .user-info { margin: 20px 0; padding: 20px; background: #f8f9fa; border-radius: 5px; }
                            </style>
                        </head>
                        <body>
                            <div class="container">
                                <div class="welcome">
                                    <h1 style="color: #155724;">🎉 Welcome, %s!</h1>
                                    <p style="color: #0c5460;">You have successfully logged in using QR code authentication.</p>
                                </div>

                                <div class="user-info">
                                    <h3>Account Information</h3>
                                    <p><strong>User ID:</strong> %s</p>
                                    <p><strong>Email:</strong> %s</p>
                                    <p><strong>Login Time:</strong> Just now</p>
                                </div>

                                <div style="margin-top: 30px;">
                                    <h3>What's Next?</h3>
                                    <ul>
                                        <li>Access your personalized dashboard</li>
                                        <li>View secure content</li>
                                        <li>Manage your account settings</li>
                                    </ul>
                                </div>

                                <div style="margin-top: 40px; text-align: center;">
                                    <a href="/generate-login" class="button">Generate New Login</a>
                                    <a href="/" class="button logout">Logout</a>
                                </div>
                            </div>
                        </body>
                        </html>
                        """.formatted(user.displayName, user.userId, user.email);
                    ctx.html(html);
                    return;
                }
            }

            // Not authenticated, redirect to home
            ctx.redirect("/");
        });

        // Test endpoint to see all users
        javalin.get("/users", ctx -> {
            StringBuilder html = new StringBuilder("""
                <!DOCTYPE html>
                <html>
                <head>
                    <title>All Users</title>
                    <style>
                        body { font-family: Arial, sans-serif; margin: 20px; }
                        .user { padding: 15px; margin: 10px 0; background: #f8f9fa; border-radius: 8px; border-left: 4px solid #007bff; }
                        .user-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
                        .user-count { background: #007bff; color: white; padding: 8px 15px; border-radius: 20px; font-weight: bold; }
                    </style>
                </head>
                <body>
                    <div class="user-header">
                        <h1>Registered Users</h1>
                        <a href="/" style="text-decoration: none; color: #007bff; font-size: 16px;">← Back to Home</a>
                    </div>
                """);

            List<User> users = authService.getAllUsers();

            html.append(String.format("""
                <div style="margin: 20px 0;">
                    <span class="user-count">%d Users</span>
                </div>
                """, users.size()));

            for (User user : users) {
                html.append(String.format("""
                    <div class="user">
                        <strong style="font-size: 18px;">%s</strong><br>
                        <span style="color: #666;">%s</span><br>
                        <small style="color: #888;">ID: %s | Created: %s</small>
                    </div>
                    """,
                        user.displayName,
                        user.email,
                        user.userId,
                        new java.util.Date(user.createdAt)
                ));
            }

            html.append("""
                    <div style="margin-top: 30px;">
                        <a href="/generate-login" style="padding: 12px 24px; background: #28a745; color: white; text-decoration: none; border-radius: 6px; font-size: 16px;">
                            ➕ Generate Login Session
                        </a>
                    </div>
                </body>
                </html>
                """);

            ctx.html(html.toString());
        });
    }

    public void start() {
        setupRoutes(app);

        try {
            app.start(port);
            System.out.println("\n" + "=".repeat(60));
            System.out.println("🚀 QR CODE AUTHENTICATION SERVER");
            System.out.println("=".repeat(60));
            System.out.println("\n🌐 Server running on:");
            System.out.println("   http://localhost:" + port);
            System.out.println("\n📋 Available pages:");
            System.out.println("   • /              - Home page");
            System.out.println("   • /generate-login - Direct confirmation page");
            System.out.println("   • /users         - View all users");
            System.out.println("   • /dashboard     - User dashboard");
            System.out.println("\n💡 Click 'Generate Login QR Code' to start!");
            System.out.println("=".repeat(60));

        } catch (Exception e) {
            // If port is busy, try alternative port
            if (e.getMessage().contains("Port already in use") || e.getMessage().contains("Address already in use")) {
                System.out.println("⚠️  Port " + port + " is busy. Trying alternative port 8081...");
                try {
                    app.stop();
                    Javalin newApp = Javalin.create();
                    setupRoutes(newApp);
                    newApp.start(8081);
                    System.out.println("🚀 Server started on http://localhost:8081");
                } catch (Exception ex) {
                    System.out.println("❌ Failed to start server: " + ex.getMessage());
                }
            } else {
                System.out.println("❌ Failed to start server: " + e.getMessage());
            }
        }
    }

    public void stop() {
        app.stop();
    }

    public static void main(String[] args) {
        QRAuthService authService = new QRAuthService("http://localhost:8080");
        QRCodeWebServer server = new QRCodeWebServer(8080, authService);
        server.start();

        // Keep server running
        System.out.println("\nPress Enter to stop the server...");
        try {
            System.in.read();
        } catch (Exception e) {
            e.printStackTrace();
        }

        server.stop();
        System.out.println("Server stopped.");
    }
}