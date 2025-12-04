package passwordless;

import org.bytedeco.javacv.Frame;
import org.bytedeco.opencv.opencv_core.*;
import org.bytedeco.opencv.opencv_face.FaceRecognizer;
import org.bytedeco.opencv.opencv_face.LBPHFaceRecognizer;
import org.bytedeco.opencv.opencv_objdetect.CascadeClassifier;
import org.bytedeco.javacv.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.DoubleBuffer;
import java.nio.IntBuffer;
import java.util.*;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.bytedeco.opencv.global.opencv_imgcodecs.*;
import static org.bytedeco.opencv.global.opencv_imgproc.*;
import static org.opencv.core.CvType.CV_32SC1;

/**
 * Real Webcam Face Recognition Service using OpenCV
 * This uses your PC's camera to actually detect and recognize faces
 */
public class WebcamFaceRecognitionService {

    private static final Logger logger = LoggerFactory.getLogger(WebcamFaceRecognitionService.class);
    private static final String FACE_CASCADE_PATH = "haarcascade_frontalface_default.xml";
    private static final String FACE_DATA_DIR = "face_data";

    private final Map<String, FaceProfile> faceProfiles;
    private final CascadeClassifier faceDetector;
    private final FaceRecognizer faceRecognizer;
    private OpenCVFrameConverter.ToMat converterToMat;

    public WebcamFaceRecognitionService() {
        this.faceProfiles = new ConcurrentHashMap<>();
        this.converterToMat = new OpenCVFrameConverter.ToMat();

        // Initialize face detector
        this.faceDetector = loadFaceDetector();

        // Initialize face recognizer
        this.faceRecognizer = LBPHFaceRecognizer.create();

        // Create face data directory
        new File(FACE_DATA_DIR).mkdirs();

        logger.info("✅ Webcam Face Recognition Service initialized");
    }

    public static class FaceProfile {
        public String userId;
        public String email;
        public String displayName;
        public int faceLabel;
        public List<String> trainingImages;
        public long enrolledAt;
        public boolean isEnrolled;

        public FaceProfile(String userId, String email, String displayName, int faceLabel) {
            this.userId = userId;
            this.email = email;
            this.displayName = displayName;
            this.faceLabel = faceLabel;
            this.trainingImages = new ArrayList<>();
            this.enrolledAt = System.currentTimeMillis();
            this.isEnrolled = false;
        }
    }

    public static class FaceRecognitionResult {
        public boolean success;
        public String message;
        public String userId;
        public String email;
        public String displayName;
        public double confidence;

        public FaceRecognitionResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public FaceRecognitionResult(boolean success, String message, FaceProfile profile, double confidence) {
            this.success = success;
            this.message = message;
            this.userId = profile.userId;
            this.email = profile.email;
            this.displayName = profile.displayName;
            this.confidence = confidence;
        }
    }

    private CascadeClassifier loadFaceDetector() {
        try {
            // Try to load from OpenCV data directory
            String opencvPath = System.getenv("OPENCV_DIR");
            if (opencvPath != null) {
                String cascadePath = opencvPath + "/data/" + FACE_CASCADE_PATH;
                CascadeClassifier classifier = new CascadeClassifier(cascadePath);
                if (!classifier.isNull()) {
                    logger.info("✅ Face detector loaded from: {}", cascadePath);
                    return classifier;
                }
            }

            // Try loading from resources
            CascadeClassifier classifier = new CascadeClassifier();
            classifier.load(FACE_CASCADE_PATH);
            if (!classifier.isNull()) {
                logger.info("✅ Face detector loaded from resources");
                return classifier;
            }

            logger.warn("⚠️ Could not load face detector - using built-in");
            return new CascadeClassifier();

        } catch (Exception e) {
            logger.error("❌ Error loading face detector: {}", e.getMessage());
            return new CascadeClassifier();
        }
    }

