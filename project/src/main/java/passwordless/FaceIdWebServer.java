package passwordless;

import io.javalin.Javalin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * Web Server for Face ID / Biometric Authentication
 * Provides web interface for passwordless biometric login
 */
public class FaceIdWebServer {

    private static final Logger logger = LoggerFactory.getLogger(FaceIdWebServer.class);
    private final Javalin app;
    private final BiometricAuthService authService;
    private final int port;

    public FaceIdWebServer(int port, BiometricAuthService authService) {
        this.port = port;
        this.authService = authService;
        this.app = Javalin.create();
        setupRoutes();
    }

    private void setupRoutes() {
        // Home page - Face ID login
        app.get("/", ctx -> {
            String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Face ID Login</title>
                    <style>
                        * { margin: 0; padding: 0; box-sizing: border-box; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                            min-height: 100vh;
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            padding: 20px;
                        }
                        .container {
                            background: white;
                            border-radius: 20px;
                            padding: 40px;
                            max-width: 450px;
                            width: 100%;
                            box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
                        }
                        .header {
                            text-align: center;
                            margin-bottom: 30px;
                        }
                        .face-icon {
                            font-size: 80px;
                            margin-bottom: 20px;
                        }
                        h1 {
                            color: #333;
                            font-size: 28px;
                            margin-bottom: 10px;
                        }
                        .subtitle {
                            color: #666;
                            font-size: 14px;
                        }
                        .user-select {
                            margin: 20px 0;
                        }
                        .user-option {
                            padding: 15px;
                            margin: 10px 0;
                            border: 2px solid #e0e0e0;
                            border-radius: 10px;
                            cursor: pointer;
                            transition: all 0.3s;
                            display: flex;
                            align-items: center;
                        }
                        .user-option:hover {
                            border-color: #667eea;
                            background: #f8f9fa;
                        }
                        .user-option.selected {
                            border-color: #667eea;
                            background: #e7f3ff;
                        }
                        .user-avatar {
                            width: 50px;
                            height: 50px;
                            border-radius: 50%;
                            background: linear-gradient(135deg, #667eea, #764ba2);
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            font-size: 24px;
                            margin-right: 15px;
                        }
                        .user-info {
                            flex: 1;
                        }
                        .user-name {
                            font-weight: 600;
                            color: #333;
                        }
                        .user-email {
                            font-size: 12px;
                            color: #666;
                        }
                        .biometric-badge {
                            background: #4CAF50;
                            color: white;
                            padding: 3px 8px;
                            border-radius: 12px;
                            font-size: 11px;
                        }
                        .auth-button {
                            width: 100%;
                            padding: 15px;
                            background: linear-gradient(135deg, #667eea, #764ba2);
                            color: white;
                            border: none;
                            border-radius: 10px;
                            font-size: 16px;
                            font-weight: 600;
                            cursor: pointer;
                            margin-top: 20px;
                            transition: transform 0.2s;
                        }
                        .auth-button:hover {
                            transform: translateY(-2px);
                        }
                        .auth-button:disabled {
                            background: #ccc;
                            cursor: not-allowed;
                            transform: none;
                        }
                        .status-message {
                            margin-top: 20px;
                            padding: 15px;
                            border-radius: 10px;
                            text-align: center;
                            display: none;
                        }
                        .status-message.success {
                            background: #d4edda;
                            color: #155724;
                            border: 1px solid #c3e6cb;
                        }
                        .status-message.error {
                            background: #f8d7da;
                            color: #721c24;
                            border: 1px solid #f5c6cb;
                        }
                        .status-message.info {
                            background: #d1ecf1;
                            color: #0c5460;
                            border: 1px solid #bee5eb;
                        }
                        .loader {
                            border: 3px solid #f3f3f3;
                            border-top: 3px solid #667eea;
                            border-radius: 50%;
                            width: 40px;
                            height: 40px;
                            animation: spin 1s linear infinite;
                            margin: 20px auto;
                            display: none;
                        }
                        @keyframes spin {
                            0% { transform: rotate(0deg); }
                            100% { transform: rotate(360deg); }
                        }
                        .features {
                            margin-top: 30px;
                            padding-top: 20px;
                            border-top: 1px solid #e0e0e0;
                        }
                        .feature {
                            display: flex;
                            align-items: center;
                            margin: 10px 0;
                            font-size: 14px;
                            color: #666;
                        }
                        .feature-icon {
                            margin-right: 10px;
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <div class="face-icon">👤</div>
                            <h1>Face ID Login</h1>
                            <p class="subtitle">Secure passwordless authentication</p>
                        </div>

                        <div class="user-select" id="userSelect">
                            <div class="user-option" onclick="selectUser('alice@example.com', 'Alice Tester', true)">
                                <div class="user-avatar">👩</div>
                                <div class="user-info">
                                    <div class="user-name">Alice Tester</div>
                                    <div class="user-email">alice@example.com</div>
                                </div>
                                <span class="biometric-badge">Face ID</span>
                            </div>

                            <div class="user-option" onclick="selectUser('bob@example.com', 'Bob Developer', true)">
                                <div class="user-avatar">👨</div>
                                <div class="user-info">
                                    <div class="user-name">Bob Developer</div>
                                    <div class="user-email">bob@example.com</div>
                                </div>
                                <span class="biometric-badge">Touch ID</span>
                            </div>

                            <div class="user-option" onclick="selectUser('charlie@example.com', 'Charlie Admin', true)">
                                <div class="user-avatar">🧑</div>
                                <div class="user-info">
                                    <div class="user-name">Charlie Admin</div>
                                    <div class="user-email">charlie@example.com</div>
                                </div>
                                <span class="biometric-badge">Face ID</span>
                            </div>
                        </div>

                        <button class="auth-button" id="authButton" onclick="authenticateWithFaceId()" disabled>
                            🔐 Authenticate with Face ID
                        </button>

                        <div class="loader" id="loader"></div>
                        <div class="status-message" id="statusMessage"></div>

                        <div class="features">
                            <div class="feature">
                                <span class="feature-icon">🔒</span>
                                <span>Secure biometric authentication</span>
                            </div>
                            <div class="feature">
                                <span class="feature-icon">⚡</span>
                                <span>Fast and convenient login</span>
                            </div>
                            <div class="feature">
                                <span class="feature-icon">🚫</span>
                                <span>No password required</span>
                            </div>
                        </div>
                    </div>

                    <script>
                        let selectedEmail = null;
                        let selectedName = null;

                        function selectUser(email, name, hasBiometric) {
                            selectedEmail = email;
                            selectedName = name;

                            // Update UI
                            document.querySelectorAll('.user-option').forEach(opt => {
                                opt.classList.remove('selected');
                            });
                            event.currentTarget.classList.add('selected');

                            // Enable button
                            document.getElementById('authButton').disabled = false;
                        }

                        async function authenticateWithFaceId() {
                            if (!selectedEmail) {
                                showMessage('Please select a user', 'error');
                                return;
                            }

                            const button = document.getElementById('authButton');
                            const loader = document.getElementById('loader');
                            const statusMsg = document.getElementById('statusMessage');

                            // Show loading state
                            button.disabled = true;
                            loader.style.display = 'block';
                            statusMsg.style.display = 'none';

                            showMessage('🔍 Scanning face...', 'info');

                            try {
                                // Simulate Face ID scan delay
                                await new Promise(resolve => setTimeout(resolve, 1500));

                                // Call authentication API
                                const response = await fetch('/api/authenticate', {
                                    method: 'POST',
                                    headers: {
                                        'Content-Type': 'application/json'
                                    },
                                    body: JSON.stringify({
                                        email: selectedEmail,
                                        deviceId: 'DEVICE_WEB_' + Date.now()
                                    })
                                });

                                const result = await response.json();

                                loader.style.display = 'none';

                                if (result.success) {
                                    showMessage('✅ Authentication successful!', 'success');
                                    
                                    // Redirect to dashboard
                                    setTimeout(() => {
                                        window.location.href = '/dashboard?token=' + result.sessionToken;
                                    }, 1500);
                                } else {
                                    showMessage('❌ ' + result.message, 'error');
                                    button.disabled = false;
                                }
                            } catch (error) {
                                loader.style.display = 'none';
                                showMessage('❌ Authentication failed: ' + error.message, 'error');
                                button.disabled = false;
                            }
                        }

                        function showMessage(message, type) {
                            const statusMsg = document.getElementById('statusMessage');
                            statusMsg.textContent = message;
                            statusMsg.className = 'status-message ' + type;
                            statusMsg.style.display = 'block';
                        }
                    </script>
                </body>
                </html>
                """;
            ctx.html(html);
        });

        // API endpoint for biometric authentication
        app.post("/api/authenticate", ctx -> {
            String email = ctx.bodyAsClass(Map.class).get("email").toString();
            String deviceId = ctx.bodyAsClass(Map.class).get("deviceId").toString();

            logger.info("🔐 Authentication request from: {}", email);

            BiometricAuthService.BiometricAuthResult result =
                    authService.authenticateWithFaceId(email, deviceId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", result.success);
            response.put("message", result.message);

            if (result.success) {
                response.put("sessionToken", result.sessionToken);
                response.put("user", Map.of(
                        "userId", result.user.userId,
                        "email", result.user.email,
                        "displayName", result.user.displayName
                ));
            }

            ctx.json(response);
        });

        // Dashboard page (after successful login)
        app.get("/dashboard", ctx -> {
            String token = ctx.queryParam("token");

            if (token == null || token.isEmpty()) {
                ctx.redirect("/");
                return;
            }

            // In production, verify token and get user from session
            // For demo, we show the dashboard
            String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Dashboard - Face ID Authenticated</title>
                    <style>
                        * { margin: 0; padding: 0; box-sizing: border-box; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                            background: linear-gradient(135deg, #4CAF50 0%, #45a049 100%);
                            min-height: 100vh;
                            padding: 20px;
                        }
                        .container {
                            max-width: 900px;
                            margin: 0 auto;
                            background: white;
                            border-radius: 20px;
                            padding: 40px;
                            box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
                        }
                        .success-header {
                            text-align: center;
                            margin-bottom: 40px;
                        }
                        .success-icon {
                            font-size: 100px;
                            margin-bottom: 20px;
                        }
                        h1 {
                            color: #333;
                            margin-bottom: 10px;
                        }
                        .subtitle {
                            color: #666;
                        }
                        .info-grid {
                            display: grid;
                            grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
                            gap: 20px;
                            margin: 30px 0;
                        }
                        .info-card {
                            background: #f8f9fa;
                            padding: 20px;
                            border-radius: 10px;
                            border-left: 4px solid #4CAF50;
                        }
                        .info-label {
                            font-size: 12px;
                            color: #666;
                            text-transform: uppercase;
                            margin-bottom: 5px;
                        }
                        .info-value {
                            font-size: 18px;
                            font-weight: 600;
                            color: #333;
                        }
                        .features-section {
                            margin: 40px 0;
                        }
                        .feature-card {
                            background: #f8f9fa;
                            padding: 20px;
                            border-radius: 10px;
                            margin: 10px 0;
                            display: flex;
                            align-items: center;
                        }
                        .feature-icon {
                            font-size: 40px;
                            margin-right: 20px;
                        }
                        .feature-content h3 {
                            color: #333;
                            margin-bottom: 5px;
                        }
                        .feature-content p {
                            color: #666;
                            font-size: 14px;
                        }
                        .actions {
                            display: flex;
                            gap: 10px;
                            margin-top: 30px;
                        }
                        .button {
                            padding: 12px 24px;
                            border-radius: 8px;
                            border: none;
                            font-size: 14px;
                            font-weight: 600;
                            cursor: pointer;
                            transition: all 0.3s;
                        }
                        .button-primary {
                            background: linear-gradient(135deg, #667eea, #764ba2);
                            color: white;
                        }
                        .button-secondary {
                            background: #e0e0e0;
                            color: #333;
                        }
                        .button:hover {
                            transform: translateY(-2px);
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="success-header">
                            <div class="success-icon">✅</div>
                            <h1>Welcome Back!</h1>
                            <p class="subtitle">You've been authenticated with Face ID</p>
                        </div>

                        <div class="info-grid">
                            <div class="info-card">
                                <div class="info-label">Authentication Method</div>
                                <div class="info-value">👤 Face ID</div>
                            </div>
                            <div class="info-card">
                                <div class="info-label">Login Time</div>
                                <div class="info-value">Just now</div>
                            </div>
                            <div class="info-card">
                                <div class="info-label">Session Status</div>
                                <div class="info-value">🟢 Active</div>
                            </div>
                        </div>

                        <div class="features-section">
                            <h2>Your Passwordless Account</h2>
                            
                            <div class="feature-card">
                                <div class="feature-icon">🔒</div>
                                <div class="feature-content">
                                    <h3>Enhanced Security</h3>
                                    <p>Your biometric data never leaves your device. Authentication is verified using secure cryptographic keys.</p>
                                </div>
                            </div>

                            <div class="feature-card">
                                <div class="feature-icon">⚡</div>
                                <div class="feature-content">
                                    <h3>Instant Access</h3>
                                    <p>Login in seconds without typing passwords. Biometric authentication is faster and more convenient.</p>
                                </div>
                            </div>

                            <div class="feature-card">
                                <div class="feature-icon">🛡️</div>
                                <div class="feature-content">
                                    <h3>No Password Risks</h3>
                                    <p>Eliminate password-related vulnerabilities. No passwords to forget, leak, or compromise.</p>
                                </div>
                            </div>
                        </div>

                        <div class="actions">
                            <button class="button button-primary" onclick="window.location.href='/enrollment'">
                                Manage Biometric Devices
                            </button>
                            <button class="button button-secondary" onclick="window.location.href='/'">
                                Logout
                            </button>
                        </div>
                    </div>
                </body>
                </html>
                """;
            ctx.html(html);
        });

        // Enrollment page
        app.get("/enrollment", ctx -> {
            String html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Biometric Enrollment</title>
                    <style>
                        * { margin: 0; padding: 0; box-sizing: border-box; }
                        body {
                            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                            min-height: 100vh;
                            padding: 20px;
                        }
                        .container {
                            max-width: 600px;
                            margin: 0 auto;
                            background: white;
                            border-radius: 20px;
                            padding: 40px;
                            box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
                        }
                        h1 {
                            text-align: center;
                            margin-bottom: 30px;
                            color: #333;
                        }
                        .enrollment-option {
                            background: #f8f9fa;
                            padding: 20px;
                            border-radius: 10px;
                            margin: 15px 0;
                            border: 2px solid #e0e0e0;
                            cursor: pointer;
                            transition: all 0.3s;
                        }
                        .enrollment-option:hover {
                            border-color: #667eea;
                            background: #e7f3ff;
                        }
                        .biometric-type {
                            display: flex;
                            align-items: center;
                            font-size: 18px;
                            font-weight: 600;
                            color: #333;
                        }
                        .biometric-icon {
                            font-size: 40px;
                            margin-right: 15px;
                        }
                        .biometric-description {
                            font-size: 14px;
                            color: #666;
                            margin-top: 10px;
                        }
                        .button {
                            width: 100%;
                            padding: 15px;
                            background: linear-gradient(135deg, #667eea, #764ba2);
                            color: white;
                            border: none;
                            border-radius: 10px;
                            font-size: 16px;
                            font-weight: 600;
                            cursor: pointer;
                            margin-top: 20px;
                        }
                        .back-link {
                            display: block;
                            text-align: center;
                            margin-top: 20px;
                            color: #667eea;
                            text-decoration: none;
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <h1>🔐 Enroll Biometric</h1>
                        <p style="text-align: center; color: #666; margin-bottom: 30px;">
                            Choose your preferred authentication method
                        </p>

                        <div class="enrollment-option">
                            <div class="biometric-type">
                                <span class="biometric-icon">👤</span>
                                <span>Face ID</span>
                            </div>
                            <div class="biometric-description">
                                Use facial recognition to login securely
                            </div>
                        </div>

                        <div class="enrollment-option">
                            <div class="biometric-type">
                                <span class="biometric-icon">👆</span>
                                <span>Touch ID</span>
                            </div>
                            <div class="biometric-description">
                                Use fingerprint scanner for quick access
                            </div>
                        </div>

                        <div class="enrollment-option">
                            <div class="biometric-type">
                                <span class="biometric-icon">👁️</span>
                                <span>Iris Scan</span>
                            </div>
                            <div class="biometric-description">
                                Use iris recognition for maximum security
                            </div>
                        </div>

                        <button class="button" onclick="alert('Biometric enrollment would be initiated here')">
                            Start Enrollment
                        </button>

                        <a href="/dashboard" class="back-link">← Back to Dashboard</a>
                    </div>
                </body>
                </html>
                """;
            ctx.html(html);
        });

        // API endpoint to list users
        app.get("/api/users", ctx -> {
            List<BiometricAuthService.User> users = authService.getAllUsers();
            List<Map<String, Object>> userList = new ArrayList<>();

            for (BiometricAuthService.User user : users) {
                Map<String, Object> userMap = new HashMap<>();
                userMap.put("userId", user.userId);
                userMap.put("email", user.email);
                userMap.put("displayName", user.displayName);
                userMap.put("biometricEnabled", user.biometricEnabled);
                userList.add(userMap);
            }

            ctx.json(userList);
        });
    }

    public void start() {
        try {
            app.start(port);
            logger.info("🚀 Face ID Web Server started on http://localhost:{}", port);
            logger.info("👤 Visit http://localhost:{} to test Face ID authentication", port);
        } catch (Exception e) {
            logger.error("❌ Failed to start server: {}", e.getMessage());
        }
    }

    public void stop() {
        app.stop();
        logger.info("🛑 Face ID Web Server stopped");
    }

    public static void main(String[] args) {
        BiometricAuthService authService = new BiometricAuthService();
        FaceIdWebServer server = new FaceIdWebServer(9090, authService);
        server.start();

        System.out.println("\n" + "=".repeat(60));
        System.out.println("👤 FACE ID AUTHENTICATION SERVER");
        System.out.println("=".repeat(60));
        System.out.println("\n🌐 Open in browser: http://localhost:9090");
        System.out.println("\n📱 Test with:");
        System.out.println("   • Alice Tester (alice@example.com) - Face ID enabled");
        System.out.println("   • Bob Developer (bob@example.com) - Touch ID enabled");
        System.out.println("   • Charlie Admin (charlie@example.com) - Face ID enabled");
        System.out.println("\nPress Enter to stop the server...");

        try {
            System.in.read();
        } catch (Exception e) {
            e.printStackTrace();
        }

        server.stop();
    }
}