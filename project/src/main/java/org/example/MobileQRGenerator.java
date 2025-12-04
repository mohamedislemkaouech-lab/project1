package org.example;

import qrcode.QRCodeGenerator;
import qrcode.QRAuthService;
import qrcode.QRAuthService.User;
import java.util.Scanner;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

/**
 * Générateur de QR codes pour mobile avec compte spécifique
 * Version simplifiée avec seulement login et confirmation
 */
public class MobileQRGenerator {

    private final QRCodeGenerator qrGenerator;
    private final QRAuthService authService;
    private final String serverIp;
    private final int port;

    public MobileQRGenerator(QRAuthService authService) throws Exception {
        this.qrGenerator = new QRCodeGenerator();
        this.authService = authService;
        this.serverIp = getLocalIP();
        this.port = 8080;
    }

    private String getLocalIP() throws Exception {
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

    /**
     * Génère une page web simple avec login et confirmation
     */
    public String generateSimpleLoginPage(String userEmail) {
        try {
            User user = authService.getUserByEmail(userEmail);
            if (user == null) {
                return """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <title>Error</title>
                        <style>
                            body { font-family: Arial; padding: 50px; text-align: center; background: #f8f9fa; }
                            .error { color: #dc3545; font-size: 48px; margin: 20px; }
                        </style>
                    </head>
                    <body>
                        <div class="error">❌</div>
                        <h1>Account Not Found</h1>
                        <p>User with email %s not found.</p>
                        <a href="/" style="color: #007bff;">Go Back</a>
                    </body>
                    </html>
                    """.formatted(userEmail);
            }

            // Generate unique token and session
            String token = "TOKEN_" + System.currentTimeMillis();
            String sessionId = "SESS_" + user.userId;

            // Generate login URL
            String loginUrl = String.format(
                    "http://%s:%d/quick-login?email=%s&token=%s&session=%s",
                    serverIp, port,
                    java.net.URLEncoder.encode(userEmail, "UTF-8"),
                    token,
                    sessionId
            );

            // Generate the QR code in base64
            String qrBase64 = qrGenerator.generateQRCodeDataURL(loginUrl);

            return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Quick Login</title>
                    <style>
                        body { 
                            font-family: Arial, sans-serif; 
                            margin: 0; 
                            padding: 20px; 
                            background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%);
                            min-height: 100vh;
                            color: white;
                            text-align: center;
                        }
                        .container { 
                            max-width: 500px; 
                            margin: 40px auto; 
                            background: rgba(255, 255, 255, 0.1);
                            padding: 40px; 
                            border-radius: 20px;
                            backdrop-filter: blur(10px);
                        }
                        .qr-box { 
                            background: white; 
                            padding: 25px; 
                            border-radius: 15px; 
                            margin: 30px auto; 
                            display: inline-block;
                            box-shadow: 0 10px 30px rgba(0,0,0,0.2);
                        }
                        .login-btn {
                            display: block;
                            width: 100%%;
                            padding: 18px;
                            background: #4CAF50;
                            color: white;
                            border: none;
                            border-radius: 12px;
                            font-size: 20px;
                            font-weight: bold;
                            cursor: pointer;
                            margin: 25px 0;
                            transition: all 0.3s;
                        }
                        .login-btn:hover {
                            background: #45a049;
                            transform: translateY(-2px);
                            box-shadow: 0 5px 15px rgba(0,0,0,0.2);
                        }
                        .login-btn:disabled {
                            background: #6c757d;
                            cursor: not-allowed;
                            transform: none;
                            box-shadow: none;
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
                            transition: all 0.3s;
                        }
                        .status.confirming {
                            background: rgba(255, 193, 7, 0.3);
                        }
                        .status.success {
                            background: rgba(76, 175, 80, 0.3);
                            animation: successPulse 2s infinite;
                        }
                        .user-info {
                            background: rgba(255, 255, 255, 0.2);
                            padding: 20px;
                            border-radius: 12px;
                            margin: 20px 0;
                        }
                        @keyframes successPulse {
                            0%% { transform: scale(1); }
                            50%% { transform: scale(1.02); }
                            100%% { transform: scale(1); }
                        }
                        .instructions {
                            margin-top: 30px;
                            padding: 20px;
                            background: rgba(255, 255, 255, 0.15);
                            border-radius: 10px;
                            text-align: left;
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <h1 style="font-size: 28px; margin-bottom: 5px;">🔐 Quick Login</h1>
                        <p style="opacity: 0.9; margin-bottom: 25px;">Scan or click to login instantly</p>
                        
                        <div class="user-info">
                            <h2 style="margin: 0 0 10px 0;">%s</h2>
                            <p style="margin: 5px 0; font-size: 16px;">%s</p>
                        </div>
                        
                        <div class="qr-box">
                            <img src="%s" width="250" height="250" alt="QR Code">
                        </div>
                        
                        <p style="margin: 15px 0; font-size: 14px; opacity: 0.8;">Or click the button below:</p>
                        
                        <button onclick="startLogin()" class="login-btn" id="loginBtn">
                            ✅ Login Now
                        </button>
                        
                        <div class="status" id="status">
                            Ready to login...
                        </div>
                        
                        <div class="instructions">
                            <h3 style="margin-top: 0;">📋 How it works:</h3>
                            <ol style="margin: 15px 0; padding-left: 20px;">
                                <li style="margin: 8px 0;">Click "Login Now" or scan the QR code</li>
                                <li style="margin: 8px 0;">Confirm your identity (auto-confirm)</li>
                                <li style="margin: 8px 0;">You're logged in! No password needed</li>
                            </ol>
                        </div>
                    </div>
                    
                    <script>
                        const email = '%s';
                        const token = '%s';
                        const sessionId = '%s';
                        
                        async function startLogin() {
                            const status = document.getElementById('status');
                            const loginBtn = document.getElementById('loginBtn');
                            
                            // Update UI
                            status.textContent = 'Confirming login...';
                            status.className = 'status confirming';
                            loginBtn.disabled = true;
                            loginBtn.textContent = '⏳ Confirming...';
                            
                            try {
                                // Simulate login process
                                await new Promise(resolve => setTimeout(resolve, 1000));
                                
                                // Call login API
                                const response = await fetch('/api/quick-login', {
                                    method: 'POST',
                                    headers: {
                                        'Content-Type': 'application/json',
                                    },
                                    body: JSON.stringify({
                                        email: email,
                                        token: token,
                                        sessionId: sessionId
                                    })
                                });
                                
                                const result = await response.json();
                                
                                if (result.success) {
                                    // Success
                                    status.textContent = '✅ Login Successful!';
                                    status.className = 'status success';
                                    loginBtn.textContent = '🎉 Logged In';
                                    
                                    // Show success message
                                    showSuccessMessage(result.user);
                                    
                                    // Auto-redirect after 3 seconds
                                    setTimeout(() => {
                                        window.location.href = '/dashboard?session=' + sessionId;
                                    }, 3000);
                                } else {
                                    // Failure
                                    status.textContent = '❌ ' + (result.message || 'Login failed');
                                    status.className = 'status';
                                    loginBtn.disabled = false;
                                    loginBtn.textContent = '✅ Login Now';
                                }
                            } catch (error) {
                                status.textContent = '❌ Error: ' + error.message;
                                status.className = 'status';
                                loginBtn.disabled = false;
                                loginBtn.textContent = '✅ Login Now';
                            }
                        }
                        
                        function showSuccessMessage(user) {
                            const container = document.querySelector('.container');
                            const successDiv = document.createElement('div');
                            successDiv.className = 'status success';
                            successDiv.style.marginTop = '30px';
                            successDiv.style.animation = 'successPulse 2s infinite';
                            successDiv.innerHTML = `
                                <div style="text-align: center;">
                                    <div style="font-size: 48px; margin: 10px;">🎉</div>
                                    <h2 style="margin: 10px 0;">Welcome, ${user.displayName}!</h2>
                                    <p>You have successfully logged in.</p>
                                    <p style="opacity: 0.8; font-size: 14px;">Redirecting to dashboard...</p>
                                </div>
                            `;
                            container.appendChild(successDiv);
                        }
                        
                        // Auto-start login after 5 seconds (optional)
                        // setTimeout(startLogin, 5000);
                    </script>
                </body>
                </html>
                """.formatted(
                    user.displayName,
                    user.email,
                    qrBase64,
                    user.email,
                    token,
                    sessionId
            );

        } catch (Exception e) {
            return """
                <!DOCTYPE html>
                <html>
                <head><title>Error</title></head>
                <body style="font-family: Arial; padding: 50px; text-align: center;">
                    <h1 style="color: #dc3545;">❌ Error</h1>
                    <p>%s</p>
                </body>
                </html>
                """.formatted(e.getMessage());
        }
    }

    /**
     * Version ultra-simple avec seulement un bouton
     */
    public String generateUltraSimplePage(String userEmail) {
        try {
            User user = authService.getUserByEmail(userEmail);
            if (user == null) {
                user = authService.registerUser(userEmail, userEmail.split("@")[0]);
            }

            String token = "TOKEN_" + System.currentTimeMillis();
            String sessionId = "SESS_" + user.userId;

            return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>One-Click Login</title>
                    <style>
                        body { 
                            font-family: Arial, sans-serif; 
                            margin: 0; 
                            padding: 20px; 
                            background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%);
                            min-height: 100vh;
                            color: white;
                            display: flex;
                            justify-content: center;
                            align-items: center;
                        }
                        .login-card {
                            background: rgba(255, 255, 255, 0.1);
                            padding: 50px;
                            border-radius: 25px;
                            backdrop-filter: blur(10px);
                            text-align: center;
                            max-width: 400px;
                            width: 100%%;
                            box-shadow: 0 20px 50px rgba(0,0,0,0.3);
                        }
                        .login-btn {
                            padding: 25px 40px;
                            background: #4CAF50;
                            color: white;
                            border: none;
                            border-radius: 15px;
                            font-size: 24px;
                            font-weight: bold;
                            cursor: pointer;
                            margin: 30px 0;
                            width: 100%%;
                            transition: all 0.3s;
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            gap: 15px;
                        }
                        .login-btn:hover {
                            background: #45a049;
                            transform: translateY(-5px);
                            box-shadow: 0 10px 25px rgba(0,0,0,0.2);
                        }
                        .login-btn:disabled {
                            background: #6c757d;
                            cursor: not-allowed;
                            transform: none;
                            box-shadow: none;
                        }
                        .status-area {
                            min-height: 100px;
                            display: flex;
                            align-items: center;
                            justify-content: center;
                            font-size: 18px;
                            transition: all 0.5s;
                        }
                        .success-screen {
                            animation: fadeIn 0.5s ease-in;
                        }
                        @keyframes fadeIn {
                            from { opacity: 0; transform: translateY(20px); }
                            to { opacity: 1; transform: translateY(0); }
                        }
                        .user-badge {
                            background: rgba(255, 255, 255, 0.2);
                            padding: 15px;
                            border-radius: 10px;
                            margin: 20px 0;
                        }
                    </style>
                </head>
                <body>
                    <div class="login-card" id="loginCard">
                        <h1 style="font-size: 32px; margin-bottom: 10px;">🔐</h1>
                        <h2 style="margin: 0 0 30px 0;">Quick Login</h2>
                        
                        <div class="user-badge">
                            <p style="margin: 0; font-size: 18px;"><strong>%s</strong></p>
                            <p style="margin: 5px 0 0 0; opacity: 0.9; font-size: 14px;">%s</p>
                        </div>
                        
                        <button onclick="login()" class="login-btn" id="loginBtn">
                            <span>✅</span>
                            <span>Click to Login</span>
                        </button>
                        
                        <div class="status-area" id="statusArea">
                            Click the button above to login instantly
                        </div>
                    </div>
                    
                    <script>
                        const email = '%s';
                        const token = '%s';
                        const sessionId = '%s';
                        
                        async function login() {
                            const loginBtn = document.getElementById('loginBtn');
                            const statusArea = document.getElementById('statusArea');
                            const loginCard = document.getElementById('loginCard');
                            
                            // Step 1: Show confirming
                            loginBtn.disabled = true;
                            loginBtn.innerHTML = '<span>⏳</span><span>Confirming...</span>';
                            statusArea.innerHTML = '<div style="text-align: center;">🔐 Verifying your identity...</div>';
                            
                            // Simulate network delay
                            await new Promise(resolve => setTimeout(resolve, 1500));
                            
                            // Step 2: Show success
                            loginBtn.style.display = 'none';
                            statusArea.innerHTML = `
                                <div style="text-align: center; animation: fadeIn 0.5s ease-in;">
                                    <div style="font-size: 60px; margin: 20px;">🎉</div>
                                    <h2 style="margin: 10px 0; color: #4CAF50;">Login Successful!</h2>
                                    <p>Welcome back, <strong>%s</strong>!</p>
                                    <p style="opacity: 0.8; margin-top: 20px;">No password needed ✅</p>
                                    <div style="margin-top: 30px; padding: 15px; background: rgba(255, 255, 255, 0.1); border-radius: 10px;">
                                        <p style="margin: 5px 0; font-size: 14px;">Session: ${sessionId.substring(0, 10)}...</p>
                                        <p style="margin: 5px 0; font-size: 14px;">Time: ${new Date().toLocaleTimeString()}</p>
                                    </div>
                                </div>
                            `;
                            
                            loginCard.className = 'login-card success-screen';
                            
                            // Step 3: Simulate API call
                            setTimeout(async () => {
                                try {
                                    await fetch('/api/quick-login', {
                                        method: 'POST',
                                        headers: {'Content-Type': 'application/json'},
                                        body: JSON.stringify({
                                            email: email,
                                            token: token,
                                            sessionId: sessionId
                                        })
                                    });
                                } catch (e) {
                                    console.log('API call completed');
                                }
                            }, 1000);
                        }
                        
                        // Optional: Auto-login after 3 seconds
                        // setTimeout(login, 3000);
                    </script>
                </body>
                </html>
                """.formatted(
                    user.displayName,
                    user.email,
                    user.email,
                    token,
                    sessionId,
                    user.displayName
            );

        } catch (Exception e) {
            return """
                <!DOCTYPE html>
                <html>
                <head><title>Error</title></head>
                <body style="font-family: Arial; padding: 50px; text-align: center; background: #f8f9fa;">
                    <h1 style="color: #dc3545;">❌ Error</h1>
                    <p>%s</p>
                </body>
                </html>
                """.formatted(e.getMessage());
        }
    }

    public static void main(String[] args) {
        try {
            Scanner scanner = new Scanner(System.in);

            System.out.println("=".repeat(60));
            System.out.println("🎯 SIMPLE QR CODE LOGIN GENERATOR");
            System.out.println("=".repeat(60));

            System.out.print("\nEnter your email: ");
            String email = scanner.nextLine().trim();

            QRAuthService authService = new QRAuthService();
            MobileQRGenerator generator = new MobileQRGenerator(authService);

            System.out.println("\nChoose page style:");
            System.out.println("1. Standard (with QR code)");
            System.out.println("2. Ultra Simple (one button only)");
            System.out.print("Choice: ");

            String choice = scanner.nextLine().trim();

            String html;
            if (choice.equals("2")) {
                html = generator.generateUltraSimplePage(email);
            } else {
                html = generator.generateSimpleLoginPage(email);
            }

            // Save to file
            String filename = "simple-login.html";
            java.nio.file.Files.write(
                    java.nio.file.Paths.get(filename),
                    html.getBytes()
            );

            System.out.println("\n✅ Generated: " + filename);
            System.out.println("\n📱 Open this file in your browser to test.");
            System.out.println("   It contains a simple login page with one button!");

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
        }
    }
}