    /**
     * Enroll a new face - captures multiple images from webcam
     */
    public FaceProfile enrollFace(String userId, String email, String displayName) {
        logger.info("🎥 Starting face enrollment for: {}", displayName);

        int faceLabel = faceProfiles.size();
        FaceProfile profile = new FaceProfile(userId, email, displayName, faceLabel);

        try {
            // Capture multiple face images
            List<Mat> capturedFaces = captureFaceImages(displayName, 10);

            if (capturedFaces.isEmpty()) {
                logger.warn("❌ No faces captured during enrollment");
                return null;
            }

            // Save training images
            for (int i = 0; i < capturedFaces.size(); i++) {
                String imagePath = FACE_DATA_DIR + "/" + userId + "_" + i + ".png";
                imwrite(imagePath, capturedFaces.get(i));
                profile.trainingImages.add(imagePath);
            }

            profile.isEnrolled = true;
            faceProfiles.put(email, profile);

            // Retrain the recognizer
            trainRecognizer();

            logger.info("✅ Face enrolled successfully for: {}", displayName);
            return profile;

        } catch (Exception e) {
            logger.error("❌ Error during face enrollment: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Capture multiple face images from webcam
     */
    private List<Mat> captureFaceImages(String displayName, int numImages) {
        List<Mat> capturedFaces = new ArrayList<>();
        FrameGrabber grabber = null;

        try {
            grabber = new OpenCVFrameGrabber(0); // Default camera
            grabber.start();

            logger.info("📸 Camera started. Capturing {} images...", numImages);

            // Create preview window
            JFrame previewFrame = createPreviewWindow(displayName);
            JLabel imageLabel = (JLabel) ((JPanel) previewFrame.getContentPane().getComponent(0))
                    .getComponent(0);

            int captured = 0;
            int frameCount = 0;

            while (captured < numImages) {
                Frame frame = grabber.grab();
                if (frame == null) continue;

                Mat mat = converterToMat.convert(frame);
                if (mat == null) continue;

                // Detect faces
                RectVector faces = new RectVector();
                faceDetector.detectMultiScale(mat, faces);

                // Draw rectangle around detected face
                Mat displayMat = mat.clone();
                for (int i = 0; i < faces.size(); i++) {
                    Rect faceRect = faces.get(i);
                    rectangle(displayMat, faceRect, new Scalar(0, 255, 0, 0), 2, 8, 0);
                }

                // Update preview
                BufferedImage img = matToBufferedImage(displayMat);
                imageLabel.setIcon(new ImageIcon(img));

                // Capture face every 10 frames
                if (faces.size() > 0 && frameCount % 10 == 0) {
                    Rect faceRect = faces.get(0);
                    Mat faceMat = new Mat(mat, faceRect);

                    // Resize to standard size
                    Mat resizedFace = new Mat();
                    resize(faceMat, resizedFace, new Size(100, 100));

                    // Convert to grayscale
                    Mat grayFace = new Mat();
                    cvtColor(resizedFace, grayFace, COLOR_BGR2GRAY);

                    capturedFaces.add(grayFace.clone());
                    captured++;

                    logger.info("📸 Captured image {}/{}", captured, numImages);
                }

                frameCount++;
                Thread.sleep(100);
            }

            previewFrame.dispose();
            grabber.stop();

        } catch (Exception e) {
            logger.error("❌ Error capturing images: {}", e.getMessage());
        } finally {
            if (grabber != null) {
                try {
                    grabber.stop();
                } catch (Exception e) {
                    // Ignore
                }
            }
        }

        return capturedFaces;
    }

    /**
     * Authenticate user by face recognition using webcam
     */
    public FaceRecognitionResult authenticateWithWebcam() {
        logger.info("🎥 Starting face authentication via webcam...");

        FrameGrabber grabber = null;

        try {
            grabber = new OpenCVFrameGrabber(0);
            grabber.start();

            // Create preview window
            JFrame previewFrame = createAuthenticationWindow();
            JLabel imageLabel = (JLabel) ((JPanel) previewFrame.getContentPane().getComponent(0))
                    .getComponent(0);
            JLabel statusLabel = (JLabel) ((JPanel) previewFrame.getContentPane().getComponent(0))
                    .getComponent(1);

            int frameCount = 0;
            int maxFrames = 100; // Try for 10 seconds

            while (frameCount < maxFrames) {
                Frame frame = grabber.grab();
                if (frame == null) continue;

                Mat mat = converterToMat.convert(frame);
                if (mat == null) continue;

                // Detect faces
                RectVector faces = new RectVector();
                faceDetector.detectMultiScale(mat, faces);

                Mat displayMat = mat.clone();

                if (faces.size() > 0) {
                    Rect faceRect = faces.get(0);
                    rectangle(displayMat, faceRect, new Scalar(0, 255, 0, 0), 2, 8, 0);

                    // Extract and recognize face
                    Mat faceMat = new Mat(mat, faceRect);
                    Mat resizedFace = new Mat();
                    resize(faceMat, resizedFace, new Size(100, 100));

                    Mat grayFace = new Mat();
                    cvtColor(resizedFace, grayFace, COLOR_BGR2GRAY);

                    // Recognize face
                    if (faceProfiles.size() > 0) {
                        IntBuffer label = IntBuffer.allocate(1);
                        DoubleBuffer confidence = DoubleBuffer.allocate(1);

                        faceRecognizer.predict(grayFace, label, confidence);

                        int predictedLabel = label.get(0);
                        double conf = confidence.get(0);

                        // Find matching profile
                        FaceProfile matchedProfile = findProfileByLabel(predictedLabel);

                        if (matchedProfile != null && conf < 70.0) { // Lower is better
                            statusLabel.setText("✅ Recognized: " + matchedProfile.displayName);
                            statusLabel.setForeground(Color.GREEN);

                            BufferedImage img = matToBufferedImage(displayMat);
                            imageLabel.setIcon(new ImageIcon(img));

                            Thread.sleep(2000);
                            previewFrame.dispose();
                            grabber.stop();

                            return new FaceRecognitionResult(true,
                                    "Face recognized successfully", matchedProfile, conf);
                        } else {
                            statusLabel.setText("🔍 Scanning... (Confidence: " + String.format("%.1f", conf) + ")");
                        }
                    } else {
                        statusLabel.setText("⚠️ No enrolled faces. Please enroll first.");
                    }
                } else {
                    statusLabel.setText("👤 Looking for face...");
                }

                // Update preview
                BufferedImage img = matToBufferedImage(displayMat);
                imageLabel.setIcon(new ImageIcon(img));

                frameCount++;
                Thread.sleep(100);
            }

            previewFrame.dispose();
            grabber.stop();

            return new FaceRecognitionResult(false, "No matching face found");

        } catch (Exception e) {
            logger.error("❌ Error during authentication: {}", e.getMessage());
            return new FaceRecognitionResult(false, "Authentication error: " + e.getMessage());
        } finally {
            if (grabber != null) {
                try {
                    grabber.stop();
                } catch (Exception e) {
                    // Ignore
                }
            }
        }
    }

    /**
     * Train the face recognizer with all enrolled faces
     */
    private void trainRecognizer() {
        if (faceProfiles.isEmpty()) {
            logger.warn("⚠️ No face profiles to train");
            return;
        }

        try {
            MatVector images = new MatVector();
            Mat labels = new Mat(0, 1, CV_32SC1);

            for (FaceProfile profile : faceProfiles.values()) {
                for (String imagePath : profile.trainingImages) {
                    Mat img = imread(imagePath, IMREAD_GRAYSCALE);
                    if (!img.empty()) {
                        images.push_back(img);

                        Mat labelMat = new Mat(1, 1, CV_32SC1);
                        labelMat.ptr(0).putInt(profile.faceLabel);
                        labels.push_back(labelMat);
                    }
                }
            }

            if (images.size() > 0) {
                faceRecognizer.train(images, labels);
                logger.info("✅ Face recognizer trained with {} images", images.size());
            }

        } catch (Exception e) {
            logger.error("❌ Error training recognizer: {}", e.getMessage());
        }
    }

    private FaceProfile findProfileByLabel(int label) {
        return faceProfiles.values().stream()
                .filter(p -> p.faceLabel == label)
                .findFirst()
                .orElse(null);
    }

    private BufferedImage matToBufferedImage(Mat mat) {
        int width = mat.cols();
        int height = mat.rows();
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_3BYTE_BGR);

        byte[] data = new byte[width * height * (int) mat.elemSize()];
        mat.data().get(data);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width * 3 + x * 3;
                int b = data[index] & 0xFF;
                int g = data[index + 1] & 0xFF;
                int r = data[index + 2] & 0xFF;
                int rgb = (r << 16) | (g << 8) | b;
                image.setRGB(x, y, rgb);
            }
        }

        return image;
    }

    private JFrame createPreviewWindow(String displayName) {
        JFrame frame = new JFrame("Face Enrollment - " + displayName);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(640, 520);
        frame.setLocationRelativeTo(null);

        JPanel panel = new JPanel(new BorderLayout());
        JLabel imageLabel = new JLabel();
        imageLabel.setHorizontalAlignment(JLabel.CENTER);

        JLabel statusLabel = new JLabel("📸 Look at the camera. Capturing images...", JLabel.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(imageLabel, BorderLayout.CENTER);
        panel.add(statusLabel, BorderLayout.SOUTH);

        frame.add(panel);
        frame.setVisible(true);

        return frame;
    }

    private JFrame createAuthenticationWindow() {
        JFrame frame = new JFrame("Face Authentication");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(640, 520);
        frame.setLocationRelativeTo(null);

        JPanel panel = new JPanel(new BorderLayout());
        JLabel imageLabel = new JLabel();
        imageLabel.setHorizontalAlignment(JLabel.CENTER);

        JLabel statusLabel = new JLabel("🔍 Looking for face...", JLabel.CENTER);
        statusLabel.setFont(new Font("Arial", Font.BOLD, 16));
        statusLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(imageLabel, BorderLayout.CENTER);
        panel.add(statusLabel, BorderLayout.SOUTH);

        frame.add(panel);
        frame.setVisible(true);

        return frame;
    }

    public FaceProfile getProfileByEmail(String email) {
        return faceProfiles.get(email);
    }

    public Collection<FaceProfile> getAllProfiles() {
        return faceProfiles.values();
    }

    public boolean isEnrolled(String email) {
        FaceProfile profile = faceProfiles.get(email);
        return profile != null && profile.isEnrolled;
    }
}